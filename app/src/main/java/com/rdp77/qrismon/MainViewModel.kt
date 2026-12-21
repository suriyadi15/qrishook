package com.rdp77.qrismon

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import com.rdp77.qrismon.data.AppSettings
import com.rdp77.qrismon.data.HistoryFilter
import com.rdp77.qrismon.data.HeartbeatLogEntity
import com.rdp77.qrismon.data.DebugNotificationEntity
import com.rdp77.qrismon.data.SettingsBackupCodec
import com.rdp77.qrismon.data.SettingsImportResult
import com.rdp77.qrismon.data.WebhookEndpoint
import android.net.Uri
import android.util.Log
import android.widget.Toast
import java.io.IOException
import com.rdp77.qrismon.merchant.MerchantRegistry
import com.rdp77.qrismon.notification.NotificationAccessHelper
import com.rdp77.qrismon.notification.NotificationProcessor
import com.rdp77.qrismon.notification.PaymentSimulator
import java.util.UUID
import kotlinx.coroutines.withContext
import com.rdp77.qrismon.notification.WatcherForegroundService
import com.rdp77.qrismon.update.AppUpdateState
import com.rdp77.qrismon.webhook.HeartbeatUrl
import com.rdp77.qrismon.webhook.WebhookResult
import com.rdp77.qrismon.webhook.WebhookTestEvent
import com.rdp77.qrismon.worker.WebhookDeliveryWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MS = 300L
private const val TAG = "MainViewModel"

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val graph = AppGraph.get(application)
    private val installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val historySearchQuery = MutableStateFlow("")
    private val historyFilter = MutableStateFlow(HistoryFilter.All)
    private val debugSearchQuery = MutableStateFlow("")
    private val updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    private val webhookTests = MutableStateFlow<Map<String, WebhookTestState>>(emptyMap())

    init {
        loadInstalledApps()
        checkForUpdates()
    }

    val pagedHistory = historySearchQuery
        .debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
        .combine(historyFilter, ::Pair)
        .flatMapLatest { (query, filter) -> graph.eventRepository.pagedHistory(query, filter) }
        .cachedIn(viewModelScope)

    val pagedDebugLogs = debugSearchQuery
        .debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
        .flatMapLatest { query -> graph.debugNotificationRepository.pagedLogs(query) }
        .cachedIn(viewModelScope)

    val uiState = combine(
        graph.settingsRepository.settings,
        installedApps,
        combine(historySearchQuery, historyFilter, ::Pair),
        debugSearchQuery,
        combine(updateState, webhookTests, graph.heartbeatSender.latest, ::Triple),
    ) { settings, apps, (historyQuery, filter), debugQuery, (update, tests, heartbeats) ->
        MainUiState(
            settings = settings,
            installedApps = apps,
            historySearchQuery = historyQuery,
            historyFilter = filter,
            debugSearchQuery = debugQuery,
            updateState = update,
            webhookTests = tests,
            heartbeats = heartbeats,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    fun updateSettings(settings: AppSettings) {
        viewModelScope.launch {
            val previous = graph.settingsRepository.settings.first()
            graph.settingsRepository.updateSettings(settings)
            applyQrisHookActiveState(settings.qrisHookActive && NotificationAccessHelper.isGranted(getApplication()))
            // Fresh heartbeat right after it is enabled or re-pointed, instead of waiting 10 minutes.
            if (settings.heartbeatTargets() != previous.heartbeatTargets()) {
                launch(Dispatchers.IO) { graph.heartbeatSender.sendAll() }
            }
        }
    }

    fun exportSettings(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val json = SettingsBackupCodec.encode(graph.settingsRepository.settings.first())
            val written = fileAccess("export") {
                val stream = app.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No output stream for $uri")
                stream.bufferedWriter().use { it.write(json) }
            }
            showToast(app.getString(if (written != null) R.string.backup_export_done else R.string.backup_export_failed))
        }
    }

    fun importSettings(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val json = fileAccess("import") {
                val stream = app.contentResolver.openInputStream(uri) ?: throw IOException("No input stream for $uri")
                stream.bufferedReader().use { it.readText() }
            }
            if (json == null) {
                showToast(app.getString(R.string.backup_import_failed))
                return@launch
            }
            when (val result = SettingsBackupCodec.decode(json)) {
                is SettingsImportResult.Invalid -> {
                    Log.w(TAG, "Settings import rejected: ${result.reason}")
                    showToast(app.getString(R.string.backup_import_invalid))
                }
                is SettingsImportResult.Success -> {
                    updateSettings(result.settings)
                    showToast(app.getString(R.string.backup_import_done, result.settings.webhooks.size))
                }
            }
        }
    }

    /** Runs a document read/write; null when the provider fails or revoked access. */
    private inline fun <T> fileAccess(action: String, block: () -> T): T? {
        return try {
            block()
        } catch (e: IOException) {
            Log.w(TAG, "Settings $action failed", e)
            null
        } catch (e: SecurityException) {
            Log.w(TAG, "Settings $action denied", e)
            null
        }
    }

    private suspend fun showToast(message: String) {
        withContext(Dispatchers.Main) { Toast.makeText(getApplication(), message, Toast.LENGTH_LONG).show() }
    }

    fun updateHistorySearchQuery(query: String) {
        historySearchQuery.value = query
    }

    fun eventAttempts(eventId: String) = graph.eventRepository.attempts(eventId)

    fun event(eventId: String) = graph.eventRepository.event(eventId)

    fun updateHistoryFilter(filter: HistoryFilter) {
        historyFilter.value = filter
    }

    fun updateDebugSearchQuery(query: String) {
        debugSearchQuery.value = query
    }

    fun enqueueDelivery() {
        WebhookDeliveryWorker.enqueue(getApplication())
    }

    fun simulatePayment(mode: NotificationProcessor.SimulationMode) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val settings = graph.settingsRepository.settings.first()
            val parsers = MerchantRegistry.selectedParsers(settings.selectedMerchantIds)
            val notifications = PaymentSimulator.notifications(parsers)
            val processor = NotificationProcessor(app, app.packageManager)
            val message = runCatching {
                if (mode == NotificationProcessor.SimulationMode.OUT) {
                    val events = PaymentSimulator.events(parsers)
                    processor.deliverEvents(events, settings)
                    return@runCatching if (events.isEmpty()) {
                        app.getString(R.string.simulate_none)
                    } else {
                        app.getString(R.string.simulate_sent_out, events.size)
                    }
                }
                val deliver = mode == NotificationProcessor.SimulationMode.ALL
                // Unique key per run so dedupe never swallows a repeated simulation.
                val outcomes = notifications.map { processor.handle(it, "simulated:${UUID.randomUUID()}", settings, simulated = true, deliver = deliver) }
                when {
                    notifications.isEmpty() -> app.getString(R.string.simulate_none)
                    NotificationProcessor.Outcome.Inactive in outcomes -> app.getString(R.string.simulate_inactive)
                    NotificationProcessor.Outcome.DebugMode in outcomes -> app.getString(R.string.simulate_debug_mode)
                    else -> app.getString(
                        if (deliver) R.string.simulate_sent else R.string.simulate_sent_in,
                        outcomes.sumOf { (it as? NotificationProcessor.Outcome.Recorded)?.count ?: 0 },
                    )
                }
            }.getOrElse { app.getString(R.string.simulate_failed, it.message.orEmpty()) }
            withContext(Dispatchers.Main) { Toast.makeText(app, message, Toast.LENGTH_LONG).show() }
        }
    }

    fun testWebhook(endpoint: WebhookEndpoint) {
        if (webhookTests.value[endpoint.id] is WebhookTestState.Sending) return

        viewModelScope.launch(Dispatchers.IO) {
            webhookTests.update { it + (endpoint.id to WebhookTestState.Sending) }
            val event = WebhookTestEvent.create()
            val result = graph.webhookClient.sendTest(endpoint, event)
            runCatching { graph.eventRepository.recordTest(event, result) }
            webhookTests.update { it + (endpoint.id to WebhookTestState.Done(result)) }
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            graph.eventRepository.clearHistory()
            graph.database.heartbeatLogDao().deleteOlderThan(Long.MAX_VALUE)
        }
    }

    fun clearDebugLogs() {
        viewModelScope.launch {
            graph.debugNotificationRepository.clear()
        }
    }

    fun checkForUpdates() {
        if (updateState.value is AppUpdateState.Loading) return

        viewModelScope.launch(Dispatchers.IO) {
            updateState.value = AppUpdateState.Loading
            updateState.value = graph.updateChecker.check(BuildConfig.VERSION_NAME)
        }
    }

    fun refresh() {
        loadInstalledApps()
    }

    fun syncQrisHookActive(notificationAccessGranted: Boolean) {
        viewModelScope.launch {
            val settings = graph.settingsRepository.settings.first()
            applyQrisHookActiveState(settings.qrisHookActive && notificationAccessGranted)
        }
    }

    private fun applyQrisHookActiveState(shouldRun: Boolean) {
        if (shouldRun) {
            WatcherForegroundService.start(getApplication())
        } else {
            WatcherForegroundService.stop(getApplication())
        }
    }

    private fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val packageManager = getApplication<Application>().packageManager
            val apps = packageManager.installedApplicationsCompat()
                .map { app ->
                    InstalledAppInfo(
                        packageName = app.packageName,
                        label = packageManager.getApplicationLabel(app).toString(),
                    )
                }
                .distinctBy { it.packageName }
                .sortedWith(
                    compareBy<InstalledAppInfo> { it.label.lowercase() }
                        .thenBy { it.packageName },
                )
            installedApps.value = apps
        }
    }

    private fun PackageManager.installedApplicationsCompat(): List<ApplicationInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            getInstalledApplications(0)
        }
    }
}

private fun AppSettings.heartbeatTargets() = webhooks
    .filter { it.heartbeatEnabled }
    .map { Triple(it.id, HeartbeatUrl.resolve(it), it.secret) }

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val appVersionName: String = BuildConfig.VERSION_NAME,
    val appVersionCode: Int = BuildConfig.VERSION_CODE,
    val updateState: AppUpdateState = AppUpdateState.Idle,
    val webhookTests: Map<String, WebhookTestState> = emptyMap(),
    val heartbeats: Map<String, HeartbeatLogEntity> = emptyMap(),
    val historySearchQuery: String = "",
    val historyFilter: HistoryFilter = HistoryFilter.All,
    val debugSearchQuery: String = "",
    val notificationAccessGranted: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
)


sealed interface WebhookTestState {
    data object Sending : WebhookTestState
    data class Done(val result: WebhookResult) : WebhookTestState
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
)

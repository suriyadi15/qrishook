package io.github.suriyadi15.qrishook

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import io.github.suriyadi15.qrishook.data.AppSettings
import io.github.suriyadi15.qrishook.data.DebugNotificationEntity
import io.github.suriyadi15.qrishook.data.WebhookEndpoint
import io.github.suriyadi15.qrishook.issue.MerchantParserRequestInfo
import io.github.suriyadi15.qrishook.issue.MerchantParserRequestResult
import android.widget.Toast
import io.github.suriyadi15.qrishook.merchant.MerchantRegistry
import io.github.suriyadi15.qrishook.notification.NotificationAccessHelper
import io.github.suriyadi15.qrishook.notification.PaymentSimulator
import io.github.suriyadi15.qrishook.webhook.WebhookDeliveryResult
import kotlinx.coroutines.withContext
import io.github.suriyadi15.qrishook.notification.WatcherForegroundService
import io.github.suriyadi15.qrishook.update.AppUpdateState
import io.github.suriyadi15.qrishook.webhook.WebhookResult
import io.github.suriyadi15.qrishook.worker.WebhookDeliveryWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val graph = AppGraph.get(application)
    private val installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val historySearchQuery = MutableStateFlow("")
    private val debugSearchQuery = MutableStateFlow("")
    private val updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    private val parserRequestState = MutableStateFlow<ParserRequestState>(ParserRequestState.Idle)
    private val webhookTests = MutableStateFlow<Map<String, WebhookTestState>>(emptyMap())

    init {
        loadInstalledApps()
        checkForUpdates()
    }

    val pagedEvents = historySearchQuery
        .flatMapLatest { query -> graph.eventRepository.pagedEvents(query) }
        .cachedIn(viewModelScope)

    val pagedDebugLogs = debugSearchQuery
        .flatMapLatest { query -> graph.debugNotificationRepository.pagedLogs(query) }
        .cachedIn(viewModelScope)

    val uiState = combine(
        graph.settingsRepository.settings,
        installedApps,
        historySearchQuery,
        debugSearchQuery,
        combine(updateState, parserRequestState, webhookTests) { update, request, tests ->
            Triple(update, request, tests)
        },
    ) { settings, apps, historyQuery, debugQuery, (update, request, tests) ->
        MainUiState(
            settings = settings,
            installedApps = apps,
            historySearchQuery = historyQuery,
            debugSearchQuery = debugQuery,
            updateState = update,
            parserRequestState = request,
            webhookTests = tests,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    fun updateSettings(settings: AppSettings) {
        viewModelScope.launch {
            graph.settingsRepository.updateSettings(settings)
            applyQrisHookActiveState(settings.qrisHookActive && NotificationAccessHelper.isGranted(getApplication()))
        }
    }

    fun updateHistorySearchQuery(query: String) {
        historySearchQuery.value = query
    }

    fun updateDebugSearchQuery(query: String) {
        debugSearchQuery.value = query
    }

    fun enqueueDelivery() {
        WebhookDeliveryWorker.enqueue(getApplication())
    }

    fun simulatePayment() {
        viewModelScope.launch(Dispatchers.IO) {
            val settings = graph.settingsRepository.settings.first()
            val events = PaymentSimulator.simulate(MerchantRegistry.selectedParsers(settings.selectedMerchantIds))
            var failed = false
            events.forEach { event ->
                val queued = graph.eventRepository.enqueue(event)
                val result = runCatching { graph.webhookDeliveryRunner.deliver(queued, settings) }.getOrNull()
                if (result == null || result is WebhookDeliveryResult.Failure) failed = true
            }
            if (failed) WebhookDeliveryWorker.enqueue(getApplication())

            val app = getApplication<Application>()
            val message = if (events.isEmpty()) {
                app.getString(R.string.simulate_none)
            } else {
                app.getString(R.string.simulate_sent, events.size)
            }
            withContext(Dispatchers.Main) { Toast.makeText(app, message, Toast.LENGTH_LONG).show() }
        }
    }

    fun testWebhook(endpoint: WebhookEndpoint) {
        if (webhookTests.value[endpoint.id] is WebhookTestState.Sending) return

        viewModelScope.launch(Dispatchers.IO) {
            webhookTests.update { it + (endpoint.id to WebhookTestState.Sending) }
            val result = graph.webhookClient.sendTest(endpoint)
            webhookTests.update { it + (endpoint.id to WebhookTestState.Done(result)) }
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

    fun submitMerchantParserRequest(
        log: DebugNotificationEntity,
        expectedDetails: String,
        contact: String,
        debugPayload: String,
    ) {
        if (parserRequestState.value is ParserRequestState.Sending) return

        viewModelScope.launch(Dispatchers.IO) {
            parserRequestState.value = ParserRequestState.Sending
            val result = graph.merchantParserRequestClient.submit(
                MerchantParserRequestInfo(
                    appVersion = BuildConfig.VERSION_NAME,
                    androidVersion = "Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}",
                    merchantAppName = log.sourceApp,
                    packageName = log.sourcePackage,
                    debugPayload = debugPayload,
                    expectedDetails = expectedDetails,
                    contact = contact,
                ),
            )
            parserRequestState.value = when (result) {
                is MerchantParserRequestResult.Success -> ParserRequestState.Sent(result.id)
                is MerchantParserRequestResult.Failure -> ParserRequestState.Error(result)
            }
        }
    }

    fun resetParserRequest() {
        if (parserRequestState.value is ParserRequestState.Sending) return
        parserRequestState.value = ParserRequestState.Idle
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

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val appVersionName: String = BuildConfig.VERSION_NAME,
    val appVersionCode: Int = BuildConfig.VERSION_CODE,
    val updateState: AppUpdateState = AppUpdateState.Idle,
    val parserRequestState: ParserRequestState = ParserRequestState.Idle,
    val webhookTests: Map<String, WebhookTestState> = emptyMap(),
    val historySearchQuery: String = "",
    val debugSearchQuery: String = "",
    val notificationAccessGranted: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
)

sealed interface ParserRequestState {
    data object Idle : ParserRequestState
    data object Sending : ParserRequestState
    data class Sent(val id: Int) : ParserRequestState
    data class Error(val failure: MerchantParserRequestResult.Failure) : ParserRequestState
}

sealed interface WebhookTestState {
    data object Sending : WebhookTestState
    data class Done(val result: WebhookResult) : WebhookTestState
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
)

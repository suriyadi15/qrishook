package com.rdp77.qrismon.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Delete
import com.rdp77.qrismon.domain.QrisPaymentEvent
import com.rdp77.qrismon.notification.NotificationProcessor
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.style.TextOverflow
import com.rdp77.qrismon.data.HistoryFilter
import com.rdp77.qrismon.webhook.WebhookTestEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.rdp77.qrismon.InstalledAppInfo
import com.rdp77.qrismon.MainUiState
import com.rdp77.qrismon.R
import com.rdp77.qrismon.BuildConfig
import com.rdp77.qrismon.data.AppSettings
import com.rdp77.qrismon.data.DebugNotificationEntity
import com.rdp77.qrismon.data.EventEntity
import com.rdp77.qrismon.data.WebhookAttemptEntity
import com.rdp77.qrismon.data.HistoryItem
import com.rdp77.qrismon.data.HistoryKind
import com.rdp77.qrismon.data.WebhookEndpoint
import kotlinx.coroutines.flow.Flow
import com.rdp77.qrismon.domain.DeliveryStatus
import com.rdp77.qrismon.issue.MerchantParserIssueUrl
import com.rdp77.qrismon.issue.MerchantParserRequestInfo
import com.rdp77.qrismon.issue.PayloadRedactor
import com.rdp77.qrismon.update.AppUpdateState
import com.rdp77.qrismon.webhook.WebhookPayloadBuilder
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

private const val PRIVACY_POLICY_URL = "https://github.com/rdp77/qrismon/blob/main/docs/privacy.md"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrisHookScreen(
    state: MainUiState,
    history: LazyPagingItems<HistoryItem>,
    debugLogs: LazyPagingItems<DebugNotificationEntity>,
    onSettingsChange: (AppSettings) -> Unit,
    onHistorySearchChange: (String) -> Unit,
    onHistoryFilterChange: (HistoryFilter) -> Unit,
    onDebugSearchChange: (String) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onRequestIgnoreBatteryOptimizations: () -> Unit,
    onOpenGitHub: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdate: (String) -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onTestDelivery: () -> Unit,
    onTestWebhook: (WebhookEndpoint) -> Unit,
    onSimulatePayment: (NotificationProcessor.SimulationMode) -> Unit,
    onClearDebugLogs: () -> Unit,
    onClearHistory: () -> Unit,
    eventAttempts: (String) -> Flow<List<WebhookAttemptEntity>>,
    eventFlow: (String) -> Flow<EventEntity?>,
) {
    var selectedDestination by rememberSaveable { mutableStateOf(MainDestination.Home) }
    var selectedDebugLog by remember { mutableStateOf<DebugNotificationEntity?>(null) }
    var selectedEventId by remember { mutableStateOf<String?>(null) }
    var requestParserLog by remember { mutableStateOf<DebugNotificationEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(selectedDestination.subtitleRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                MainDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = selectedDestination == destination,
                        onClick = { selectedDestination = destination },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = stringResource(destination.labelRes),
                            )
                        },
                        label = { Text(stringResource(destination.labelRes)) },
                    )
                }
            }
        },
    ) { padding ->
        when (selectedDestination) {
            MainDestination.Home -> HomeScreen(
                state = state,
                contentPadding = padding,
                onSettingsChange = onSettingsChange,
                onOpenNotificationAccess = onOpenNotificationAccess,
                onOpenAppInfo = onOpenAppInfo,
                onRequestIgnoreBatteryOptimizations = onRequestIgnoreBatteryOptimizations,
            )

            MainDestination.Webhook -> WebhookScreen(
                state = state,
                contentPadding = padding,
                onSettingsChange = onSettingsChange,
                onTestDelivery = onTestDelivery,
                onTestWebhook = onTestWebhook,
                onSimulatePayment = onSimulatePayment,
            )

            MainDestination.Settings -> SettingsScreen(
                state = state,
                contentPadding = padding,
                onOpenGitHub = onOpenGitHub,
                onCheckForUpdates = onCheckForUpdates,
                onOpenUpdate = onOpenUpdate,
                onExportSettings = onExportSettings,
                onImportSettings = onImportSettings,
            )

            MainDestination.History -> HistoryScreen(
                searchQuery = state.historySearchQuery,
                filter = state.historyFilter,
                items = history,
                contentPadding = padding,
                onSearchChange = onHistorySearchChange,
                onFilterChange = onHistoryFilterChange,
                onEventClick = { selectedEventId = it },
                onClearHistory = onClearHistory,
            )

            MainDestination.Debug -> DebugModeScreen(
                state = state,
                debugLogs = debugLogs,
                contentPadding = padding,
                onSettingsChange = onSettingsChange,
                onSearchChange = onDebugSearchChange,
                onDebugLogClick = { selectedDebugLog = it },
                onClearDebugLogs = onClearDebugLogs,
            )
        }
    }

    selectedDebugLog?.let { log ->
        DebugPayloadDialog(
            log = log,
            onDismiss = { selectedDebugLog = null },
            onRequestParser = {
                selectedDebugLog = null
                requestParserLog = log
            },
        )
    }

    requestParserLog?.let { log ->
        MerchantRequestDialog(
            log = log,
            onDismiss = { requestParserLog = null },
        )
    }

    selectedEventId?.let { eventId ->
        val event by remember(eventId) { eventFlow(eventId) }.collectAsState(initial = null)
        event?.let {
            EventDetailDialog(
                event = it,
                attemptsFlow = eventAttempts,
                onDismiss = { selectedEventId = null },
            )
        }
    }
}

private enum class MainDestination(
    @StringRes val labelRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
) {
    Home(
        labelRes = R.string.nav_home,
        subtitleRes = R.string.subtitle_home,
        icon = Icons.Filled.Home,
    ),
    Webhook(
        labelRes = R.string.nav_webhook,
        subtitleRes = R.string.subtitle_webhook,
        icon = Icons.AutoMirrored.Filled.Send,
    ),
    History(
        labelRes = R.string.nav_history,
        subtitleRes = R.string.subtitle_history,
        icon = Icons.AutoMirrored.Filled.List,
    ),
    Debug(
        labelRes = R.string.nav_debug,
        subtitleRes = R.string.subtitle_debug,
        icon = Icons.Filled.Build,
    ),
    Settings(
        labelRes = R.string.nav_settings,
        subtitleRes = R.string.subtitle_settings,
        icon = Icons.Filled.Settings,
    ),
}

/** Shared scrolling body for every tab, so spacing stays identical across screens. */
@Composable
private fun ScreenColumn(
    contentPadding: PaddingValues,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** Small label that groups the cards below it into one context. */
@Composable
private fun GroupHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
private fun HomeScreen(
    state: MainUiState,
    contentPadding: PaddingValues,
    onSettingsChange: (AppSettings) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onRequestIgnoreBatteryOptimizations: () -> Unit,
) {
    ScreenColumn(contentPadding) {
        item { GroupHeader(stringResource(R.string.group_status)) }
        item {
            QrisHookActiveSection(
                settings = state.settings,
                notificationAccessGranted = state.notificationAccessGranted,
                onSettingsChange = onSettingsChange,
            )
        }
        item { GroupHeader(stringResource(R.string.group_permissions)) }
        item {
            AccessSection(
                granted = state.notificationAccessGranted,
                onOpenNotificationAccess = onOpenNotificationAccess,
                onOpenAppInfo = onOpenAppInfo,
            )
        }
        item {
            BatteryOptimizationSection(
                ignoringBatteryOptimizations = state.ignoringBatteryOptimizations,
                onRequestIgnoreBatteryOptimizations = onRequestIgnoreBatteryOptimizations,
            )
        }
    }
}

@Composable
private fun WebhookScreen(
    state: MainUiState,
    contentPadding: PaddingValues,
    onSettingsChange: (AppSettings) -> Unit,
    onTestDelivery: () -> Unit,
    onTestWebhook: (WebhookEndpoint) -> Unit,
    onSimulatePayment: (NotificationProcessor.SimulationMode) -> Unit,
) {
    var editorTarget by remember { mutableStateOf<WebhookEditorTarget?>(null) }

    ScreenColumn(contentPadding) {
        item { GroupHeader(stringResource(R.string.group_destinations)) }
        item {
            WebhookSection(
                settings = state.settings,
                tests = state.webhookTests,
                heartbeats = state.heartbeats,
                onAddWebhook = { editorTarget = WebhookEditorTarget.forNew() },
                onEditWebhook = { editorTarget = WebhookEditorTarget.forId(state.settings, it) },
                onRetryPending = onTestDelivery,
            )
        }
        item {
            MerchantSection(
                settings = state.settings,
                onSettingsChange = onSettingsChange,
                onEditWebhook = { editorTarget = WebhookEditorTarget.forId(state.settings, it) },
            )
        }
        item { GroupHeader(stringResource(R.string.group_testing)) }
        item {
            Section {
                Text(stringResource(R.string.simulate_title), fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.simulate_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSimulatePayment(NotificationProcessor.SimulationMode.IN) }) {
                        Text(stringResource(R.string.simulate_button_in))
                    }
                    OutlinedButton(onClick = { onSimulatePayment(NotificationProcessor.SimulationMode.OUT) }) {
                        Text(stringResource(R.string.simulate_button_out))
                    }
                    Button(onClick = { onSimulatePayment(NotificationProcessor.SimulationMode.ALL) }) {
                        Text(stringResource(R.string.simulate_button_all))
                    }
                }
            }
        }
    }

    editorTarget?.let { target ->
        WebhookEditorSheet(
            settings = state.settings,
            target = target,
            testState = state.webhookTests[target.endpoint.id],
            onSettingsChange = onSettingsChange,
            onTest = onTestWebhook,
            onDismiss = { editorTarget = null },
        )
    }
}

@Composable
private fun SettingsScreen(
    state: MainUiState,
    contentPadding: PaddingValues,
    onOpenGitHub: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdate: (String) -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
) {
    ScreenColumn(contentPadding) {
        item { LanguageSection() }
        item { BackupSection(onExport = onExportSettings, onImport = onImportSettings) }
        item { GroupHeader(stringResource(R.string.group_about)) }
        item {
            AppVersionSection(
                versionName = state.appVersionName,
                versionCode = state.appVersionCode,
                updateState = state.updateState,
                onCheckForUpdates = onCheckForUpdates,
                onOpenUpdate = onOpenUpdate,
            )
        }
        item { OpenSourceSection(onOpenGitHub = onOpenGitHub) }
    }
}

@Composable
private fun HistoryScreen(
    searchQuery: String,
    filter: HistoryFilter,
    items: LazyPagingItems<HistoryItem>,
    contentPadding: PaddingValues,
    onSearchChange: (String) -> Unit,
    onFilterChange: (HistoryFilter) -> Unit,
    onEventClick: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    var confirmClear by remember { mutableStateOf(false) }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.history_clear_title)) },
            text = { Text(stringResource(R.string.history_clear_body)) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClearHistory() }) {
                    Text(stringResource(R.string.history_clear_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
    ScreenColumn(contentPadding) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    SearchField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        label = stringResource(R.string.search_history),
                    )
                }
                IconButton(onClick = { confirmClear = true }, enabled = items.itemCount > 0) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.history_clear_title))
                }
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                HistoryFilter.entries.forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { onFilterChange(option) },
                        label = { Text(stringResource(option.labelRes)) },
                        leadingIcon = if (filter == option) {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        },
                    )
                }
            }
        }

        when {
            items.loadState.refresh is LoadState.Loading -> {
                item { EmptyState(stringResource(R.string.history_loading)) }
            }

            items.loadState.refresh is LoadState.Error -> {
                item { EmptyState(stringResource(R.string.history_error)) }
            }

            items.itemCount == 0 -> {
                item { EmptyState(stringResource(R.string.history_empty)) }
            }

            else -> {
                items(
                    count = items.itemCount,
                    key = { index -> items[index]?.itemKey ?: "history-placeholder-$index" },
                ) { index ->
                    items[index]?.let { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val previous = if (index > 0) items.peek(index - 1) else null
                            if (previous == null || dayKey(previous.atMillis) != dayKey(item.atMillis)) {
                                DayHeader(item.atMillis)
                            }
                            HistoryRow(item = item, onEventClick = onEventClick)
                        }
                    }
                }
            }
        }

        item {
            AppendState(
                loadState = items.loadState.append,
                loadingText = stringResource(R.string.history_loading_more),
                errorText = stringResource(R.string.history_error_more),
            )
        }
    }
}

@Composable
private fun DebugModeScreen(
    state: MainUiState,
    debugLogs: LazyPagingItems<DebugNotificationEntity>,
    contentPadding: PaddingValues,
    onSettingsChange: (AppSettings) -> Unit,
    onSearchChange: (String) -> Unit,
    onDebugLogClick: (DebugNotificationEntity) -> Unit,
    onClearDebugLogs: () -> Unit,
) {
    var showAppPicker by remember { mutableStateOf(false) }

    ScreenColumn(contentPadding) {
        item { GroupHeader(stringResource(R.string.group_debug)) }
        item {
            DebugSettingsSection(
                settings = state.settings,
                onSettingsChange = onSettingsChange,
                onPickApps = { showAppPicker = true },
            )
        }
        item {
            ModeGuideSection(settings = state.settings)
        }
        item {
            MerchantParserContributionSection()
        }
        item {
            GroupHeader(stringResource(R.string.debug_logs_title)) {
                TextButton(onClick = onClearDebugLogs) {
                    Text(stringResource(R.string.clear))
                }
            }
        }
        item {
            SearchField(
                value = state.debugSearchQuery,
                onValueChange = onSearchChange,
                label = stringResource(R.string.search_debug_logs),
            )
        }

        when {
            debugLogs.loadState.refresh is LoadState.Loading -> {
                item { EmptyState(stringResource(R.string.debug_loading)) }
            }

            debugLogs.loadState.refresh is LoadState.Error -> {
                item { EmptyState(stringResource(R.string.debug_error)) }
            }

            debugLogs.itemCount == 0 -> {
                item { EmptyState(stringResource(R.string.debug_empty)) }
            }

            else -> {
                items(
                    count = debugLogs.itemCount,
                    key = { index -> debugLogs[index]?.id ?: "debug-placeholder-$index" },
                ) { index ->
                    debugLogs[index]?.let { log ->
                        DebugLogRow(
                            log = log,
                            onClick = { onDebugLogClick(log) },
                        )
                    }
                }
            }
        }

        item {
            AppendState(
                loadState = debugLogs.loadState.append,
                loadingText = stringResource(R.string.debug_loading_more),
                errorText = stringResource(R.string.debug_error_more),
            )
        }
    }

    if (showAppPicker) {
        AppPickerDialog(
            apps = state.installedApps,
            selectedPackages = state.settings.debugWatchedPackages,
            onSelectedPackagesChange = {
                onSettingsChange(state.settings.copy(debugWatchedPackages = it))
            },
            onDismiss = { showAppPicker = false },
        )
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AppendState(
    loadState: LoadState,
    loadingText: String,
    errorText: String,
) {
    when (loadState) {
        is LoadState.Loading -> EmptyState(loadingText)
        is LoadState.Error -> EmptyState(errorText)
        is LoadState.NotLoading -> Unit
    }
}

@Composable
private fun AccessSection(
    granted: Boolean,
    onOpenNotificationAccess: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    Section {
        Text(stringResource(R.string.access_title), fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(if (granted) R.string.access_enabled else R.string.access_disabled),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        if (!granted) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.access_restricted_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = onOpenNotificationAccess) {
                Text(stringResource(if (granted) R.string.access_open else R.string.access_enable))
            }
            OutlinedButton(onClick = onOpenAppInfo) {
                Text(stringResource(R.string.app_info))
            }
        }
    }
}

@Composable
private fun BatteryOptimizationSection(
    ignoringBatteryOptimizations: Boolean,
    onRequestIgnoreBatteryOptimizations: () -> Unit,
) {
    Section {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            ) {
                Text(stringResource(R.string.battery_title), fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(
                        if (ignoringBatteryOptimizations) R.string.battery_unrestricted else R.string.battery_restricted,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Button(
                enabled = !ignoringBatteryOptimizations,
                onClick = onRequestIgnoreBatteryOptimizations,
            ) {
                Text(stringResource(if (ignoringBatteryOptimizations) R.string.battery_set else R.string.battery_allow))
            }
        }
    }
}

@Composable
private fun QrisHookActiveSection(
    settings: AppSettings,
    notificationAccessGranted: Boolean,
    onSettingsChange: (AppSettings) -> Unit,
) {
    Section {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.active_title), fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(
                        when {
                            !settings.qrisHookActive -> R.string.active_paused
                            !notificationAccessGranted -> R.string.active_waiting
                            else -> R.string.active_running
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Switch(
                checked = settings.qrisHookActive,
                onCheckedChange = {
                    onSettingsChange(settings.copy(qrisHookActive = it))
                },
            )
        }
    }
}

@Composable
private fun BackupSection(
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    var confirmImport by remember { mutableStateOf(false) }

    Section {
        Text(stringResource(R.string.backup_title), fontWeight = FontWeight.SemiBold)
        Text(
            stringResource(R.string.backup_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onExport) { Text(stringResource(R.string.backup_export)) }
            OutlinedButton(onClick = { confirmImport = true }) { Text(stringResource(R.string.backup_import)) }
        }
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text(stringResource(R.string.backup_import_confirm_title)) },
            text = { Text(stringResource(R.string.backup_import_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    onImport()
                }) { Text(stringResource(R.string.backup_import_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun OpenSourceSection(
    onOpenGitHub: () -> Unit,
) {
    Section {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            ) {
                Text(stringResource(R.string.opensource_title), fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.opensource_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            OutlinedButton(onClick = onOpenGitHub) {
                Text(stringResource(R.string.github))
            }
        }
    }
}

@Composable
private fun AppVersionSection(
    versionName: String,
    versionCode: Int,
    updateState: AppUpdateState,
    onCheckForUpdates: () -> Unit,
    onOpenUpdate: (String) -> Unit,
) {
    Section {
        Text(stringResource(R.string.version_title), fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.version_line, versionName, versionCode),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = updateStateText(updateState),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                enabled = updateState !is AppUpdateState.Loading,
                onClick = onCheckForUpdates,
            ) {
                Text(stringResource(if (updateState is AppUpdateState.Loading) R.string.checking else R.string.check_update))
            }

            if (updateState is AppUpdateState.UpdateAvailable) {
                Button(onClick = { onOpenUpdate(updateState.downloadUrl) }) {
                    Text(stringResource(R.string.update))
                }
            }
        }
    }
}

@Composable
private fun updateStateText(updateState: AppUpdateState): String {
    return when (updateState) {
        AppUpdateState.Idle -> stringResource(R.string.update_idle)
        AppUpdateState.Loading -> stringResource(R.string.update_loading)
        is AppUpdateState.UpToDate -> stringResource(R.string.update_up_to_date, updateState.latestVersion)
        is AppUpdateState.UpdateAvailable -> stringResource(R.string.update_available, updateState.latestVersion)
        is AppUpdateState.Error -> {
            val detail = when (updateState.reason) {
                AppUpdateState.Error.Reason.Http ->
                    stringResource(R.string.update_err_http, updateState.detail.toIntOrNull() ?: 0)
                AppUpdateState.Error.Reason.Unreadable -> stringResource(R.string.update_err_read)
                AppUpdateState.Error.Reason.Other -> updateState.detail
            }
            stringResource(R.string.update_failed, detail)
        }
    }
}

@Composable
private fun LanguageSection() {
    // AppCompat stores and restores the choice; "" means follow the system language.
    var selected by remember { mutableStateOf(currentLanguageTag()) }
    val options = listOf(
        "" to R.string.language_system,
        "en" to R.string.language_english,
        "id" to R.string.language_indonesian,
    )

    Section {
        Text(stringResource(R.string.language_title), fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        options.forEach { (tag, labelRes) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selected = tag
                        AppCompatDelegate.setApplicationLocales(
                            if (tag.isEmpty()) {
                                LocaleListCompat.getEmptyLocaleList()
                            } else {
                                LocaleListCompat.forLanguageTags(tag)
                            },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == tag, onClick = null)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(labelRes), modifier = Modifier.padding(vertical = 10.dp))
            }
        }
    }
}

private fun currentLanguageTag(): String {
    val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    return when {
        tag.startsWith("id") || tag.startsWith("in") -> "id"
        tag.startsWith("en") -> "en"
        else -> ""
    }
}

@Composable
private fun DebugSettingsSection(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onPickApps: () -> Unit,
) {
    Section {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.debug_mode_title), fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(
                        when {
                            !settings.debugModeEnabled -> R.string.debug_mode_off
                            settings.debugWatchedPackages.isEmpty() -> R.string.debug_mode_active_no_apps
                            else -> R.string.debug_mode_active
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Switch(
                checked = settings.debugModeEnabled,
                onCheckedChange = {
                    onSettingsChange(settings.copy(debugModeEnabled = it))
                },
            )
        }

        if (settings.debugModeEnabled) {
            Spacer(Modifier.height(12.dp))
            Text(
                pluralStringResource(
                    R.plurals.apps_selected,
                    settings.debugWatchedPackages.size,
                    settings.debugWatchedPackages.size,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onPickApps) {
                Text(stringResource(R.string.select_apps))
            }
        }
    }
}

@Composable
private fun ModeGuideSection(settings: AppSettings) {
    // Each row: QRISMON Active, Debug Mode, behavior.
    val rows = listOf(
        Triple(false, false, R.string.mode_off_off),
        Triple(false, true, R.string.mode_off_on),
        Triple(true, false, R.string.mode_on_off),
        Triple(true, true, R.string.mode_on_on),
    )
    Section {
        Text(stringResource(R.string.mode_guide_title), fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        rows.forEach { (active, debug, behavior) ->
            val current = settings.qrisHookActive == active && settings.debugModeEnabled == debug
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .background(
                        if (current) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                        RoundedCornerShape(8.dp),
                    )
                    .padding(8.dp),
            ) {
                Text(
                    stringResource(
                        R.string.mode_combo,
                        stringResource(if (active) R.string.mode_on else R.string.mode_off),
                        stringResource(if (debug) R.string.mode_on else R.string.mode_off),
                    ) + if (current) " · " + stringResource(R.string.mode_current) else "",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    stringResource(behavior),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun MerchantParserContributionSection() {
    Section {
        Text(stringResource(R.string.request_support_title), fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.request_support_p1),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.request_support_p2),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.request_support_p3),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
private fun AppPickerDialog(
    apps: List<InstalledAppInfo>,
    selectedPackages: Set<String>,
    onSelectedPackagesChange: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var appSearch by remember { mutableStateOf("") }
    val query = appSearch.trim()
    val filteredApps = remember(apps, query) {
        if (query.isBlank()) {
            apps
        } else {
            apps.filter { app ->
                app.label.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.select_apps)) },
        text = {
            Column {
                OutlinedTextField(
                    value = appSearch,
                    onValueChange = { appSearch = it },
                    label = { Text(stringResource(R.string.search_apps)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    pluralStringResource(
                        R.plurals.apps_selected,
                        selectedPackages.size,
                        selectedPackages.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Spacer(Modifier.height(8.dp))
                if (filteredApps.isEmpty()) {
                    EmptyState(stringResource(R.string.no_matching_apps))
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            AppPickerRow(
                                app = app,
                                checked = app.packageName in selectedPackages,
                                onCheckedChange = { isChecked ->
                                    val next = if (isChecked) {
                                        selectedPackages + app.packageName
                                    } else {
                                        selectedPackages - app.packageName
                                    }
                                    onSelectedPackagesChange(next)
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.done))
            }
        },
    )
}

@Composable
private fun AppPickerRow(
    app: InstalledAppInfo,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(app.label, fontWeight = FontWeight.Medium)
            Text(
                app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun DebugLogRow(
    log: DebugNotificationEntity,
    onClick: () -> Unit,
) {
    Section(modifier = Modifier.clickable(onClick = onClick)) {
        Text(log.sourceApp, fontWeight = FontWeight.Medium)
        Text(
            log.sourcePackage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(
            log.title.ifBlank { log.text }.ifBlank { formatMillis(log.capturedAtMillis) },
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun MerchantRequestDialog(
    log: DebugNotificationEntity,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var expectedDetails by rememberSaveable { mutableStateOf("") }
    var payload by rememberSaveable { mutableStateOf(PayloadRedactor.redact(log.payloadJson)) }
    var confirmed by rememberSaveable { mutableStateOf(false) }
    val payloadValid = remember(payload) { runCatching { JSONObject(payload) }.isSuccess }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.request_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(log.sourceApp, fontWeight = FontWeight.Medium)
                Text(
                    log.sourcePackage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                OutlinedTextField(
                    value = expectedDetails,
                    onValueChange = { expectedDetails = it },
                    label = { Text(stringResource(R.string.expected_details_label)) },
                    placeholder = { Text(stringResource(R.string.expected_details_placeholder)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = payload,
                    onValueChange = { payload = it },
                    label = { Text(stringResource(R.string.debug_payload_label)) },
                    isError = !payloadValid,
                    supportingText = {
                        Text(
                            stringResource(
                                if (payloadValid) R.string.payload_masked_hint else R.string.payload_invalid,
                            ),
                        )
                    },
                    textStyle = MaterialTheme.typography.bodySmall,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { confirmed = !confirmed },
                ) {
                    Checkbox(checked = confirmed, onCheckedChange = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.request_consent),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                TextButton(onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) }) {
                    Text(stringResource(R.string.read_privacy))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val info = MerchantParserRequestInfo(
                        appVersion = BuildConfig.VERSION_NAME,
                        androidVersion = "Android ${android.os.Build.VERSION.RELEASE}, " +
                            "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
                        merchantAppName = log.sourceApp,
                        packageName = log.sourcePackage,
                        debugPayload = payload,
                        expectedDetails = expectedDetails,
                    )
                    if (!MerchantParserIssueUrl.payloadFitsUrl(payload)) {
                        // Too long for the URL: user pastes it into the issue form instead.
                        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                            .setPrimaryClip(ClipData.newPlainText("Debug payload", payload))
                        Toast.makeText(context, R.string.payload_copied_paste, Toast.LENGTH_LONG).show()
                    }
                    uriHandler.openUri(MerchantParserIssueUrl.build(info))
                    onDismiss()
                },
                enabled = confirmed && payloadValid,
            ) {
                Text(stringResource(R.string.open_github_issue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun DebugPayloadDialog(
    log: DebugNotificationEntity,
    onDismiss: () -> Unit,
    onRequestParser: () -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(log.sourceApp) },
        text = {
            Text(
                text = log.payloadJson,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Row {
                TextButton(onClick = onRequestParser) {
                    Text(stringResource(R.string.request_support_button))
                }
                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                            as ClipboardManager
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("Notification payload", log.payloadJson),
                        )
                    },
                ) {
                    Text(stringResource(R.string.copy))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

private val HistoryFilter.labelRes: Int
    get() = when (this) {
        HistoryFilter.All -> R.string.history_filter_all
        HistoryFilter.In -> R.string.history_filter_in
        HistoryFilter.Out -> R.string.history_filter_out
        HistoryFilter.Heartbeat -> R.string.history_filter_heartbeat
        HistoryFilter.Failed -> R.string.history_filter_failed
    }

private val EventEntity.isTest: Boolean get() = type == WebhookTestEvent.TYPE
private val EventEntity.isSimulated: Boolean get() = type == QrisPaymentEvent.SIMULATED_TYPE

/** Labelled IN/OUT header so direction never depends on position or colour alone. */
@Composable
private fun DirectionLabel(icon: ImageVector, text: String, trailing: String = "") {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.secondary,
        )
        if (trailing.isNotBlank()) {
            Text(
                text = " · $trailing",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TestBadge(simulated: Boolean = false, mode: String? = null) {
    // Solid fill + icon so fake rows stand out from real money at a glance.
    Surface(
        color = if (simulated) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
        contentColor = if (simulated) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSecondary,
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(if (simulated) R.string.history_simulated_badge else R.string.history_test_badge) +
                    mode?.let { " · $it" }.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun HistoryRow(item: HistoryItem, onEventClick: (String) -> Unit) {
    val clickable = item.eventId?.let { id -> Modifier.clickable { onEventClick(id) } } ?: Modifier
    Section(modifier = clickable) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // Line 1: amount (or heartbeat title) + badge.
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.amount?.let { "Rp$it" } ?: item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.isTest || item.isSimulated) TestBadge(simulated = item.isSimulated, mode = item.simMode)
            }
            // Line 2: direction · source/webhook · time.
            val (icon, label) = when (item.kind) {
                HistoryKind.IN -> Icons.Filled.Notifications to R.string.history_in
                HistoryKind.OUT -> Icons.AutoMirrored.Filled.Send to R.string.history_out
                HistoryKind.HEARTBEAT -> Icons.Filled.Favorite to R.string.history_heartbeat
            }
            DirectionLabel(
                icon = icon,
                text = stringResource(label),
                trailing = (if (item.amount != null) "${item.title} · " else "") + formatTime(item.atMillis),
            )
            item.sender?.takeIf { it.isNotBlank() }?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            when (item.kind) {
                HistoryKind.IN -> IncomingBody(item)
                HistoryKind.OUT -> OutgoingBody(item)
                HistoryKind.HEARTBEAT -> HeartbeatBody(item)
            }
        }
    }
}

@Composable
private fun IncomingBody(item: HistoryItem) {
    Text(
        text = item.subtitle,
        style = MaterialTheme.typography.bodySmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    val status = item.deliveryStatus ?: return
    val (icon, color) = when (status) {
        DeliveryStatus.Sent -> Icons.Filled.CheckCircle to MaterialTheme.colorScheme.primary
        DeliveryStatus.Failed -> Icons.Filled.Warning to MaterialTheme.colorScheme.error
        DeliveryStatus.Skipped -> Icons.Filled.Info to MaterialTheme.colorScheme.secondary
        DeliveryStatus.Pending, DeliveryStatus.Sending -> Icons.Filled.Refresh to MaterialTheme.colorScheme.secondary
    }
    val code = item.responseCode?.let { " · HTTP $it" }.orEmpty()
    val attempts = item.attempts?.takeIf { it > 1 }
        ?.let { " · " + stringResource(R.string.history_attempt_count, it) }.orEmpty()
    StatusLine(icon, color, stringResource(R.string.history_delivery, status.label()) + code + attempts)
}

@Composable
private fun StatusLine(icon: ImageVector, color: androidx.compose.ui.graphics.Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Short, one-line reason; the full error stays in the detail dialog. */
internal fun shortError(error: String): String {
    val e = error.lowercase()
    return when {
        e.isBlank() -> ""
        "unable to resolve host" in e || "unknownhost" in e -> "DNS"
        "timeout" in e || "timed out" in e -> "Timeout"
        "refused" in e -> "Connection refused"
        "ssl" in e || "certificate" in e -> "SSL"
        "cleartext" in e -> "HTTP blocked"
        else -> error.take(32).trim() + if (error.length > 32) "…" else ""
    }
}

/** ✓/✗ plus HTTP code or error, shared by webhook sends and heartbeats. */
@Composable
private fun ResultLine(item: HistoryItem) {
    val (icon, color) = if (item.success) {
        Icons.Filled.CheckCircle to MaterialTheme.colorScheme.primary
    } else {
        Icons.Filled.Warning to MaterialTheme.colorScheme.error
    }
    val attempts = item.attempts?.takeIf { it > 1 }
        ?.let { " · " + stringResource(R.string.history_attempt_count, it) }.orEmpty()
    val text = if (item.success) {
        stringResource(R.string.status_sent) + (item.responseCode?.let { " · HTTP $it" }.orEmpty())
    } else {
        stringResource(R.string.status_failed) + (item.responseCode?.let { " · HTTP $it" }
            ?: shortError(item.error).takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty())
    }
    StatusLine(icon, color, text + attempts)
}

@Composable
private fun UrlLine(url: String) {
    if (url.isBlank()) return
    Text(
        text = url,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.secondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun OutgoingBody(item: HistoryItem) {
    ResultLine(item)
    UrlLine(item.subtitle)
}

@Composable
private fun HeartbeatBody(item: HistoryItem) {
    ResultLine(item)
    val listenerOn = item.listener == true
    Text(
        text = stringResource(if (listenerOn) R.string.heartbeat_listener_on else R.string.heartbeat_listener_off) +
            (item.batt?.takeIf { it >= 0 }?.let { " · " + stringResource(R.string.heartbeat_batt, it) }.orEmpty()),
        style = MaterialTheme.typography.bodySmall,
        color = if (listenerOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
    )
    UrlLine(item.subtitle)
}

@Composable
private fun EventDetailDialog(
    event: EventEntity,
    attemptsFlow: (String) -> Flow<List<WebhookAttemptEntity>>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val attempts by remember(event.eventId) { attemptsFlow(event.eventId) }
        .collectAsState(initial = emptyList())
    val detailJson = remember(event) { eventDetailJson(event) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(event.sourceApp, modifier = Modifier.weight(1f, fill = false))
                if (event.isTest || event.isSimulated) {
                    Spacer(Modifier.width(8.dp))
                    TestBadge(simulated = event.isSimulated)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DirectionLabel(Icons.Filled.Notifications, stringResource(R.string.detail_group_in))
                DetailSection(stringResource(R.string.detail_payment)) {
                    DetailLine(stringResource(R.string.detail_amount), "Rp${event.amount}")
                    DetailLine(stringResource(R.string.detail_merchant), event.merchantId)
                    DetailLine(stringResource(R.string.detail_sender), event.senderName.orEmpty().ifBlank { "-" })
                    DetailLine(stringResource(R.string.detail_source), event.paymentSource.orEmpty().ifBlank { "-" })
                    DetailLine(stringResource(R.string.detail_received), event.receivedAt)
                }

                DetailSection(stringResource(R.string.detail_notification)) {
                    DetailLine(stringResource(R.string.detail_package), event.sourcePackage)
                    DetailLine(stringResource(R.string.detail_title), event.title.ifBlank { "-" })
                    DetailBlock(stringResource(R.string.detail_text), event.text.ifBlank { "-" })
                    DetailBlock(stringResource(R.string.detail_big_text), event.bigText.ifBlank { "-" })
                }

                HorizontalDivider()
                DirectionLabel(Icons.AutoMirrored.Filled.Send, stringResource(R.string.detail_group_out))
                DetailSection(stringResource(R.string.detail_delivery)) {
                    DetailLine(stringResource(R.string.detail_status), event.status.label())
                    DetailLine(stringResource(R.string.detail_attempts), event.attempts.toString())
                    DetailLine(stringResource(R.string.detail_last_error), event.lastError.ifBlank { "-" })
                    DetailLine(
                        stringResource(R.string.detail_last_attempt),
                        event.lastWebhookAttemptAtMillis?.let(::formatMillis) ?: "-",
                    )
                    DetailLine(stringResource(R.string.detail_updated), formatMillis(event.updatedAtMillis))
                }

                DetailSection(stringResource(R.string.detail_webhook_response)) {
                    DetailLine(stringResource(R.string.detail_webhook_target), event.lastWebhookUrl.ifBlank { "-" })
                    DetailLine(stringResource(R.string.detail_code), event.lastResponseCode?.toString() ?: "-")
                    DetailLine(stringResource(R.string.detail_message), event.lastResponseMessage.ifBlank { "-" })
                    DetailBlock(stringResource(R.string.detail_body), event.lastResponseBody.ifBlank { "-" })
                }

                DetailSection(stringResource(R.string.detail_attempt_log)) {
                    if (attempts.isEmpty()) {
                        Text(stringResource(R.string.detail_attempt_empty), style = MaterialTheme.typography.bodySmall)
                    }
                    attempts.forEachIndexed { index, attempt ->
                        AttemptLine(number = attempts.size - index, attempt = attempt)
                    }
                }

                DetailSection(stringResource(R.string.detail_webhook_payload)) {
                    DetailBlock("JSON", WebhookPayloadBuilder.build(event))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                        as ClipboardManager
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("QRIS event detail", detailJson),
                    )
                },
            ) {
                Text(stringResource(R.string.copy))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@Composable
private fun AttemptLine(number: Int, attempt: WebhookAttemptEntity) {
    val status = stringResource(if (attempt.success) R.string.status_sent else R.string.status_failed)
    val code = attempt.responseCode?.let { " $it" }.orEmpty()
    val target = listOf(attempt.webhookName, attempt.webhookUrl).filter { it.isNotBlank() }
        .joinToString(" · ").ifBlank { "-" }
    DetailLine(
        label = "#$number · $status$code · ${formatMillis(attempt.attemptedAtMillis)}",
        value = if (attempt.error.isBlank()) target else "$target\n${attempt.error}",
    )
}

@Composable
private fun DetailSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun DetailBlock(label: String, value: String) {
    DetailLine(label, value)
}

@Composable
private fun DeliveryStatus.label(): String {
    return stringResource(
        when (this) {
            DeliveryStatus.Pending -> R.string.status_pending
            DeliveryStatus.Sending -> R.string.status_sending
            DeliveryStatus.Sent -> R.string.status_sent
            DeliveryStatus.Failed -> R.string.status_failed
            DeliveryStatus.Skipped -> R.string.status_skipped
        },
    )
}

private fun formatTime(millis: Long): String =
    DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(millis))

private fun dayKey(millis: Long): Long =
    java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()

@Composable
private fun DayHeader(millis: Long) {
    val today = dayKey(System.currentTimeMillis())
    val day = dayKey(millis)
    val text = when (day) {
        today -> stringResource(R.string.history_today)
        today - 1 -> stringResource(R.string.history_yesterday)
        else -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}

private fun formatMillis(millis: Long): String {
    return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM)
        .format(Date(millis))
}

private fun eventDetailJson(event: EventEntity): String {
    return jsonObject(
        listOf(
            jsonField("event_id", event.eventId),
            jsonField("type", event.type),
            jsonField("merchant_id", event.merchantId),
            jsonObjectField(
                "payment",
                listOf(
                    jsonField("amount", event.amount),
                    jsonField("currency", event.currency),
                    jsonNullableField("sender_name", event.senderName),
                    jsonNullableField("payment_source", event.paymentSource),
                    jsonNullableField("merchant_name", event.merchantName),
                ),
            ),
            jsonObjectField(
                "notification",
                listOf(
                    jsonField("source_package", event.sourcePackage),
                    jsonField("source_app", event.sourceApp),
                    jsonField("title", event.title),
                    jsonField("text", event.text),
                    jsonField("big_text", event.bigText),
                    jsonField("received_at", event.receivedAt),
                ),
            ),
            jsonObjectField(
                "delivery",
                listOf(
                    jsonField("status", event.status.name),
                    jsonField("attempts", event.attempts.toLong()),
                    jsonField("last_error", event.lastError),
                    jsonNullableField("last_webhook_attempt_at_millis", event.lastWebhookAttemptAtMillis),
                    jsonField("created_at_millis", event.createdAtMillis),
                    jsonField("updated_at_millis", event.updatedAtMillis),
                ),
            ),
            jsonObjectField(
                "webhook_response",
                listOf(
                    jsonNullableField("code", event.lastResponseCode?.toLong()),
                    jsonField("message", event.lastResponseMessage),
                    jsonField("body", event.lastResponseBody),
                ),
            ),
            "\"webhook_payload\":${WebhookPayloadBuilder.build(event)}",
        ),
    )
}

private fun jsonObject(fields: List<String>): String {
    return fields.joinToString(separator = ",", prefix = "{", postfix = "}")
}

private fun jsonObjectField(name: String, fields: List<String>): String {
    return "${jsonQuote(name)}:${jsonObject(fields)}"
}

private fun jsonField(name: String, value: String): String {
    return "${jsonQuote(name)}:${jsonQuote(value)}"
}

private fun jsonField(name: String, value: Long): String {
    return "${jsonQuote(name)}:$value"
}

private fun jsonNullableField(name: String, value: String?): String {
    return if (value == null) {
        "${jsonQuote(name)}:null"
    } else {
        jsonField(name, value)
    }
}

private fun jsonNullableField(name: String, value: Long?): String {
    return if (value == null) {
        "${jsonQuote(name)}:null"
    } else {
        jsonField(name, value)
    }
}

private fun jsonQuote(value: String): String {
    return buildString {
        append('"')
        value.forEach { char ->
            when (char) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> {
                    if (char.code < 0x20) {
                        append("\\u")
                        append(char.code.toString(16).padStart(4, '0'))
                    } else {
                        append(char)
                    }
                }
            }
        }
        append('"')
    }
}

@Composable
private fun EmptyState(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
internal fun Section(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

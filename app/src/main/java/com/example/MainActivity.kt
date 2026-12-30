package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.SettingsRemote
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.PinPairingDialog
import com.example.ui.components.TextPasteSheet
import com.example.ui.components.VoiceRemoteSheet
import com.example.ui.screens.AutomationsScreen
import com.example.ui.screens.DiagnoseScreen
import com.example.ui.screens.RemoteScreen
import com.example.ui.screens.TvsScreen
import com.example.ui.screens.WidgetStudioScreen
import com.example.ui.theme.DeckRemoteTheme
import com.example.viewmodel.DeckRemoteViewModel

private enum class DeckDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    REMOTE("remote", "Remote", Icons.Rounded.SettingsRemote, Icons.Outlined.SettingsRemote),
    TVS("tvs", "TVs", Icons.Rounded.Tv, Icons.Outlined.Tv),
    AUTOMATIONS("automations", "Auto", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    WIDGET("widget", "Widget", Icons.Rounded.Widgets, Icons.Outlined.Widgets),
    DIAGNOSE("diagnose", "Diagnose", Icons.Rounded.HealthAndSafety, Icons.Outlined.HealthAndSafety)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as DeckRemoteApp
        setContent {
            val viewModel: DeckRemoteViewModel = viewModel(
                factory = DeckRemoteViewModel.Factory(app, app.container)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DeckRemoteTheme(darkTheme = uiState.preferences.darkMode) {
                DeckRemoteRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun DeckRemoteRoot(viewModel: DeckRemoteViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val debugLogs by viewModel.debugLogs.collectAsStateWithLifecycle()
    val pinPairing by viewModel.pinPairingState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(DeckDestination.REMOTE) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showTextSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (currentTab != DeckDestination.REMOTE) {
        BackHandler { currentTab = DeckDestination.REMOTE }
    }

    LaunchedEffect(uiState.feedback) {
        val fb = uiState.feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = fb.message,
            duration = SnackbarDuration.Short
        )
        viewModel.dismissFeedback()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    val isErr = uiState.feedback?.isError == true
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (isErr) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (isErr) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        DeckDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_tab_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        DeckDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 640.dp).fillMaxSize()
                    when (currentTab) {
                        DeckDestination.REMOTE -> RemoteScreen(
                            uiState = uiState,
                            onOpenTvs = { currentTab = DeckDestination.TVS },
                            onOpenVoice = { showVoiceSheet = true },
                            onOpenTextPaste = { showTextSheet = true },
                            onPasteAndSendQuick = { viewModel.pasteClipboardAndSend() },
                            onToggleEditLayout = { viewModel.setEditLayoutMode(!uiState.isEditLayoutMode) },
                            onResetLayout = { viewModel.resetLayout() },
                            onMoveModule = viewModel::moveModule,
                            onToggleModuleVisibility = viewModel::toggleModuleVisibility,
                            onNavModeChange = viewModel::setNavMode,
                            onDensityChange = viewModel::setControlDensity,
                            onToggleFitOneScreen = viewModel::setFitOneScreen,
                            onRemoteStyleChange = viewModel::setRemoteStyle,
                            onPowerToggle = viewModel::togglePower,
                            onIrcc = viewModel::sendIrcc,
                            onSetVolume = viewModel::setVolumeDirect,
                            onSwitchInputUri = viewModel::switchInputUri,
                            onLaunchApp = viewModel::launchApp,
                            onOpenTroubleshoot = {
                                currentTab = DeckDestination.DIAGNOSE
                                viewModel.runDiagnostics()
                            },
                            modifier = contentModifier
                        )
                        DeckDestination.TVS -> TvsScreen(
                            uiState = uiState,
                            onScanWifi = viewModel::scanForTvs,
                            onSaveTv = viewModel::saveTv,
                            onDeleteTv = viewModel::deleteTv,
                            onSelectTv = { tv ->
                                viewModel.connectToTv(tv)
                                currentTab = DeckDestination.REMOTE
                            },
                            onWakeTv = { tv -> viewModel.sendWakeOnLan(tv) },
                            onPairPin = { tv -> viewModel.startPinPairing(tv) },
                            onToggleFavorite = viewModel::toggleFavoriteTv,
                            onToggleAutoReconnect = viewModel::setAutoReconnect,
                            onToggleDarkMode = viewModel::setDarkMode,
                            onToggleHaptics = viewModel::setHapticsEnabled,
                            onExportSettings = viewModel::exportSettingsBackup,
                            onImportSettings = viewModel::importSettingsBackup,
                            modifier = contentModifier
                        )
                        DeckDestination.AUTOMATIONS -> AutomationsScreen(
                            uiState = uiState,
                            onSaveAutomation = { name, tvId, scheduled, hour, minute, mask, steps ->
                                viewModel.saveAutomation(
                                    name = name,
                                    tvId = tvId,
                                    isScheduled = scheduled,
                                    hour = hour,
                                    minute = minute,
                                    daysMask = mask,
                                    actions = steps
                                )
                            },
                            onToggleAutomation = viewModel::toggleAutomation,
                            onRunNow = viewModel::runAutomationNow,
                            onDeleteAutomation = viewModel::deleteAutomation,
                            modifier = contentModifier
                        )
                        DeckDestination.WIDGET -> WidgetStudioScreen(
                            uiState = uiState,
                            onSaveWidgetConfig = viewModel::saveWidgetConfig,
                            modifier = contentModifier
                        )
                        DeckDestination.DIAGNOSE -> DiagnoseScreen(
                            uiState = uiState,
                            debugLogs = debugLogs,
                            onRunDiagnostics = viewModel::runDiagnostics,
                            onRescanAndFixIp = viewModel::rescanAndFixIp,
                            onSendWake = { viewModel.sendWakeOnLan() },
                            onOpenTvs = { currentTab = DeckDestination.TVS },
                            onPairPin = { viewModel.startPinPairing() },
                            onFixPort80 = { viewModel.fixTvPortTo80() },
                            onCopyLogs = viewModel::copyDebugLogs,
                            onSaveLogsToUri = viewModel::saveDebugLogsToUri,
                            onBuildExportText = viewModel::buildDebugLogExport,
                            onClearLogs = viewModel::clearDebugLogs,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    if (pinPairing.tv != null) {
        PinPairingDialog(
            state = pinPairing,
            onSubmitPin = viewModel::submitPinPairing,
            onSavePsk = viewModel::saveAndVerifyPsk,
            onRetry = { viewModel.startPinPairing(pinPairing.tv) },
            onDismiss = viewModel::dismissPinPairing
        )
    }

    if (showVoiceSheet) {
        VoiceRemoteSheet(
            voiceState = uiState.voiceState,
            onListeningChange = viewModel::updateVoiceListening,
            onRmsChange = viewModel::updateVoiceRms,
            onPartialText = viewModel::updateVoicePartial,
            onTranscript = viewModel::handleVoiceTranscript,
            onError = viewModel::setVoiceError,
            onDismiss = { showVoiceSheet = false }
        )
    }

    if (showTextSheet) {
        TextPasteSheet(
            clipboardHistory = uiState.preferences.clipboardHistory,
            onReadClipboard = viewModel::readPhoneClipboard,
            onCopyToClipboard = viewModel::copyToPhoneClipboard,
            onSendToTv = viewModel::sendTextToTv,
            onDismiss = { showTextSheet = false }
        )
    }
}

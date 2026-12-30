package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.RemoteModuleEntity
import com.example.data.model.BraviaIrcc
import com.example.data.model.ConnectionState
import com.example.data.model.ControlDensity
import com.example.data.model.NavMode
import com.example.data.model.RemoteModuleType
import com.example.data.model.RemoteStyle
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.EditableModuleCard
import com.example.viewmodel.DeckUiState

@Composable
fun RemoteScreen(
    uiState: DeckUiState,
    onOpenTvs: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenTextPaste: () -> Unit,
    onPasteAndSendQuick: () -> Unit,
    onToggleEditLayout: () -> Unit,
    onResetLayout: () -> Unit,
    onMoveModule: (String, Int) -> Unit,
    onToggleModuleVisibility: (String) -> Unit,
    onNavModeChange: (NavMode) -> Unit,
    onDensityChange: (ControlDensity) -> Unit,
    onToggleFitOneScreen: (Boolean) -> Unit,
    onRemoteStyleChange: (RemoteStyle) -> Unit,
    onPowerToggle: () -> Unit,
    onIrcc: (BraviaIrcc) -> Unit,
    onSetVolume: (Int) -> Unit,
    onSwitchInputUri: (String, String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenTroubleshoot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = uiState.preferences.controlDensity.scaleFactor
    val currentStyle = uiState.preferences.remoteStyle
    val isTvPoweredOn = uiState.statusSnapshot.isPoweredOn && uiState.connectionState == ConnectionState.CONNECTED
    val modules = uiState.modules.ifEmpty {
        RemoteModuleType.entries.map {
            RemoteModuleEntity(it.name, it.defaultOrder, it.defaultVisible)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConnectionStatusPill(
                tvName = uiState.activeTv?.name,
                state = uiState.connectionState,
                latencyMs = uiState.statusSnapshot.latencyMs,
                onClick = {
                    if (uiState.connectionState == ConnectionState.OFFLINE || uiState.connectionState == ConnectionState.AUTH_ERROR) {
                        onOpenTroubleshoot()
                    } else {
                        onOpenTvs()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { onToggleFitOneScreen(currentStyle != RemoteStyle.FIT_ONE) },
                modifier = Modifier.testTag("btn_toggle_fit_screen")
            ) {
                Icon(
                    imageVector = if (currentStyle == RemoteStyle.FIT_ONE) Icons.Rounded.ViewStream else Icons.Rounded.FitScreen,
                    contentDescription = if (currentStyle == RemoteStyle.FIT_ONE) "Switch to scrollable remote" else "Fit all controls on screen",
                    tint = if (currentStyle == RemoteStyle.FIT_ONE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (currentStyle == RemoteStyle.MODULAR) {
                IconButton(
                    onClick = onToggleEditLayout,
                    modifier = Modifier.testTag("btn_edit_layout")
                ) {
                    Icon(
                        imageVector = if (uiState.isEditLayoutMode) Icons.Rounded.Check else Icons.Rounded.Tune,
                        contentDescription = "Edit remote layout",
                        tint = if (uiState.isEditLayoutMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Remote Style Switcher: Modular / One Screen / X800H / Classic W630B
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RemoteStyle.entries.forEach { style ->
                FilterChip(
                    selected = currentStyle == style,
                    onClick = { onRemoteStyleChange(style) },
                    label = { Text(style.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("chip_remote_style_${style.name.lowercase()}")
                )
            }
        }

        when (currentStyle) {
            RemoteStyle.FIT_ONE -> {
                FitScreenRemoteContent(
                    isPoweredOn = isTvPoweredOn,
                    isMuted = uiState.statusSnapshot.isMuted,
                    navMode = uiState.preferences.navMode,
                    onNavModeChange = onNavModeChange,
                    onPowerToggle = onPowerToggle,
                    onOpenVoice = onOpenVoice,
                    onOpenText = onOpenTextPaste,
                    onPasteQuick = onPasteAndSendQuick,
                    onIrcc = onIrcc,
                    onSwitchInputUri = onSwitchInputUri,
                    onLaunchApp = onLaunchApp,
                    modifier = Modifier.weight(1f)
                )
                return@Column
            }
            RemoteStyle.X800H -> {
                X800hRemoteContent(
                    isPoweredOn = isTvPoweredOn,
                    isMuted = uiState.statusSnapshot.isMuted,
                    navMode = uiState.preferences.navMode,
                    onNavModeChange = onNavModeChange,
                    onPowerToggle = onPowerToggle,
                    onOpenVoice = onOpenVoice,
                    onOpenText = onOpenTextPaste,
                    onPasteQuick = onPasteAndSendQuick,
                    onIrcc = onIrcc,
                    onLaunchApp = onLaunchApp,
                    modifier = Modifier.weight(1f)
                )
                return@Column
            }
            RemoteStyle.CLASSIC_W630B -> {
                ClassicBraviaRemoteContent(
                    isPoweredOn = isTvPoweredOn,
                    isMuted = uiState.statusSnapshot.isMuted,
                    navMode = uiState.preferences.navMode,
                    onNavModeChange = onNavModeChange,
                    onPowerToggle = onPowerToggle,
                    onOpenVoice = onOpenVoice,
                    onOpenText = onOpenTextPaste,
                    onPasteQuick = onPasteAndSendQuick,
                    onIrcc = onIrcc,
                    onLaunchApp = onLaunchApp,
                    modifier = Modifier.weight(1f)
                )
                return@Column
            }
            RemoteStyle.MODULAR -> Unit
        }

        AnimatedVisibility(visible = uiState.isEditLayoutMode) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Customize Controls",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = onResetLayout,
                            modifier = Modifier.testTag("btn_reset_layout")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset layout", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControlDensity.entries.forEach { density ->
                            FilterChip(
                                selected = uiState.preferences.controlDensity == density,
                                onClick = { onDensityChange(density) },
                                label = { Text(density.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    Text(
                        text = "Use ↑ ↓ to reorder sections and the eye icon to hide or show blocks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(
                items = modules,
                key = { _, item -> item.moduleType }
            ) { index, moduleEntity ->
                val type = runCatching { RemoteModuleType.valueOf(moduleEntity.moduleType) }.getOrNull()
                    ?: return@itemsIndexed

                EditableModuleCard(
                    title = type.title,
                    subtitle = type.subtitle,
                    isEditMode = uiState.isEditLayoutMode,
                    isVisible = moduleEntity.isVisible,
                    canMoveUp = index > 0,
                    canMoveDown = index < modules.lastIndex,
                    onMoveUp = { onMoveModule(moduleEntity.moduleType, -1) },
                    onMoveDown = { onMoveModule(moduleEntity.moduleType, +1) },
                    onToggleVisibility = { onToggleModuleVisibility(moduleEntity.moduleType) }
                ) {
                    when (type) {
                        RemoteModuleType.POWER_BAR -> PowerQuickBarModule(
                            isPoweredOn = uiState.statusSnapshot.isPoweredOn && uiState.connectionState == ConnectionState.CONNECTED,
                            scale = scale,
                            onPowerToggle = onPowerToggle,
                            onOpenVoice = onOpenVoice,
                            onOpenText = onOpenTextPaste,
                            onPasteAndSend = onPasteAndSendQuick,
                            onSleep = { onIrcc(BraviaIrcc.SLEEP) },
                            onPictureOff = { onIrcc(BraviaIrcc.PICTURE_OFF) }
                        )
                        RemoteModuleType.NAV_PAD -> NavigationModule(
                            navMode = uiState.preferences.navMode,
                            scale = scale,
                            onNavModeChange = onNavModeChange,
                            onIrcc = onIrcc
                        )
                        RemoteModuleType.VOLUME_CHANNEL -> VolumeChannelModule(
                            volume = uiState.statusSnapshot.volume,
                            maxVolume = uiState.statusSnapshot.maxVolume.coerceAtLeast(100),
                            isMuted = uiState.statusSnapshot.isMuted,
                            scale = scale,
                            onSetVolume = onSetVolume,
                            onIrcc = onIrcc
                        )
                        RemoteModuleType.PLAYBACK -> PlaybackModule(scale = scale, onIrcc = onIrcc)
                        RemoteModuleType.INPUTS -> InputsModule(
                            scale = scale,
                            activeInput = uiState.statusSnapshot.activeInput,
                            onSwitchInput = onSwitchInputUri,
                            onInputMenu = { onIrcc(BraviaIrcc.INPUT) },
                            onLiveTv = { onIrcc(BraviaIrcc.TV) }
                        )
                        RemoteModuleType.QUICK_APPS -> QuickAppsModule(scale = scale, onLaunchApp = onLaunchApp)
                        RemoteModuleType.COLOR_OPTIONS -> OptionsAndColorKeysModule(scale = scale, onIrcc = onIrcc)
                        RemoteModuleType.NUMPAD -> NumpadModule(scale = scale, onIrcc = onIrcc)
                    }
                }
            }
        }
    }
}

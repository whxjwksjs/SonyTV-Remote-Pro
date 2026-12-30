package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.DiagnosticFixType
import com.example.data.model.DiagnosticStatus
import com.example.data.model.DiagnosticStepResult
import com.example.data.remote.DebugLogEntry
import com.example.ui.components.DebugLogsSection
import com.example.ui.theme.AmberStandby
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.PowerRed
import com.example.viewmodel.DeckUiState

@Composable
fun DiagnoseScreen(
    uiState: DeckUiState,
    debugLogs: List<DebugLogEntry>,
    onRunDiagnostics: () -> Unit,
    onRescanAndFixIp: () -> Unit,
    onSendWake: () -> Unit,
    onOpenTvs: () -> Unit,
    onPairPin: () -> Unit,
    onFixPort80: () -> Unit,
    onCopyLogs: () -> Unit,
    onSaveLogsToUri: (android.net.Uri) -> Unit,
    onBuildExportText: () -> String,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Auto Troubleshoot",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (uiState.activeTv != null) {
                    "Testing ${uiState.activeTv.name} (${uiState.activeTv.ipAddress})"
                } else {
                    "Checks Wi-Fi, IP reachability, Sony Bravia API, and PSK auth"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRunDiagnostics,
                    enabled = !uiState.isRunningDiagnostics,
                    modifier = Modifier.weight(1f).testTag("btn_run_diagnostics")
                ) {
                    if (uiState.isRunningDiagnostics) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Running…")
                    } else {
                        Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Run Checks")
                    }
                }
                OutlinedButton(
                    onClick = onRescanAndFixIp,
                    enabled = !uiState.isScanningTvs,
                    modifier = Modifier.weight(0.8f).testTag("btn_fix_ip_scan")
                ) {
                    Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Find IP")
                }
            }
        }

        if (uiState.diagnosticSteps.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("What gets checked automatically:", style = MaterialTheme.typography.titleMedium)
                        Text("1. Active Wi-Fi transport and local IPv4 subnet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("2. TCP port reachability & latency to your Sony TV", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("3. Sony Bravia JSON-RPC endpoint (/sony/system)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("4. Pre-Shared Key (PSK) authentication match", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("5. Standby vs active power state with Wake-on-LAN option", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(uiState.diagnosticSteps, key = { it.id }) { step ->
                DiagnosticStepCard(
                    step = step,
                    onFixClick = { fix ->
                        when (fix) {
                            DiagnosticFixType.OPEN_WIFI_SETTINGS -> {
                                runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                            }
                            DiagnosticFixType.SEND_WOL -> onSendWake()
                            DiagnosticFixType.RESCAN_SUBNET -> onRescanAndFixIp()
                            DiagnosticFixType.EDIT_PSK -> onOpenTvs()
                            DiagnosticFixType.PAIR_PIN -> onPairPin()
                            DiagnosticFixType.FIX_PORT_80 -> onFixPort80()
                            DiagnosticFixType.RETRY -> onRunDiagnostics()
                        }
                    }
                )
            }
        }

        item {
            DebugLogsSection(
                logs = debugLogs,
                onCopyLogs = onCopyLogs,
                onSaveLogsToUri = onSaveLogsToUri,
                onBuildExportText = onBuildExportText,
                onClearLogs = onClearLogs
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("QUICK SONY TV CHECKLIST", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("• Enable Remote Start in Settings → Network → Remote Device Settings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• Set IP Control Auth to Normal and Pre-Shared Key", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• Keep phone and TV on the same Wi-Fi band / VLAN", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun DiagnosticStepCard(
    step: DiagnosticStepResult,
    onFixClick: (DiagnosticFixType) -> Unit
) {
    val (tint, icon) = when (step.status) {
        DiagnosticStatus.PASS -> EmeraldOnline to Icons.Rounded.CheckCircle
        DiagnosticStatus.WARN -> AmberStandby to Icons.Rounded.Warning
        DiagnosticStatus.FAIL -> PowerRed to Icons.Rounded.Error
        DiagnosticStatus.RUNNING -> MaterialTheme.colorScheme.primary to Icons.Rounded.Refresh
        DiagnosticStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant to Icons.Rounded.HourglassEmpty
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (step.status == DiagnosticStatus.RUNNING) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = tint)
                } else {
                    Icon(icon, contentDescription = step.status.name, tint = tint, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(step.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(step.status.name, style = MaterialTheme.typography.labelSmall, color = tint)
            }
            if (step.detail.isNotBlank()) {
                Text(step.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            if (step.recommendation.isNotBlank()) {
                Text(step.recommendation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (step.fixActionLabel != null && step.fixActionType != null) {
                Spacer(Modifier.height(2.dp))
                OutlinedButton(onClick = { onFixClick(step.fixActionType) }) {
                    Text(step.fixActionLabel)
                }
            }
        }
    }
}

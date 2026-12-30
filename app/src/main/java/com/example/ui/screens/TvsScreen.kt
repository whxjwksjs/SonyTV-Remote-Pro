package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SavedTvEntity
import com.example.data.model.ConnectionState
import com.example.data.model.DiscoveredTv
import com.example.ui.theme.EmeraldOnline
import com.example.viewmodel.DeckUiState

@Composable
fun TvsScreen(
    uiState: DeckUiState,
    onScanWifi: () -> Unit,
    onSaveTv: (SavedTvEntity, Boolean) -> Unit,
    onDeleteTv: (SavedTvEntity) -> Unit,
    onSelectTv: (SavedTvEntity) -> Unit,
    onWakeTv: (SavedTvEntity) -> Unit,
    onPairPin: (SavedTvEntity) -> Unit,
    onToggleFavorite: (SavedTvEntity) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onExportSettings: (Uri) -> Unit,
    onImportSettings: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingTv by remember { mutableStateOf<SavedTvEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    val exportSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportSettings(uri) }
    val importSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportSettings(uri) }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Sony TVs", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                    Text("Save, scan, and auto-connect over Wi-Fi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { editingTv = null; showAddDialog = true },
                    modifier = Modifier.testTag("btn_add_tv")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add TV")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onScanWifi,
                enabled = !uiState.isScanningTvs,
                modifier = Modifier.fillMaxWidth().testTag("btn_scan_wifi")
            ) {
                if (uiState.isScanningTvs) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Scanning Wi-Fi for Sony TVs…")
                } else {
                    Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan Wi-Fi Network (SSDP)")
                }
            }
        }

        if (uiState.discoveredTvs.isNotEmpty()) {
            item {
                Text("DISCOVERED ON WI-FI", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            items(uiState.discoveredTvs, key = { it.ipAddress }) { found: DiscoveredTv ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Tv, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(found.friendlyName, style = MaterialTheme.typography.titleSmall)
                            Text("${found.ipAddress}:${found.port} · ${found.modelName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = {
                                editingTv = SavedTvEntity(
                                    name = found.friendlyName,
                                    ipAddress = found.ipAddress,
                                    port = found.port,
                                    modelName = found.modelName,
                                    udn = found.udn
                                )
                                showAddDialog = true
                            }
                        ) { Text("Pair") }
                    }
                }
            }
        }

        if (uiState.savedTvs.isEmpty()) {
            item {
                EmptyTvsBanner(onAddClick = { editingTv = null; showAddDialog = true })
            }
        } else {
            item {
                Text("SAVED TVS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(uiState.savedTvs, key = { it.id }) { tv ->
                val isActive = uiState.activeTv?.id == tv.id
                val isConnected = isActive && uiState.connectionState == ConnectionState.CONNECTED
                SavedTvCard(
                    tv = tv,
                    isActive = isActive,
                    isConnected = isConnected,
                    onSelect = { onSelectTv(tv) },
                    onWake = { onWakeTv(tv) },
                    onPairPin = { onPairPin(tv) },
                    onFavorite = { onToggleFavorite(tv) },
                    onEdit = { editingTv = tv; showAddDialog = true },
                    onDelete = { onDeleteTv(tv) }
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PREFERENCES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PreferenceToggleRow("Auto-reconnect on Wi-Fi", "Quickly restores dropped TV links", uiState.preferences.autoReconnect, onToggleAutoReconnect)
                    PreferenceToggleRow("Tactile haptics", "Subtle vibration on remote taps", uiState.preferences.hapticsEnabled, onToggleHaptics)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { exportSettingsLauncher.launch("DeckRemote-settings.json") },
                            modifier = Modifier.weight(1f)
                        ) { Text("Export settings") }
                        OutlinedButton(
                            onClick = { importSettingsLauncher.launch(arrayOf("application/json", "text/json")) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Import settings") }
                    }
                    Text(
                        "Backups include app preferences and widget layout. Saved TV devices and login credentials are excluded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark mode theme", style = MaterialTheme.typography.titleSmall)
                            Text("Obsidian OLED default", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = uiState.preferences.darkMode, onCheckedChange = onToggleDarkMode)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditTvDialog(
            initial = editingTv,
            onDismiss = { showAddDialog = false },
            onSave = { tv ->
                onSaveTv(tv, true)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun EmptyTvsBanner(onAddClick: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_tv_hero_1798587437539) else null
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AsyncImage(
                model = R.drawable.img_tv_hero_1798587437539,
                contentDescription = stringResource(R.string.cd_tv_hero),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(stringResource(R.string.empty_tvs_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.empty_tvs_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("TV Setup: Settings → Network → Home Network → IP Control → Pre-Shared Key", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Button(onClick = onAddClick, modifier = Modifier.fillMaxWidth()) {
                Text("Add Your Sony TV")
            }
        }
    }
}

@Composable
private fun SavedTvCard(
    tv: SavedTvEntity,
    isActive: Boolean,
    isConnected: Boolean,
    onSelect: () -> Unit,
    onWake: () -> Unit,
    onPairPin: () -> Unit,
    onFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isConnected) Icons.Rounded.CheckCircle else Icons.Rounded.Tv,
                        contentDescription = null,
                        tint = if (isConnected) EmeraldOnline else MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(tv.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val modelSuffix = if (tv.modelName.isNotBlank() && !tv.name.contains(tv.modelName, ignoreCase = true)) " · ${tv.modelName}" else ""
                    Text("${tv.ipAddress}:${tv.port}$modelSuffix", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (tv.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Favorite TV",
                        tint = if (tv.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val authStatus = when {
                    tv.psk.isNotBlank() && tv.authCookie.isNotBlank() -> "PSK + PIN ready"
                    tv.psk.isNotBlank() -> "PSK configured"
                    tv.authCookie.isNotBlank() -> "PIN paired"
                    else -> "Not paired"
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = authStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tv.psk.isBlank() && tv.authCookie.isBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tv.authCookie.isBlank() && tv.psk.isBlank()) {
                        TextButton(onClick = onPairPin, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                            Text("Pair PIN", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row {
                    IconButton(onClick = onWake) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Wake TV", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit TV")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete TV", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AddEditTvDialog(
    initial: SavedTvEntity?,
    onDismiss: () -> Unit,
    onSave: (SavedTvEntity) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var room by remember(initial) { mutableStateOf(initial?.room ?: "Living Room") }
    var ip by remember(initial) { mutableStateOf(initial?.ipAddress ?: "") }
    var psk by remember(initial) { mutableStateOf(initial?.psk ?: "") }
    var mac by remember(initial) { mutableStateOf(initial?.macAddress ?: "") }
    var port by remember(initial) { mutableStateOf((initial?.port ?: 80).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial?.id ?: 0L > 0L) "Edit Sony TV" else "Add Sony TV") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("TV Name") }, placeholder = { Text("Living Room OLED") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("input_tv_name"))
                OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("IP Address *") }, placeholder = { Text("192.168.1.50") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("input_tv_ip"))
                OutlinedTextField(value = psk, onValueChange = { psk = it }, label = { Text("Pre-Shared Key (PSK)") }, placeholder = { Text("e.g. 0000") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("input_tv_psk"))
                OutlinedTextField(value = mac, onValueChange = { mac = it }, label = { Text("MAC Address (for Wake-on-LAN)") }, placeholder = { Text("AA:BB:CC:DD:EE:FF") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = port, onValueChange = { port = it.filter { c -> c.isDigit() } }, label = { Text("Port (default 80)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = ip.isNotBlank(),
                onClick = {
                    val saved = (initial ?: SavedTvEntity(name = "", ipAddress = "")).copy(
                        name = name.trim().ifBlank { "Sony TV (${ip.trim()})" },
                        room = room.trim().ifBlank { "Living Room" },
                        ipAddress = ip.trim(),
                        psk = psk.trim(),
                        macAddress = mac.trim(),
                        port = port.toIntOrNull()?.coerceIn(1, 65535) ?: 80
                    )
                    onSave(saved)
                },
                modifier = Modifier.testTag("btn_save_tv")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

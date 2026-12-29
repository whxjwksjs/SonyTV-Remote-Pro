package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.automation.AutomationCodec
import com.example.data.local.AutomationEntity
import com.example.data.model.AutomationActionStep
import com.example.data.model.AutomationActionType
import com.example.viewmodel.DeckUiState
import kotlin.math.roundToInt

@Composable
fun AutomationsScreen(
    uiState: DeckUiState,
    onSaveAutomation: (String, Long, Boolean, Int, Int, Int, List<AutomationActionStep>) -> Unit,
    onToggleAutomation: (AutomationEntity) -> Unit,
    onRunNow: (AutomationEntity) -> Unit,
    onDeleteAutomation: (AutomationEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreate by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    var presetHour by remember { mutableIntStateOf(20) }
    var presetMinute by remember { mutableIntStateOf(0) }
    var presetScheduled by remember { mutableStateOf(true) }
    var presetActions by remember { mutableStateOf<List<AutomationActionStep>>(emptyList()) }

    val defaultTvId = uiState.activeTv?.id ?: uiState.savedTvs.firstOrNull()?.id ?: -1L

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
                    Text("Automations", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                    Text("Schedules & one-tap TV scenes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = {
                        presetName = ""
                        presetHour = 20
                        presetMinute = 0
                        presetScheduled = true
                        presetActions = listOf(AutomationActionStep(AutomationActionType.POWER_ON), AutomationActionStep(AutomationActionType.SET_VOLUME, 22))
                        showCreate = true
                    },
                    modifier = Modifier.testTag("btn_add_automation")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        item {
            Text("QUICK TEMPLATES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = {
                    presetName = "Movie Night"
                    presetScheduled = false
                    presetActions = listOf(
                        AutomationActionStep(AutomationActionType.POWER_ON),
                        AutomationActionStep(AutomationActionType.INPUT_HDMI_1),
                        AutomationActionStep(AutomationActionType.SET_VOLUME, 28)
                    )
                    showCreate = true
                }) { Text("Movie Night") }
                OutlinedButton(onClick = {
                    presetName = "Bedtime Off"
                    presetScheduled = true
                    presetHour = 23
                    presetMinute = 30
                    presetActions = listOf(AutomationActionStep(AutomationActionType.POWER_OFF))
                    showCreate = true
                }) { Text("Bedtime Off") }
                OutlinedButton(onClick = {
                    presetName = "Morning TV"
                    presetScheduled = true
                    presetHour = 7
                    presetMinute = 30
                    presetActions = listOf(
                        AutomationActionStep(AutomationActionType.POWER_ON),
                        AutomationActionStep(AutomationActionType.INPUT_TV),
                        AutomationActionStep(AutomationActionType.SET_VOLUME, 15)
                    )
                    showCreate = true
                }) { Text("Morning TV") }
            }
        }

        if (uiState.automations.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                        Text(stringResource(R.string.empty_automations_title), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.empty_automations_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(uiState.automations, key = { it.id }) { auto ->
                val steps = remember(auto.actionsSerialized) { AutomationCodec.decode(auto.actionsSerialized) }
                val tvName = uiState.savedTvs.firstOrNull { it.id == auto.tvId }?.name ?: "Any Sony TV"
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (auto.isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (auto.isScheduled) Icons.Rounded.Schedule else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (auto.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(auto.name, style = MaterialTheme.typography.titleMedium)
                                val sched = if (auto.isScheduled) {
                                    "${AutomationCodec.formatTime(auto.hour, auto.minute)} · ${AutomationCodec.formatDays(auto.daysMask)}"
                                } else "One-tap scene"
                                Text("$sched · $tvName", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = auto.isEnabled, onCheckedChange = { onToggleAutomation(auto) })
                        }
                        Text(
                            text = steps.joinToString(" → ") { step ->
                                if (step.type == AutomationActionType.SET_VOLUME) "Vol ${step.value}" else step.type.label
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = { onRunNow(auto) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Run Now")
                            }
                            IconButton(onClick = { onDeleteAutomation(auto) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete automation", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateAutomationDialog(
            initialName = presetName,
            initialScheduled = presetScheduled,
            initialHour = presetHour,
            initialMinute = presetMinute,
            initialActions = presetActions,
            onDismiss = { showCreate = false },
            onSave = { name, scheduled, hour, minute, mask, steps ->
                onSaveAutomation(name, defaultTvId, scheduled, hour, minute, mask, steps)
                showCreate = false
            }
        )
    }
}

@Composable
private fun CreateAutomationDialog(
    initialName: String,
    initialScheduled: Boolean,
    initialHour: Int,
    initialMinute: Int,
    initialActions: List<AutomationActionStep>,
    onDismiss: () -> Unit,
    onSave: (String, Boolean, Int, Int, Int, List<AutomationActionStep>) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var isScheduled by remember { mutableStateOf(initialScheduled) }
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }
    var volumeLevel by remember { mutableIntStateOf(20) }
    var selectedTypes by remember {
        mutableStateOf(
            initialActions.map { it.type }.ifEmpty { listOf(AutomationActionType.POWER_ON) }.toSet()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Automation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    placeholder = { Text("Evening Movie Mode") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_automation_name")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Run on schedule", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isScheduled, onCheckedChange = { isScheduled = it })
                }
                if (isScheduled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hour.toString(),
                            onValueChange = { hour = (it.filter(Char::isDigit).toIntOrNull() ?: 0).coerceIn(0, 23) },
                            label = { Text("Hour (0-23)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minute.toString(),
                            onValueChange = { minute = (it.filter(Char::isDigit).toIntOrNull() ?: 0).coerceIn(0, 59) },
                            label = { Text("Min (0-59)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text("Actions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                val quickChoices = listOf(
                    AutomationActionType.POWER_ON,
                    AutomationActionType.POWER_OFF,
                    AutomationActionType.SET_VOLUME,
                    AutomationActionType.MUTE,
                    AutomationActionType.INPUT_HDMI_1,
                    AutomationActionType.INPUT_HDMI_2,
                    AutomationActionType.LAUNCH_NETFLIX,
                    AutomationActionType.LAUNCH_YOUTUBE,
                    AutomationActionType.PICTURE_OFF
                )
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickChoices.forEach { t ->
                        val picked = t in selectedTypes
                        FilterChip(
                            selected = picked,
                            onClick = {
                                selectedTypes = if (picked && selectedTypes.size > 1) selectedTypes - t else selectedTypes + t
                            },
                            label = { Text(t.label) }
                        )
                    }
                }
                if (AutomationActionType.SET_VOLUME in selectedTypes) {
                    Text("Volume target: $volumeLevel", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = volumeLevel.toFloat(),
                        onValueChange = { volumeLevel = it.roundToInt() },
                        valueRange = 0f..100f
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val steps = selectedTypes.map { AutomationActionStep(it, volumeLevel) }
                    onSave(name.ifBlank { "TV Routine" }, isScheduled, hour, minute, 0b1111111, steps)
                },
                modifier = Modifier.testTag("btn_save_automation")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

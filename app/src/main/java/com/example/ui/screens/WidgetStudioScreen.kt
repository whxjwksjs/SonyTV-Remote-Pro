package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.WidgetAction
import com.example.data.model.WidgetThemeStyle
import com.example.ui.theme.BraviaCyan
import com.example.ui.theme.PowerRed
import com.example.ui.theme.PowerRedContainer
import com.example.viewmodel.DeckUiState
import com.example.widget.BraviaRemoteWidgetProvider

@Composable
fun WidgetStudioScreen(
    uiState: DeckUiState,
    onSaveWidgetConfig: (Long, WidgetThemeStyle, List<WidgetAction>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = uiState.preferences

    var selectedTvId by remember(prefs.widgetTvId, uiState.savedTvs) {
        mutableStateOf(
            if (prefs.widgetTvId > 0) prefs.widgetTvId
            else uiState.activeTv?.id ?: uiState.savedTvs.firstOrNull()?.id ?: -1L
        )
    }
    var selectedTheme by remember(prefs.widgetTheme) { mutableStateOf(prefs.widgetTheme) }
    var buttons by remember(prefs.widgetButtons) { mutableStateOf(prefs.widgetButtons) }
    var pinNote by remember { mutableStateOf("") }

    val selectedTvName = uiState.savedTvs.firstOrNull { it.id == selectedTvId }?.name ?: "DeckRemote"
    val selectedTvIp = uiState.savedTvs.firstOrNull { it.id == selectedTvId }?.ipAddress ?: "TAP TO PAIR"

    val previewBg = when (selectedTheme) {
        WidgetThemeStyle.OBSIDIAN -> Color(0xFF0F141D)
        WidgetThemeStyle.SLATE -> Color(0xFF1C2432)
        WidgetThemeStyle.CYAN -> Color(0xFF0A2A38)
    }
    val previewBorder = when (selectedTheme) {
        WidgetThemeStyle.OBSIDIAN -> BraviaCyan.copy(alpha = 0.25f)
        WidgetThemeStyle.SLATE -> Color(0xFF4A5D7A).copy(alpha = 0.4f)
        WidgetThemeStyle.CYAN -> BraviaCyan.copy(alpha = 0.65f)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Widget Studio", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            Text("Customize your home screen quick-access remote widget", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Live Widget Preview
        item {
            Text("LIVE PREVIEW", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = previewBg,
                border = BorderStroke(1.2.dp, previewBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selectedTvName, style = MaterialTheme.typography.titleSmall, color = Color(0xFFF2F6FC), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(selectedTvIp, style = MaterialTheme.typography.labelSmall, color = BraviaCyan)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        buttons.forEach { action ->
                            val bg = if (action.isPower) PowerRedContainer else Color(0xFF212A3A)
                            val fg = when {
                                action.isPower -> PowerRed
                                action == WidgetAction.VOL_UP || action == WidgetAction.HOME -> BraviaCyan
                                else -> Color(0xFFF2F6FC)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = action.shortLabel,
                                    color = fg,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Theme Selector
        item {
            Text("WIDGET STYLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetThemeStyle.entries.forEach { style ->
                    FilterChip(
                        selected = selectedTheme == style,
                        onClick = { selectedTheme = style },
                        label = { Text(style.label) }
                    )
                }
            }
        }

        // Target TV Selector
        if (uiState.savedTvs.isNotEmpty()) {
            item {
                Text("TARGET SONY TV", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.savedTvs.forEach { tv ->
                        FilterChip(
                            selected = selectedTvId == tv.id,
                            onClick = { selectedTvId = tv.id },
                            label = { Text(tv.name) }
                        )
                    }
                }
            }
        }

        // Button Slot Pickers
        item {
            Text("QUICK ACTION BUTTONS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                buttons.forEachIndexed { index, currentAction ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Slot ${index + 1}: ${currentAction.label}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WidgetAction.entries.forEach { option ->
                                    FilterChip(
                                        selected = currentAction == option,
                                        onClick = {
                                            buttons = buttons.toMutableList().also { it[index] = option }
                                        },
                                        label = { Text(option.shortLabel) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onSaveWidgetConfig(selectedTvId, selectedTheme, buttons) },
                    modifier = Modifier.weight(1f).testTag("btn_save_widget")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apply Changes")
                }
                OutlinedButton(
                    onClick = {
                        onSaveWidgetConfig(selectedTvId, selectedTheme, buttons)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val mgr = AppWidgetManager.getInstance(context)
                            val provider = ComponentName(context, BraviaRemoteWidgetProvider::class.java)
                            if (mgr.isRequestPinAppWidgetSupported) {
                                mgr.requestPinAppWidget(provider, null, null)
                                pinNote = "Check your home screen prompt to place the widget."
                            } else {
                                pinNote = "Long-press your home screen → Widgets → DeckRemote."
                            }
                        } else {
                            pinNote = "Long-press your home screen → Widgets → DeckRemote."
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_pin_widget")
                ) {
                    Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Widget")
                }
            }
            if (pinNote.isNotBlank()) {
                Text(pinNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

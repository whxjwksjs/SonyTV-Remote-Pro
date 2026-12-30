package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ControlDensity
import com.example.data.model.NavMode
import com.example.data.model.WidgetAction
import com.example.data.model.WidgetThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.deckDataStore by preferencesDataStore(name = "deck_remote_prefs")

data class UserPreferences(
    val darkMode: Boolean = true,
    val autoReconnect: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val navMode: NavMode = NavMode.DPAD,
    val controlDensity: ControlDensity = ControlDensity.STANDARD,
    val fitOneScreen: Boolean = false,
    val activeTvId: Long = -1L,
    val clipboardHistory: List<String> = emptyList(),
    val widgetTvId: Long = -1L,
    val widgetTheme: WidgetThemeStyle = WidgetThemeStyle.OBSIDIAN,
    val widgetButtons: List<WidgetAction> = listOf(
        WidgetAction.POWER,
        WidgetAction.MUTE,
        WidgetAction.VOL_DOWN,
        WidgetAction.VOL_UP
    )
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val NAV_MODE = stringPreferencesKey("nav_mode")
        val CONTROL_DENSITY = stringPreferencesKey("control_density")
        val FIT_ONE_SCREEN = booleanPreferencesKey("fit_one_screen")
        val ACTIVE_TV_ID = longPreferencesKey("active_tv_id")
        val CLIPBOARD_HISTORY = stringPreferencesKey("clipboard_history")
        val WIDGET_TV_ID = longPreferencesKey("widget_tv_id")
        val WIDGET_THEME = stringPreferencesKey("widget_theme")
        val WIDGET_BUTTONS = stringPreferencesKey("widget_buttons")
    }

    val preferences: Flow<UserPreferences> = context.deckDataStore.data.map { prefs ->
        val nav = runCatching { NavMode.valueOf(prefs[Keys.NAV_MODE] ?: NavMode.DPAD.name) }
            .getOrDefault(NavMode.DPAD)
        val density = runCatching {
            ControlDensity.valueOf(prefs[Keys.CONTROL_DENSITY] ?: ControlDensity.STANDARD.name)
        }.getOrDefault(ControlDensity.STANDARD)
        val widgetTheme = runCatching {
            WidgetThemeStyle.valueOf(prefs[Keys.WIDGET_THEME] ?: WidgetThemeStyle.OBSIDIAN.name)
        }.getOrDefault(WidgetThemeStyle.OBSIDIAN)
        val buttons = prefs[Keys.WIDGET_BUTTONS]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.map { WidgetAction.fromId(it) }
            ?.take(4)
            ?.takeIf { it.size == 4 }
            ?: listOf(WidgetAction.POWER, WidgetAction.MUTE, WidgetAction.VOL_DOWN, WidgetAction.VOL_UP)
        val history = prefs[Keys.CLIPBOARD_HISTORY]
            ?.split("\u001F")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        UserPreferences(
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            navMode = nav,
            controlDensity = density,
            fitOneScreen = prefs[Keys.FIT_ONE_SCREEN] ?: false,
            activeTvId = prefs[Keys.ACTIVE_TV_ID] ?: -1L,
            clipboardHistory = history,
            widgetTvId = prefs[Keys.WIDGET_TV_ID] ?: -1L,
            widgetTheme = widgetTheme,
            widgetButtons = buttons
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferences.first()

    suspend fun setDarkMode(enabled: Boolean) {
        context.deckDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.deckDataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.deckDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setNavMode(mode: NavMode) {
        context.deckDataStore.edit { it[Keys.NAV_MODE] = mode.name }
    }

    suspend fun setControlDensity(density: ControlDensity) {
        context.deckDataStore.edit { it[Keys.CONTROL_DENSITY] = density.name }
    }

    suspend fun setFitOneScreen(enabled: Boolean) {
        context.deckDataStore.edit { it[Keys.FIT_ONE_SCREEN] = enabled }
    }

    suspend fun setActiveTvId(id: Long) {
        context.deckDataStore.edit { it[Keys.ACTIVE_TV_ID] = id }
    }

    suspend fun addClipboardHistoryItem(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        context.deckDataStore.edit { prefs ->
            val current = prefs[Keys.CLIPBOARD_HISTORY]
                ?.split("\u001F")
                ?.filter { it.isNotBlank() && it != trimmed }
                ?: emptyList()
            val updated = (listOf(trimmed) + current).take(8)
            prefs[Keys.CLIPBOARD_HISTORY] = updated.joinToString("\u001F")
        }
    }

    suspend fun setWidgetConfig(
        tvId: Long,
        theme: WidgetThemeStyle,
        buttons: List<WidgetAction>
    ) {
        context.deckDataStore.edit { prefs ->
            prefs[Keys.WIDGET_TV_ID] = tvId
            prefs[Keys.WIDGET_THEME] = theme.name
            prefs[Keys.WIDGET_BUTTONS] = buttons.take(4).joinToString(",") { it.id }
        }
    }
}

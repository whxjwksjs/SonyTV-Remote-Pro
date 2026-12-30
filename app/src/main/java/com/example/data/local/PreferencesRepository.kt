package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ControlDensity
import com.example.data.model.NavMode
import com.example.data.model.RemoteStyle
import com.example.data.model.WidgetAction
import com.example.data.model.WidgetThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.deckDataStore by preferencesDataStore(name = "deck_remote_prefs")

data class UserPreferences(
    val darkMode: Boolean = true,
    val autoReconnect: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val navMode: NavMode = NavMode.DPAD,
    val controlDensity: ControlDensity = ControlDensity.STANDARD,
    val fitOneScreen: Boolean = false,
    val remoteStyle: RemoteStyle = RemoteStyle.MODULAR,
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
        val REMOTE_STYLE = stringPreferencesKey("remote_style")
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

        val fitLegacy = prefs[Keys.FIT_ONE_SCREEN] ?: false
        val styleRaw = prefs[Keys.REMOTE_STYLE]
        val remoteStyle = if (styleRaw != null) {
            runCatching { RemoteStyle.valueOf(styleRaw) }.getOrDefault(RemoteStyle.MODULAR)
        } else if (fitLegacy) {
            RemoteStyle.FIT_ONE
        } else {
            RemoteStyle.MODULAR
        }

        UserPreferences(
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            navMode = nav,
            controlDensity = density,
            fitOneScreen = remoteStyle == RemoteStyle.FIT_ONE,
            remoteStyle = remoteStyle,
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
        context.deckDataStore.edit {
            it[Keys.FIT_ONE_SCREEN] = enabled
            it[Keys.REMOTE_STYLE] = if (enabled) RemoteStyle.FIT_ONE.name else RemoteStyle.MODULAR.name
        }
    }

    suspend fun setRemoteStyle(style: RemoteStyle) {
        context.deckDataStore.edit {
            it[Keys.REMOTE_STYLE] = style.name
            it[Keys.FIT_ONE_SCREEN] = (style == RemoteStyle.FIT_ONE)
        }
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

    /**
     * Portable settings-only backup. TV credentials and saved device records are deliberately
     * excluded so a backup file never contains PSKs, PIN cookies, or network credentials.
     */
    suspend fun exportSettingsBackup(): String {
        val p = getSnapshot()
        val json = JSONObject()
            .put("format", "deckremote-settings")
            .put("schemaVersion", 1)
            .put("createdAt", System.currentTimeMillis())
            .put("settings", JSONObject()
                .put("darkMode", p.darkMode)
                .put("autoReconnect", p.autoReconnect)
                .put("hapticsEnabled", p.hapticsEnabled)
                .put("navMode", p.navMode.name)
                .put("controlDensity", p.controlDensity.name)
                .put("fitOneScreen", p.fitOneScreen)
                .put("remoteStyle", p.remoteStyle.name)
                .put("widgetTheme", p.widgetTheme.name)
                .put("widgetButtons", JSONArray(p.widgetButtons.map { it.id }))
                .put("clipboardHistory", JSONArray(p.clipboardHistory)))
        return json.toString(2)
    }

    suspend fun importSettingsBackup(contents: String): Boolean {
        return runCatching {
            val root = JSONObject(contents)
            require(root.optString("format") == "deckremote-settings") { "This isn't a DeckRemote settings backup." }
            val version = root.optInt("schemaVersion", 0)
            require(version in 1..1) { "This backup version isn't supported." }
            val s = root.getJSONObject("settings")
            val nav = runCatching { NavMode.valueOf(s.optString("navMode", NavMode.DPAD.name)) }.getOrDefault(NavMode.DPAD)
            val density = runCatching { ControlDensity.valueOf(s.optString("controlDensity", ControlDensity.STANDARD.name)) }.getOrDefault(ControlDensity.STANDARD)
            val theme = runCatching { WidgetThemeStyle.valueOf(s.optString("widgetTheme", WidgetThemeStyle.OBSIDIAN.name)) }.getOrDefault(WidgetThemeStyle.OBSIDIAN)
            val fitOneScreen = s.optBoolean("fitOneScreen", false)
            val remoteStyle = if (s.has("remoteStyle")) {
                runCatching { RemoteStyle.valueOf(s.optString("remoteStyle")) }
                    .getOrDefault(if (fitOneScreen) RemoteStyle.FIT_ONE else RemoteStyle.MODULAR)
            } else {
                if (fitOneScreen) RemoteStyle.FIT_ONE else RemoteStyle.MODULAR
            }
            val defaultButtons = listOf(WidgetAction.POWER, WidgetAction.MUTE, WidgetAction.VOL_DOWN, WidgetAction.VOL_UP)
            val buttonsJson = s.optJSONArray("widgetButtons")
            val buttons = if (buttonsJson == null) defaultButtons else
                (0 until buttonsJson.length()).mapNotNull { WidgetAction.fromId(buttonsJson.optString(it)) }
                    .take(4).takeIf { it.size == 4 } ?: defaultButtons
            val historyJson = s.optJSONArray("clipboardHistory")
            val history = if (historyJson == null) emptyList() else
                (0 until historyJson.length()).map { historyJson.optString(it) }.filter { it.isNotBlank() }.take(8)

            context.deckDataStore.edit { prefs ->
                prefs[Keys.DARK_MODE] = s.optBoolean("darkMode", true)
                prefs[Keys.AUTO_RECONNECT] = s.optBoolean("autoReconnect", true)
                prefs[Keys.HAPTICS_ENABLED] = s.optBoolean("hapticsEnabled", true)
                prefs[Keys.NAV_MODE] = nav.name
                prefs[Keys.CONTROL_DENSITY] = density.name
                prefs[Keys.FIT_ONE_SCREEN] = (remoteStyle == RemoteStyle.FIT_ONE)
                prefs[Keys.REMOTE_STYLE] = remoteStyle.name
                prefs[Keys.WIDGET_THEME] = theme.name
                prefs[Keys.WIDGET_BUTTONS] = buttons.joinToString(",") { it.id }
                prefs[Keys.CLIPBOARD_HISTORY] = history.joinToString("\u001F")
            }
        }.isSuccess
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

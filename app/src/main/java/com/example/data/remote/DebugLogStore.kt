package com.example.data.remote

import android.os.Build
import com.example.BuildConfig
import com.example.data.local.SavedTvEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class LogLevel(val tag: String) {
    INFO("INFO"),
    WARN("WARN"),
    ERROR("ERR"),
    API("API")
}

data class DebugLogEntry(
    val id: Long,
    val timestampMs: Long,
    val level: LogLevel,
    val category: String,
    val message: String,
    val detail: String = ""
) {
    fun formatTime(): String {
        val fmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        return fmt.format(Date(timestampMs))
    }

    fun formatLine(): String {
        val base = "[${formatTime()}] [${level.tag}] [$category] $message"
        return if (detail.isNotBlank()) "$base | $detail" else base
    }
}

/**
 * Thread-safe in-memory ring buffer storing troubleshooting and API logs.
 * Sensitive credentials (like Pre-Shared Keys) are never recorded in plain text.
 */
object DebugLogStore {
    private const val MAX_ENTRIES = 400
    private val nextId = AtomicLong(1L)
    private val _entries = MutableStateFlow<List<DebugLogEntry>>(emptyList())
    val entries: StateFlow<List<DebugLogEntry>> = _entries.asStateFlow()

    fun log(
        level: LogLevel,
        category: String,
        message: String,
        detail: String = ""
    ) {
        val entry = DebugLogEntry(
            id = nextId.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            level = level,
            category = category,
            message = redactSecrets(message),
            detail = redactSecrets(detail)
        )
        _entries.update { current ->
            val combined = current + entry
            if (combined.size > MAX_ENTRIES) combined.takeLast(MAX_ENTRIES) else combined
        }
    }

    fun info(category: String, message: String, detail: String = "") =
        log(LogLevel.INFO, category, message, detail)

    fun warn(category: String, message: String, detail: String = "") =
        log(LogLevel.WARN, category, message, detail)

    fun error(category: String, message: String, detail: String = "") =
        log(LogLevel.ERROR, category, message, detail)

    fun api(category: String, message: String, detail: String = "") =
        log(LogLevel.API, category, message, detail)

    fun clear() {
        _entries.value = emptyList()
        info("APP", "Debug logs cleared")
    }

    fun buildExportText(activeTv: SavedTvEntity?, connectionStateName: String): String {
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())
        val header = buildString {
            appendLine("=== DeckRemote Troubleshooting Log ===")
            appendLine("Exported: $ts")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})")
            if (activeTv != null) {
                appendLine("Active TV: ${activeTv.name} (${activeTv.modelName})")
                appendLine("Endpoint: ${activeTv.ipAddress}:${activeTv.port} | PSK set: ${activeTv.psk.isNotBlank()} | PIN paired: ${activeTv.authCookie.isNotBlank()} | MAC set: ${activeTv.macAddress.isNotBlank()}")
            } else {
                appendLine("Active TV: None")
            }
            appendLine("Connection State: $connectionStateName")
            appendLine("Entry Count: ${_entries.value.size}")
            appendLine("Note: Pre-Shared Keys and auth cookies are redacted for safety.")
            appendLine("======================================")
            appendLine()
        }
        val body = _entries.value.joinToString("\n") { it.formatLine() }
        return header + body.ifBlank { "(No log entries recorded yet.)" }
    }

    fun suggestedFileName(): String {
        val fmt = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
        return "deckremote-debug-${fmt.format(Date())}.txt"
    }

    private fun redactSecrets(input: String): String {
        if (input.isBlank()) return input
        return input
            .replace(
                Regex("(X-Auth-PSK\\s*[:=]\\s*)([^\\s,;\"']+)", RegexOption.IGNORE_CASE),
                "$1[REDACTED]"
            )
            .replace(
                Regex("(Cookie\\s*[:=]\\s*[^;\\n]*auth=)([^\\s,;\"']+)", RegexOption.IGNORE_CASE),
                "$1[REDACTED]"
            )
    }
}

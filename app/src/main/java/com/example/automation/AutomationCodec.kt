package com.example.automation

import com.example.data.model.AutomationActionStep
import com.example.data.model.AutomationActionType

object AutomationCodec {
    fun encode(steps: List<AutomationActionStep>): String {
        return steps.joinToString("|") { "${it.type.name}:${it.value}" }
    }

    fun decode(serialized: String): List<AutomationActionStep> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split("|").mapNotNull { token ->
            val parts = token.split(":")
            val type = runCatching { AutomationActionType.valueOf(parts.first()) }.getOrNull()
                ?: return@mapNotNull null
            val value = parts.getOrNull(1)?.toIntOrNull() ?: 20
            AutomationActionStep(type, value)
        }
    }

    fun formatTime(hour: Int, minute: Int): String {
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val period = if (hour < 12) "AM" else "PM"
        return String.format("%d:%02d %s", h12, minute, period)
    }

    fun formatDays(daysMask: Int): String {
        val labels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        if (daysMask == 0b1111111) return "Every day"
        if (daysMask == 0b0111110) return "Weekdays"
        if (daysMask == 0b1000001) return "Weekends"
        val active = labels.filterIndexed { index, _ -> (daysMask and (1 shl index)) != 0 }
        return if (active.isEmpty()) "Once" else active.joinToString(", ")
    }
}

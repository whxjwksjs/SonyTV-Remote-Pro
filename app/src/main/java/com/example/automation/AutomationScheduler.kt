package com.example.automation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.local.AutomationEntity
import java.util.Calendar

/**
 * Schedules TV automations using standard inexact AlarmManager APIs (no SCHEDULE_EXACT_ALARM required).
 */
class AutomationScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(automation: AutomationEntity) {
        cancel(automation.id)
        if (!automation.isEnabled || !automation.isScheduled) return

        val triggerAtMillis = computeNextTriggerMillis(automation.hour, automation.minute, automation.daysMask)
            ?: return

        val pendingIntent = buildPendingIntent(automation.id)
        // Use standard setAndAllowWhileIdle so no restricted exact-alarm permission is needed
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun cancel(automationId: Long) {
        alarmManager.cancel(buildPendingIntent(automationId))
    }

    private fun buildPendingIntent(automationId: Long): PendingIntent {
        val intent = Intent(context, AutomationReceiver::class.java).apply {
            action = AutomationReceiver.ACTION_RUN_AUTOMATION
            putExtra(AutomationReceiver.EXTRA_AUTOMATION_ID, automationId)
        }
        return PendingIntent.getBroadcast(
            context,
            automationId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        fun computeNextTriggerMillis(hour: Int, minute: Int, daysMask: Int): Long? {
            val now = Calendar.getInstance()
            for (dayOffset in 0..7) {
                val candidate = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, dayOffset)
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (candidate.timeInMillis <= now.timeInMillis + 1000L) continue
                val dayIndex = candidate.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat
                if (daysMask == 0 || (daysMask and (1 shl dayIndex)) != 0) {
                    return candidate.timeInMillis
                }
            }
            return null
        }
    }
}

package com.example.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.DeckRemoteApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AutomationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_RUN_AUTOMATION) return
        val automationId = intent.getLongExtra(EXTRA_AUTOMATION_ID, -1L)
        if (automationId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as DeckRemoteApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val automation = app.container.database.automationDao().getAutomationById(automationId)
                if (automation != null && automation.isEnabled) {
                    app.container.repository.executeAutomation(automation)
                    if (automation.isScheduled && automation.daysMask != 0) {
                        app.container.automationScheduler.schedule(automation)
                    } else if (automation.isScheduled) {
                        app.container.database.automationDao().setEnabled(automation.id, false)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_RUN_AUTOMATION = "com.example.action.RUN_AUTOMATION"
        const val EXTRA_AUTOMATION_ID = "extra_automation_id"
    }
}

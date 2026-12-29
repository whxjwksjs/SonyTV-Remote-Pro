package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.DeckRemoteApp
import com.example.MainActivity
import com.example.R
import com.example.data.model.WidgetAction
import com.example.data.model.WidgetThemeStyle
import com.example.data.remote.BraviaResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BraviaRemoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (id in appWidgetIds) {
                    updateSingleWidget(context, appWidgetManager, id, statusOverride = null)
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_COMMAND) {
            val actionId = intent.getStringExtra(EXTRA_ACTION_ID) ?: return
            val widgetAction = WidgetAction.fromId(actionId)
            val pending = goAsync()
            val app = context.applicationContext as DeckRemoteApp
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefs = app.container.preferences.getSnapshot()
                    val tv = (if (prefs.widgetTvId > 0) app.container.repository.getTvById(prefs.widgetTvId) else null)
                        ?: app.container.repository.getAllTvsOnce().firstOrNull()
                    val statusText = if (tv == null) {
                        "NO TV SAVED"
                    } else {
                        when (val res = app.container.repository.executeWidgetAction(tv, widgetAction)) {
                            is BraviaResult.Success -> "SENT: ${widgetAction.shortLabel}"
                            is BraviaResult.AuthError -> "PSK ERROR"
                            is BraviaResult.ApiError -> "API ERROR"
                            is BraviaResult.NetworkError -> "UNREACHABLE"
                        }
                    }
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(ComponentName(context, BraviaRemoteWidgetProvider::class.java))
                    for (id in ids) {
                        updateSingleWidget(context, manager, id, statusOverride = statusText)
                    }
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_COMMAND = "com.example.action.WIDGET_COMMAND"
        const val EXTRA_ACTION_ID = "extra_action_id"

        fun requestUpdateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BraviaRemoteWidgetProvider::class.java))
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                for (id in ids) {
                    updateSingleWidget(context, manager, id, statusOverride = null)
                }
            }
        }

        private suspend fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            statusOverride: String?
        ) {
            val app = context.applicationContext as DeckRemoteApp
            val prefs = app.container.preferences.getSnapshot()
            val tv = (if (prefs.widgetTvId > 0) app.container.repository.getTvById(prefs.widgetTvId) else null)
                ?: app.container.repository.getAllTvsOnce().firstOrNull()

            val views = RemoteViews(context.packageName, R.layout.widget_bravia_remote)

            val bgRes = when (prefs.widgetTheme) {
                WidgetThemeStyle.OBSIDIAN -> R.drawable.bg_widget_obsidian
                WidgetThemeStyle.SLATE -> R.drawable.bg_widget_slate
                WidgetThemeStyle.CYAN -> R.drawable.bg_widget_cyan
            }
            views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)
            views.setTextViewText(R.id.widget_tv_name, tv?.name ?: "DeckRemote")
            views.setTextViewText(
                R.id.widget_tv_status,
                statusOverride ?: if (tv != null) tv.ipAddress else "TAP TO PAIR"
            )

            // Tapping title opens the app
            val openAppIntent = PendingIntent.getActivity(
                context,
                990,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_tv_name, openAppIntent)

            val buttonIds = listOf(R.id.widget_btn_1, R.id.widget_btn_2, R.id.widget_btn_3, R.id.widget_btn_4)
            val actions = prefs.widgetButtons
            buttonIds.forEachIndexed { idx, viewId ->
                val action = actions.getOrElse(idx) { WidgetAction.POWER }
                views.setTextViewText(viewId, action.shortLabel)
                views.setInt(
                    viewId,
                    "setBackgroundResource",
                    if (action.isPower) R.drawable.bg_widget_power else R.drawable.bg_widget_button
                )
                views.setTextColor(
                    viewId,
                    when {
                        action.isPower -> 0xFFFF4D5E.toInt()
                        action == WidgetAction.VOL_UP || action == WidgetAction.HOME -> 0xFF00D4FF.toInt()
                        else -> 0xFFF2F6FC.toInt()
                    }
                )
                val cmdIntent = Intent(context, BraviaRemoteWidgetProvider::class.java).apply {
                    this.action = ACTION_WIDGET_COMMAND
                    putExtra(EXTRA_ACTION_ID, action.id)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    100 + idx,
                    cmdIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(viewId, pi)
            }

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

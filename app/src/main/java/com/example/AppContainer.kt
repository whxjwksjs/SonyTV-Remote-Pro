package com.example

import android.content.Context
import com.example.automation.AutomationScheduler
import com.example.data.DeckRepository
import com.example.data.local.DeckDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.remote.BraviaApiClient
import com.example.data.remote.ConnectionTroubleshooter
import com.example.data.remote.SsdpDiscoveryScanner

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: DeckDatabase = DeckDatabase.getInstance(appContext)
    val preferences: PreferencesRepository = PreferencesRepository(appContext)
    val apiClient: BraviaApiClient = BraviaApiClient()
    val ssdpScanner: SsdpDiscoveryScanner = SsdpDiscoveryScanner(appContext)
    val troubleshooter: ConnectionTroubleshooter = ConnectionTroubleshooter(appContext, apiClient)
    val automationScheduler: AutomationScheduler = AutomationScheduler(appContext)

    val repository: DeckRepository = DeckRepository(
        tvDao = database.tvDao(),
        layoutDao = database.remoteLayoutDao(),
        automationDao = database.automationDao(),
        preferences = preferences,
        apiClient = apiClient
    )
}

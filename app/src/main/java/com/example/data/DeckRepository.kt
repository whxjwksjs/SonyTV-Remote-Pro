package com.example.data

import com.example.automation.AutomationCodec
import com.example.data.local.AutomationDao
import com.example.data.local.AutomationEntity
import com.example.data.local.DeckDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.RemoteLayoutDao
import com.example.data.local.RemoteModuleEntity
import com.example.data.local.SavedTvEntity
import com.example.data.local.TvDao
import com.example.data.model.AutomationActionType
import com.example.data.model.BraviaIrcc
import com.example.data.model.WidgetAction
import com.example.data.remote.BraviaApiClient
import com.example.data.remote.BraviaResult
import com.example.data.remote.WakeOnLanSender
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

class DeckRepository(
    private val tvDao: TvDao,
    private val layoutDao: RemoteLayoutDao,
    private val automationDao: AutomationDao,
    val preferences: PreferencesRepository,
    val apiClient: BraviaApiClient
) {
    val savedTvs: Flow<List<SavedTvEntity>> = tvDao.observeAllTvs()
    val remoteModules: Flow<List<RemoteModuleEntity>> = layoutDao.observeModules()
    val automations: Flow<List<AutomationEntity>> = automationDao.observeAutomations()

    suspend fun ensureDefaultLayout() {
        val current = layoutDao.getModulesOnce()
        if (current.isEmpty()) {
            layoutDao.upsertAll(DeckDatabase.defaultModules())
        }
    }

    suspend fun resetLayoutToDefault() {
        layoutDao.clearAll()
        layoutDao.upsertAll(DeckDatabase.defaultModules())
    }

    suspend fun saveModuleOrder(modules: List<RemoteModuleEntity>) {
        val normalized = modules.mapIndexed { index, entity -> entity.copy(sortOrder = index) }
        layoutDao.upsertAll(normalized)
    }

    suspend fun saveTv(tv: SavedTvEntity): Long {
        return if (tv.id == 0L) {
            tvDao.insertTv(tv)
        } else {
            tvDao.updateTv(tv)
            tv.id
        }
    }

    suspend fun deleteTv(tv: SavedTvEntity) = tvDao.deleteTv(tv)

    suspend fun getTvById(id: Long): SavedTvEntity? = tvDao.getTvById(id)

    suspend fun getAllTvsOnce(): List<SavedTvEntity> = tvDao.getAllTvsOnce()

    suspend fun markConnected(id: Long) = tvDao.markConnected(id, System.currentTimeMillis())

    suspend fun updateTvIp(id: Long, newIp: String) = tvDao.updateIp(id, newIp)

    suspend fun updateTvPort(id: Long, newPort: Int) = tvDao.updatePort(id, newPort)

    suspend fun updateTvAuthCookie(id: Long, cookie: String) = tvDao.updateAuthCookie(id, cookie)

    suspend fun updateTvMac(id: Long, mac: String) = tvDao.updateMacAddress(id, mac)

    suspend fun updateTvUdn(id: Long, udn: String) = tvDao.updateUdn(id, udn)

    suspend fun updateTvEndpoint(id: Long, newIp: String, newPort: Int, udn: String) =
        tvDao.updateEndpoint(id, newIp, newPort, udn)

    suspend fun toggleFavorite(tv: SavedTvEntity) = tvDao.setFavorite(tv.id, !tv.isFavorite)

    suspend fun saveAutomation(automation: AutomationEntity): Long =
        automationDao.insertAutomation(automation)

    suspend fun deleteAutomation(automation: AutomationEntity) =
        automationDao.deleteAutomation(automation)

    suspend fun setAutomationEnabled(id: Long, enabled: Boolean) =
        automationDao.setEnabled(id, enabled)

    suspend fun executeWidgetAction(tv: SavedTvEntity, action: WidgetAction): BraviaResult<Unit> {
        return when (action) {
            WidgetAction.POWER -> {
                val power = apiClient.getPowerStatus(tv)
                if (power is BraviaResult.Success) {
                    val turnOn = !power.data
                    if (turnOn && tv.macAddress.isNotBlank()) {
                        WakeOnLanSender.sendMagicPacket(tv.macAddress, tv.ipAddress)
                    }
                    apiClient.setPowerStatus(tv, turnOn)
                } else if (tv.macAddress.isNotBlank()) {
                    val wol = WakeOnLanSender.sendMagicPacket(tv.macAddress, tv.ipAddress)
                    if (wol.isSuccess) BraviaResult.Success(Unit) else BraviaResult.NetworkError("Wake failed")
                } else {
                    apiClient.sendIrcc(tv, BraviaIrcc.POWER)
                }
            }
            WidgetAction.WAKE -> {
                if (tv.macAddress.isNotBlank()) {
                    WakeOnLanSender.sendMagicPacket(tv.macAddress, tv.ipAddress)
                }
                apiClient.setPowerStatus(tv, true)
            }
            WidgetAction.MUTE -> apiClient.sendIrcc(tv, BraviaIrcc.MUTE)
            WidgetAction.VOL_UP -> apiClient.stepVolume(tv, +2)
            WidgetAction.VOL_DOWN -> apiClient.stepVolume(tv, -2)
            WidgetAction.HOME -> apiClient.sendIrcc(tv, BraviaIrcc.HOME)
            WidgetAction.BACK -> apiClient.sendIrcc(tv, BraviaIrcc.RETURN)
            WidgetAction.PLAY_PAUSE -> apiClient.sendIrcc(tv, BraviaIrcc.PLAY)
            WidgetAction.HDMI_1 -> apiClient.setPlayContent(tv, "extInput:hdmi?port=1")
            WidgetAction.HDMI_2 -> apiClient.setPlayContent(tv, "extInput:hdmi?port=2")
            WidgetAction.HDMI_3 -> apiClient.setPlayContent(tv, "extInput:hdmi?port=3")
            WidgetAction.NETFLIX -> apiClient.launchAppByName(tv, "Netflix")
            WidgetAction.YOUTUBE -> apiClient.launchAppByName(tv, "YouTube")
            WidgetAction.INPUT -> apiClient.sendIrcc(tv, BraviaIrcc.INPUT)
        }
    }

    suspend fun executeAutomation(automation: AutomationEntity): Result<String> {
        val tv = tvDao.getTvById(automation.tvId)
            ?: tvDao.getAllTvsOnce().firstOrNull()
            ?: return Result.failure(IllegalStateException("No Sony TV linked to this automation."))

        val steps = AutomationCodec.decode(automation.actionsSerialized)
        if (steps.isEmpty()) return Result.failure(IllegalStateException("Automation has no steps."))

        var lastError: String? = null
        var succeeded = 0

        for (step in steps) {
            val res: BraviaResult<Unit> = when (step.type) {
                AutomationActionType.POWER_ON -> {
                    if (tv.macAddress.isNotBlank()) {
                        WakeOnLanSender.sendMagicPacket(tv.macAddress, tv.ipAddress)
                    }
                    val r = apiClient.setPowerStatus(tv, true)
                    delay(1200)
                    r
                }
                AutomationActionType.POWER_OFF -> apiClient.setPowerStatus(tv, false)
                AutomationActionType.SET_VOLUME -> apiClient.setVolume(tv, step.value)
                AutomationActionType.MUTE -> apiClient.setMute(tv, true)
                AutomationActionType.UNMUTE -> apiClient.setMute(tv, false)
                AutomationActionType.INPUT_HDMI_1 -> apiClient.setPlayContent(tv, "extInput:hdmi?port=1")
                AutomationActionType.INPUT_HDMI_2 -> apiClient.setPlayContent(tv, "extInput:hdmi?port=2")
                AutomationActionType.INPUT_HDMI_3 -> apiClient.setPlayContent(tv, "extInput:hdmi?port=3")
                AutomationActionType.INPUT_HDMI_4 -> apiClient.setPlayContent(tv, "extInput:hdmi?port=4")
                AutomationActionType.INPUT_TV -> apiClient.sendIrcc(tv, BraviaIrcc.TV)
                AutomationActionType.LAUNCH_NETFLIX -> apiClient.launchAppByName(tv, "Netflix")
                AutomationActionType.LAUNCH_YOUTUBE -> apiClient.launchAppByName(tv, "YouTube")
                AutomationActionType.LAUNCH_PRIME -> apiClient.launchAppByName(tv, "Prime")
                AutomationActionType.LAUNCH_DISNEY -> apiClient.launchAppByName(tv, "Disney")
                AutomationActionType.SEND_HOME -> apiClient.sendIrcc(tv, BraviaIrcc.HOME)
                AutomationActionType.PICTURE_OFF -> apiClient.sendIrcc(tv, BraviaIrcc.PICTURE_OFF)
            }
            when (res) {
                is BraviaResult.Success -> succeeded++
                is BraviaResult.AuthError -> lastError = res.message
                is BraviaResult.ApiError -> lastError = res.message
                is BraviaResult.NetworkError -> lastError = res.message
            }
            delay(250)
        }

        automationDao.markRan(automation.id, System.currentTimeMillis())
        return if (succeeded > 0) {
            val summary = if (lastError == null) {
                "Ran '${automation.name}' ($succeeded/${steps.size} steps)"
            } else {
                "Ran $succeeded/${steps.size} steps · $lastError"
            }
            Result.success(summary)
        } else {
            Result.failure(Exception(lastError ?: "Could not reach ${tv.name}"))
        }
    }
}

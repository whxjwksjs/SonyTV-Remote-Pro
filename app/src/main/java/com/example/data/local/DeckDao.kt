package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TvDao {
    @Query("SELECT * FROM saved_tvs ORDER BY isFavorite DESC, lastConnectedMs DESC, name ASC")
    fun observeAllTvs(): Flow<List<SavedTvEntity>>

    @Query("SELECT * FROM saved_tvs ORDER BY isFavorite DESC, lastConnectedMs DESC, name ASC")
    suspend fun getAllTvsOnce(): List<SavedTvEntity>

    @Query("SELECT * FROM saved_tvs WHERE id = :id LIMIT 1")
    suspend fun getTvById(id: Long): SavedTvEntity?

    @Query("SELECT * FROM saved_tvs WHERE ipAddress = :ip LIMIT 1")
    suspend fun getTvByIp(ip: String): SavedTvEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTv(tv: SavedTvEntity): Long

    @Update
    suspend fun updateTv(tv: SavedTvEntity)

    @Delete
    suspend fun deleteTv(tv: SavedTvEntity)

    @Query("UPDATE saved_tvs SET lastConnectedMs = :timestamp WHERE id = :id")
    suspend fun markConnected(id: Long, timestamp: Long)

    @Query("UPDATE saved_tvs SET ipAddress = :newIp WHERE id = :id")
    suspend fun updateIp(id: Long, newIp: String)

    @Query("UPDATE saved_tvs SET port = :newPort WHERE id = :id")
    suspend fun updatePort(id: Long, newPort: Int)

    @Query("UPDATE saved_tvs SET authCookie = :cookie WHERE id = :id")
    suspend fun updateAuthCookie(id: Long, cookie: String)

    @Query("UPDATE saved_tvs SET macAddress = :mac WHERE id = :id")
    suspend fun updateMacAddress(id: Long, mac: String)

    @Query("UPDATE saved_tvs SET udn = :udn WHERE id = :id")
    suspend fun updateUdn(id: Long, udn: String)

    @Query("UPDATE saved_tvs SET ipAddress = :newIp, port = :newPort, udn = CASE WHEN :udn != '' THEN :udn ELSE udn END WHERE id = :id")
    suspend fun updateEndpoint(id: Long, newIp: String, newPort: Int, udn: String)

    @Query("UPDATE saved_tvs SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean)
}

@Dao
interface RemoteLayoutDao {
    @Query("SELECT * FROM remote_modules ORDER BY sortOrder ASC")
    fun observeModules(): Flow<List<RemoteModuleEntity>>

    @Query("SELECT * FROM remote_modules ORDER BY sortOrder ASC")
    suspend fun getModulesOnce(): List<RemoteModuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(modules: List<RemoteModuleEntity>)

    @Update
    suspend fun updateModule(module: RemoteModuleEntity)

    @Query("DELETE FROM remote_modules")
    suspend fun clearAll()
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automations ORDER BY isEnabled DESC, hour ASC, minute ASC")
    fun observeAutomations(): Flow<List<AutomationEntity>>

    @Query("SELECT * FROM automations WHERE id = :id LIMIT 1")
    suspend fun getAutomationById(id: Long): AutomationEntity?

    @Query("SELECT * FROM automations WHERE isEnabled = 1 AND isScheduled = 1")
    suspend fun getActiveScheduledAutomations(): List<AutomationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutomation(automation: AutomationEntity): Long

    @Update
    suspend fun updateAutomation(automation: AutomationEntity)

    @Delete
    suspend fun deleteAutomation(automation: AutomationEntity)

    @Query("UPDATE automations SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE automations SET lastRunMs = :timestamp WHERE id = :id")
    suspend fun markRan(id: Long, timestamp: Long)
}

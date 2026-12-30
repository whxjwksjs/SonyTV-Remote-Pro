package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_tvs")
data class SavedTvEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val room: String = "Living Room",
    val ipAddress: String,
    val port: Int = 80,
    val macAddress: String = "",
    val psk: String = "",
    val authCookie: String = "",
    val modelName: String = "Sony Bravia TV",
    val udn: String = "",
    val isFavorite: Boolean = false,
    val lastConnectedMs: Long = 0L
)

@Entity(tableName = "remote_modules")
data class RemoteModuleEntity(
    @PrimaryKey val moduleType: String,
    val sortOrder: Int,
    val isVisible: Boolean
)

@Entity(tableName = "automations")
data class AutomationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val tvId: Long,
    val isScheduled: Boolean = true,
    val hour: Int = 20,
    val minute: Int = 0,
    /** Bitmask for days of week: bit 0 = Sun, 1 = Mon, ..., 6 = Sat */
    val daysMask: Int = 0b1111111,
    val isEnabled: Boolean = true,
    /** Serialized list of actions: TYPE:VALUE|TYPE:VALUE */
    val actionsSerialized: String,
    val lastRunMs: Long = 0L
)

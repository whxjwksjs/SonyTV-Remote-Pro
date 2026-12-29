package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.RemoteModuleType

@Database(
    entities = [
        SavedTvEntity::class,
        RemoteModuleEntity::class,
        AutomationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DeckDatabase : RoomDatabase() {
    abstract fun tvDao(): TvDao
    abstract fun remoteLayoutDao(): RemoteLayoutDao
    abstract fun automationDao(): AutomationDao

    companion object {
        @Volatile
        private var INSTANCE: DeckDatabase? = null

        fun getInstance(context: Context): DeckDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DeckDatabase::class.java,
                    "deck_remote.db"
                ).build().also { INSTANCE = it }
            }
        }

        fun defaultModules(): List<RemoteModuleEntity> {
            return RemoteModuleType.entries.map {
                RemoteModuleEntity(
                    moduleType = it.name,
                    sortOrder = it.defaultOrder,
                    isVisible = it.defaultVisible
                )
            }
        }
    }
}

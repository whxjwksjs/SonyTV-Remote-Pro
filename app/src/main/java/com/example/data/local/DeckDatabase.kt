package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.RemoteModuleType

@Database(
    entities = [
        SavedTvEntity::class,
        RemoteModuleEntity::class,
        AutomationEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class DeckDatabase : RoomDatabase() {
    abstract fun tvDao(): TvDao
    abstract fun remoteLayoutDao(): RemoteLayoutDao
    abstract fun automationDao(): AutomationDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_tvs ADD COLUMN authCookie TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_tvs ADD COLUMN udn TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: DeckDatabase? = null

        fun getInstance(context: Context): DeckDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DeckDatabase::class.java,
                    "deck_remote.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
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

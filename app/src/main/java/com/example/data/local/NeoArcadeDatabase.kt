package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaybookEntity::class,
        PlaybookRuleEntity::class,
        GameBookmarkEntity::class,
        EcosystemPlaybookEntity::class,
        AiLearningMemoryEntity::class,
        SafeWatchSiteEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class NeoArcadeDatabase : RoomDatabase() {
    abstract fun playbookDao(): PlaybookDao
    abstract fun playbookRuleDao(): PlaybookRuleDao
    abstract fun bookmarkDao(): GameBookmarkDao
    abstract fun ecosystemPlaybookDao(): EcosystemPlaybookDao
    abstract fun aiLearningMemoryDao(): AiLearningMemoryDao
    abstract fun safeWatchSiteDao(): SafeWatchSiteDao

    companion object {
        @Volatile
        private var INSTANCE: NeoArcadeDatabase? = null

        fun getInstance(context: Context): NeoArcadeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NeoArcadeDatabase::class.java,
                    "neo_arcade_sovereign.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

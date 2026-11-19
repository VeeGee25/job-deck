package com.jobdeck.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.AutoMigration

@Database(
    entities = [QuickCopyEntity::class, ProfileEntity::class, ResumeEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
abstract class ApplyPilotDatabase : RoomDatabase() {
    abstract fun quickCopyDao(): QuickCopyDao
    abstract fun profileDao(): ProfileDao
    abstract fun resumeDao(): ResumeDao
}

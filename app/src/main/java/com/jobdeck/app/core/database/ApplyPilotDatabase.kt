package com.jobdeck.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.AutoMigration
import androidx.room.DeleteColumn
import androidx.room.migration.AutoMigrationSpec

@Database(
    entities = [
        QuickCopyEntity::class,
        LegacyProfileEntity::class,
        ResumeEntity::class,
        GeneratedContentEntity::class,
    ],
    version = 4,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4, spec = ApplyPilotDatabase.Migration3To4::class),
    ],
    exportSchema = true,
)
abstract class ApplyPilotDatabase : RoomDatabase() {
    abstract fun quickCopyDao(): QuickCopyDao
    abstract fun resumeDao(): ResumeDao
    abstract fun generatedContentDao(): GeneratedContentDao

    @DeleteColumn(tableName = "quick_copy_entries", columnName = "category")
    class Migration3To4 : AutoMigrationSpec
}

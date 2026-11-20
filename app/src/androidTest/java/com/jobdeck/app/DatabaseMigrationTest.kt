package com.jobdeck.app

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jobdeck.app.core.database.ApplyPilotDatabase
import java.io.IOException
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ApplyPilotDatabase::class.java,
    )

    @Test
    @Throws(IOException::class)
    fun migrate1To2_preservesQuickCopyAndCreatesProfileResumeTables() {
        helper.createDatabase(TEST_DATABASE, 1).apply {
            insertQuickCopyFixture()
            close()
        }

        helper.runMigrationsAndValidate(TEST_DATABASE, 2, true).apply {
            query("SELECT title FROM quick_copy_entries").use { cursor ->
                check(cursor.moveToFirst())
                check(cursor.getString(0) == "Email")
            }
            query("SELECT COUNT(*) FROM profiles").use { cursor ->
                check(cursor.moveToFirst())
                check(cursor.getInt(0) == 0)
            }
            query("SELECT COUNT(*) FROM resumes").use { cursor ->
                check(cursor.moveToFirst())
                check(cursor.getInt(0) == 0)
            }
            close()
        }
    }

    @Test
    @Throws(IOException::class)
    fun migrate2To3_createsGeneratedContentTable() {
        helper.createDatabase(TEST_DATABASE_V3, 2).close()

        helper.runMigrationsAndValidate(TEST_DATABASE_V3, 3, true).apply {
            query("SELECT COUNT(*) FROM generated_content").use { cursor ->
                check(cursor.moveToFirst())
                check(cursor.getInt(0) == 0)
            }
            close()
        }
    }

    @Test
    @Throws(IOException::class)
    fun migrate3To4_removesCategoryAndPreservesLinks() {
        helper.createDatabase(TEST_DATABASE_V4, 3).apply {
            insertQuickCopyFixture()
            close()
        }

        helper.runMigrationsAndValidate(TEST_DATABASE_V4, 4, true).apply {
            query("SELECT title, content FROM quick_copy_entries WHERE id = 1").use { cursor ->
                check(cursor.moveToFirst())
                check(cursor.getString(0) == "Email")
                check(cursor.getString(1) == "user@example.com")
            }
            query("PRAGMA table_info(quick_copy_entries)").use { cursor ->
                val nameIndex = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) check(cursor.getString(nameIndex) != "category")
            }
            close()
        }
    }

    private fun SupportSQLiteDatabase.insertQuickCopyFixture() {
        execSQL(
            """INSERT INTO quick_copy_entries
                (id, title, content, category, isFavorite, createdAt, updatedAt)
                VALUES (1, 'Email', 'user@example.com', 'Contact', 1, 1, 1)"""
        )
    }

    private companion object {
        const val TEST_DATABASE = "migration-test"
        const val TEST_DATABASE_V3 = "migration-test-v3"
        const val TEST_DATABASE_V4 = "migration-test-v4"
    }
}

package com.jobdeck.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jobdeck.app.core.database.ApplyPilotDatabase
import com.jobdeck.app.core.database.ProfileEntity
import com.jobdeck.app.core.database.ResumeEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileResumeDaoTest {
    private lateinit var database: ApplyPilotDatabase

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            ApplyPilotDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDatabase() = database.close()

    @Test
    fun profileRoundTripAndResumeDefaultRepair() = runBlocking {
        database.profileDao().upsert(ProfileEntity(fullName = "Test User", skills = "Kotlin"))
        assertEquals("Test User", database.profileDao().observeProfile().first()?.fullName)

        val firstId = database.resumeDao().insert(ResumeEntity(name = "Primary", extractedText = "One", isDefault = true))
        val secondId = database.resumeDao().insert(ResumeEntity(name = "Alternate", extractedText = "Two"))
        database.resumeDao().makeDefault(secondId)

        val second = database.resumeDao().observeResumes().first().first { it.id == secondId }
        assertTrue(second.isDefault)
        database.resumeDao().deleteAndRepairDefault(second)

        val remaining = database.resumeDao().observeResumes().first().single()
        assertEquals(firstId, remaining.id)
        assertTrue(remaining.isDefault)
    }
}

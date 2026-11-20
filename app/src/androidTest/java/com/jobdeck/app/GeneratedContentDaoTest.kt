package com.jobdeck.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jobdeck.app.core.database.ApplyPilotDatabase
import com.jobdeck.app.core.database.GeneratedContentEntity
import com.jobdeck.app.core.database.GeneratedContentType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GeneratedContentDaoTest {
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
    fun insertSearchFavoriteAndDelete() = runBlocking {
        val dao = database.generatedContentDao()
        val id = dao.insert(
            GeneratedContentEntity(
                type = GeneratedContentType.COVER_LETTER,
                title = "Android analysis",
                company = "Example",
                jobTitle = "Android Developer",
                jobPosting = "Kotlin and Compose",
                content = "Strong Kotlin match",
                model = "test-model",
            )
        )
        val item = dao.observeAll("Kotlin").first().single()
        assertEquals(id, item.id)

        dao.update(item.copy(isFavorite = true))
        assertTrue(dao.observeAll("").first().single().isFavorite)

        dao.delete(item.copy(isFavorite = true))
        assertTrue(dao.observeAll("").first().isEmpty())
    }
}

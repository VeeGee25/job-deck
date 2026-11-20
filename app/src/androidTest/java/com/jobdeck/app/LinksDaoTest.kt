package com.jobdeck.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jobdeck.app.core.database.ApplyPilotDatabase
import com.jobdeck.app.core.database.QuickCopyEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LinksDaoTest {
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
    fun insertSearchUpdateAndDeleteLink() = runBlocking {
        val dao = database.quickCopyDao()
        val link = QuickCopyEntity(title = "Portfolio", content = "https://example.com")
        dao.upsert(link)

        val saved = dao.observeEntries("example.com").first().single()
        assertEquals("Portfolio", saved.title)

        dao.upsert(saved.copy(isFavorite = true))
        assertTrue(dao.observeEntries("").first().single().isFavorite)

        dao.delete(saved.copy(isFavorite = true))
        assertTrue(dao.observeEntries("").first().isEmpty())
    }
}

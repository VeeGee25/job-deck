package com.jobdeck.app.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface QuickCopyDao {
    @Query(
        """SELECT * FROM quick_copy_entries
        WHERE :query = '' OR title LIKE '%' || :query || '%'
            OR content LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%'
        ORDER BY isFavorite DESC, updatedAt DESC"""
    )
    fun observeEntries(query: String): Flow<List<QuickCopyEntity>>

    @Upsert
    suspend fun upsert(entry: QuickCopyEntity)

    @Delete
    suspend fun delete(entry: QuickCopyEntity)
}

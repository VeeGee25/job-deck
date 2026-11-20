package com.jobdeck.app.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GeneratedContentDao {
    @Query(
        """SELECT * FROM generated_content
        WHERE type = 'COVER_LETTER' AND (:query = '' OR title LIKE '%' || :query || '%'
            OR company LIKE '%' || :query || '%' OR jobTitle LIKE '%' || :query || '%'
            OR content LIKE '%' || :query || '%')
        ORDER BY isFavorite DESC, updatedAt DESC"""
    )
    fun observeAll(query: String): Flow<List<GeneratedContentEntity>>

    @Insert
    suspend fun insert(item: GeneratedContentEntity): Long

    @Update
    suspend fun update(item: GeneratedContentEntity)

    @Delete
    suspend fun delete(item: GeneratedContentEntity)
}

package com.jobdeck.app.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ResumeDao {
    @Query("SELECT * FROM resumes ORDER BY isDefault DESC, updatedAt DESC")
    fun observeResumes(): Flow<List<ResumeEntity>>

    @Query("SELECT COUNT(*) FROM resumes")
    suspend fun count(): Int

    @Insert
    suspend fun insert(resume: ResumeEntity): Long

    @Update
    suspend fun update(resume: ResumeEntity)

    @Delete
    suspend fun deleteEntity(resume: ResumeEntity)

    @Query("UPDATE resumes SET isDefault = 0")
    suspend fun clearDefault()

    @Query("UPDATE resumes SET isDefault = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setDefaultFlag(id: Long, updatedAt: Long)

    @Query("SELECT id FROM resumes ORDER BY updatedAt DESC LIMIT 1")
    suspend fun newestResumeId(): Long?

    @Transaction
    suspend fun makeDefault(id: Long) {
        clearDefault()
        setDefaultFlag(id, System.currentTimeMillis())
    }

    @Transaction
    suspend fun deleteAndRepairDefault(resume: ResumeEntity) {
        deleteEntity(resume)
        if (resume.isDefault) newestResumeId()?.let { makeDefault(it) }
    }
}

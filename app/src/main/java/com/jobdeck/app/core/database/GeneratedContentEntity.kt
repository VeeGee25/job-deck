package com.jobdeck.app.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class GeneratedContentType { JOB_ANALYSIS, COVER_LETTER }

@Entity(tableName = "generated_content")
data class GeneratedContentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: GeneratedContentType,
    val title: String,
    val company: String,
    val jobTitle: String,
    val jobPosting: String,
    val content: String,
    val model: String,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

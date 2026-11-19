package com.jobdeck.app.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quick_copy_entries")
data class QuickCopyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

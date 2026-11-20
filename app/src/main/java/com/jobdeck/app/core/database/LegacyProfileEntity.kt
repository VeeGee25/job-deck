package com.jobdeck.app.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Retains data written by versions that offered the removed professional-profile feature.
 * It is intentionally not exposed through a DAO, repository, UI, or AI workflow.
 */
@Entity(tableName = "profiles")
internal data class LegacyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val headline: String = "",
    val summary: String = "",
    val skills: String = "",
    val experience: String = "",
    val education: String = "",
    val linkedInUrl: String = "",
    val portfolioUrl: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

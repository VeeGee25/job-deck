package com.jobdeck.app.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: Int = DEFAULT_PROFILE_ID,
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
) {
    companion object {
        const val DEFAULT_PROFILE_ID = 1
    }
}

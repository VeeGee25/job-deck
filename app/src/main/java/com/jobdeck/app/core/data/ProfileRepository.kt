package com.jobdeck.app.core.data

import com.jobdeck.app.core.database.ProfileDao
import com.jobdeck.app.core.database.ProfileEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observeProfile(): Flow<ProfileEntity?>
    suspend fun save(profile: ProfileEntity)
}

@Singleton
class OfflineProfileRepository @Inject constructor(
    private val dao: ProfileDao,
) : ProfileRepository {
    override fun observeProfile() = dao.observeProfile()
    override suspend fun save(profile: ProfileEntity) = dao.upsert(profile)
}

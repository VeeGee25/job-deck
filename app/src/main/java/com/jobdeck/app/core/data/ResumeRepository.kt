package com.jobdeck.app.core.data

import com.jobdeck.app.core.database.ResumeDao
import com.jobdeck.app.core.database.ResumeEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

interface ResumeRepository {
    fun observeResumes(): Flow<List<ResumeEntity>>
    suspend fun add(name: String, uri: String, mimeType: String, text: String): Long
    suspend fun update(resume: ResumeEntity)
    suspend fun delete(resume: ResumeEntity)
    suspend fun makeDefault(id: Long)
}

@Singleton
class OfflineResumeRepository @Inject constructor(
    private val dao: ResumeDao,
) : ResumeRepository {
    override fun observeResumes() = dao.observeResumes()

    override suspend fun add(name: String, uri: String, mimeType: String, text: String): Long {
        val shouldBeDefault = dao.count() == 0
        return dao.insert(
            ResumeEntity(
                name = name,
                sourceUri = uri,
                mimeType = mimeType,
                extractedText = text,
                isDefault = shouldBeDefault,
            )
        )
    }

    override suspend fun update(resume: ResumeEntity) =
        dao.update(resume.copy(updatedAt = System.currentTimeMillis()))

    override suspend fun delete(resume: ResumeEntity) = dao.deleteAndRepairDefault(resume)
    override suspend fun makeDefault(id: Long) = dao.makeDefault(id)
}

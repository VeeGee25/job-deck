package com.jobdeck.app.core.data

import com.jobdeck.app.core.database.GeneratedContentDao
import com.jobdeck.app.core.database.GeneratedContentEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

interface GeneratedContentRepository {
    fun observeAll(query: String): Flow<List<GeneratedContentEntity>>
    suspend fun save(item: GeneratedContentEntity): Long
    suspend fun update(item: GeneratedContentEntity)
    suspend fun delete(item: GeneratedContentEntity)
}

@Singleton
class OfflineGeneratedContentRepository @Inject constructor(
    private val dao: GeneratedContentDao,
) : GeneratedContentRepository {
    override fun observeAll(query: String) = dao.observeAll(query)
    override suspend fun save(item: GeneratedContentEntity) = dao.insert(item)
    override suspend fun update(item: GeneratedContentEntity) =
        dao.update(item.copy(updatedAt = System.currentTimeMillis()))
    override suspend fun delete(item: GeneratedContentEntity) = dao.delete(item)
}

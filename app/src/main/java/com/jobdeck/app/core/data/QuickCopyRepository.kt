package com.jobdeck.app.core.data

import com.jobdeck.app.core.database.QuickCopyDao
import com.jobdeck.app.core.database.QuickCopyEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

interface QuickCopyRepository {
    fun observeEntries(query: String): Flow<List<QuickCopyEntity>>
    suspend fun save(entry: QuickCopyEntity)
    suspend fun delete(entry: QuickCopyEntity)
}

@Singleton
class OfflineQuickCopyRepository @Inject constructor(
    private val dao: QuickCopyDao,
) : QuickCopyRepository {
    override fun observeEntries(query: String) = dao.observeEntries(query)
    override suspend fun save(entry: QuickCopyEntity) = dao.upsert(entry)
    override suspend fun delete(entry: QuickCopyEntity) = dao.delete(entry)
}

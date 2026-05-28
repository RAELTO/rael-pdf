package com.rael.pdfreadereditor.data.documents

import com.rael.pdfreadereditor.data.database.dao.RecentDocumentDao
import com.rael.pdfreadereditor.data.database.entity.RecentDocumentEntity
import kotlinx.coroutines.flow.Flow

class RecentDocumentRepository(private val dao: RecentDocumentDao) {

    fun getAll(): Flow<List<RecentDocumentEntity>> = dao.getAll()

    suspend fun getById(id: String): RecentDocumentEntity? = dao.getById(id)

    suspend fun insert(document: RecentDocumentEntity) = dao.insert(document)

    suspend fun markOpened(id: String) = dao.updateOpenedAt(id, System.currentTimeMillis())

    suspend fun updateLastPageIndex(id: String, pageIndex: Int) = dao.updateLastPageIndex(id, pageIndex)

    suspend fun delete(id: String) = dao.deleteById(id)
}

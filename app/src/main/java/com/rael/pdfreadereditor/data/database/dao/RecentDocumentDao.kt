package com.rael.pdfreadereditor.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rael.pdfreadereditor.data.database.entity.RecentDocumentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentDocumentDao {

    @Query("SELECT * FROM recent_documents ORDER BY openedAt DESC")
    fun getAll(): Flow<List<RecentDocumentEntity>>

    @Query("SELECT * FROM recent_documents WHERE id = :id")
    suspend fun getById(id: String): RecentDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(document: RecentDocumentEntity)

    @Query("UPDATE recent_documents SET openedAt = :openedAt WHERE id = :id")
    suspend fun updateOpenedAt(id: String, openedAt: Long)

    @Query("UPDATE recent_documents SET lastPageIndex = :pageIndex WHERE id = :id")
    suspend fun updateLastPageIndex(id: String, pageIndex: Int)

    @Query("DELETE FROM recent_documents WHERE id = :id")
    suspend fun deleteById(id: String)
}

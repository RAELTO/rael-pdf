package com.rael.pdfreadereditor.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.rael.pdfreadereditor.data.database.entity.PdfJobEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PdfJobDao {
    @Query("SELECT * FROM pdf_jobs ORDER BY timestampMs DESC")
    fun getAll(): Flow<List<PdfJobEntity>>

    @Insert
    suspend fun insert(job: PdfJobEntity)

    @Query("DELETE FROM pdf_jobs WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM pdf_jobs")
    suspend fun deleteAll()
}

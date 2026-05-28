package com.rael.pdfreadereditor.data.jobs

import com.rael.pdfreadereditor.data.database.dao.PdfJobDao
import com.rael.pdfreadereditor.data.database.entity.PdfJobEntity
import kotlinx.coroutines.flow.Flow

class PdfJobRepository(private val dao: PdfJobDao) {

    val jobs: Flow<List<PdfJobEntity>> = dao.getAll()

    suspend fun record(
        jobType: String,
        inputName: String,
        outputName: String,
        status: String,
        error: String? = null
    ) {
        dao.insert(
            PdfJobEntity(
                jobType = jobType,
                inputName = inputName,
                outputName = outputName,
                timestampMs = System.currentTimeMillis(),
                status = status,
                errorMessage = error
            )
        )
    }

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun deleteAll() = dao.deleteAll()
}

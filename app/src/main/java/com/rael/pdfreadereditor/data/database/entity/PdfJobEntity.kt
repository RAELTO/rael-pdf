package com.rael.pdfreadereditor.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pdf_jobs")
data class PdfJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobType: String,
    val inputName: String,
    val outputName: String,
    val timestampMs: Long,
    val status: String,
    val errorMessage: String? = null
)

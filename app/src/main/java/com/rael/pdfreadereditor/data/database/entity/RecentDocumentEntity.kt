package com.rael.pdfreadereditor.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_documents")
data class RecentDocumentEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val localPath: String,
    val sizeBytes: Long,
    val pageCount: Int?,
    val openedAt: Long,
    val lastPageIndex: Int = 0
)

package com.rael.pdfreadereditor.feature.library

data class RecentDocumentItem(
    val id: String,
    val displayName: String,
    val sizeBytes: Long,
    val pageCount: Int?,
    val openedAt: Long
)

data class LibraryUiState(
    val recentDocuments: List<RecentDocumentItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

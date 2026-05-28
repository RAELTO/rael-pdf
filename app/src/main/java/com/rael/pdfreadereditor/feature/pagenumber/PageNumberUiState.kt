package com.rael.pdfreadereditor.feature.pagenumber

import java.io.File

data class PageNumberUiState(
    val sourceFile: File? = null,
    val sourceName: String = "",
    val pageCount: Int = 0,
    val startFrom: Int = 1,
    val isProcessing: Boolean = false,
    val error: String? = null
)

sealed interface PageNumberEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : PageNumberEvent
}

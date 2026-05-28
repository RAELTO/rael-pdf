package com.rael.pdfreadereditor.feature.split

import java.io.File

data class SplitPdfUiState(
    val sourceFile: File? = null,
    val displayName: String = "",
    val pageCount: Int = 0,
    val pageRangeInput: String = "",
    val isLoadingFile: Boolean = false,
    val isProcessing: Boolean = false,
    val outputFile: File? = null,
    val error: String? = null
)

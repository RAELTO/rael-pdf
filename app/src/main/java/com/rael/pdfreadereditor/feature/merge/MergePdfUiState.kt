package com.rael.pdfreadereditor.feature.merge

import java.io.File

data class MergePdfUiState(
    val selectedPdfs: List<SelectedPdf> = emptyList(),
    val isImporting: Boolean = false,
    val isProcessing: Boolean = false,
    val outputFile: File? = null,
    val error: String? = null
)

data class SelectedPdf(
    val file: File,
    val displayName: String,
    val pageCount: Int
)

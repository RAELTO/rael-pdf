package com.rael.pdfreadereditor.feature.extracttext

data class ExtractTextUiState(
    val sourceName: String = "",
    val isLoading: Boolean = false,
    val extractedText: String = "",
    val error: String? = null
)

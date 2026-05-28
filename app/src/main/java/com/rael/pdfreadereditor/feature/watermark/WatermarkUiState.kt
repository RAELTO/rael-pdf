package com.rael.pdfreadereditor.feature.watermark

import java.io.File

data class WatermarkUiState(
    val sourceFile: File? = null,
    val sourceName: String = "",
    val pageCount: Int = 0,
    val watermarkText: String = "CONFIDENCIAL",
    val opacity: Float = 0.4f,
    val isDiagonal: Boolean = true,
    val isProcessing: Boolean = false,
    val error: String? = null
)

sealed interface WatermarkEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : WatermarkEvent
}

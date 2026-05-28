package com.rael.pdfreadereditor.feature.pdftoimage

import java.io.File

enum class ImageQuality(val label: String, val targetWidth: Int) {
    LOW("Baja (720px)", 720),
    MEDIUM("Media (1080px)", 1080),
    HIGH("Alta (2160px)", 2160)
}

data class PdfToImageUiState(
    val sourceFile: File? = null,
    val sourceName: String = "",
    val pageCount: Int = 0,
    val quality: ImageQuality = ImageQuality.MEDIUM,
    val isProcessing: Boolean = false,
    val progress: Int = 0,
    val error: String? = null
)

sealed interface PdfToImageEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : PdfToImageEvent
}

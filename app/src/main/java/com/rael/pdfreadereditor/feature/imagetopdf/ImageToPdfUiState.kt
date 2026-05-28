package com.rael.pdfreadereditor.feature.imagetopdf

import android.net.Uri
import java.io.File

data class ImageToPdfUiState(
    val selectedImages: List<Uri> = emptyList(),
    val isProcessing: Boolean = false,
    val error: String? = null
)

sealed interface ImageToPdfEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : ImageToPdfEvent
}

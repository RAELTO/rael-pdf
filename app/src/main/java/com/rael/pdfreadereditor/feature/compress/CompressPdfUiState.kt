package com.rael.pdfreadereditor.feature.compress

import com.rael.pdfreadereditor.core.model.CompressQuality
import java.io.File

data class CompressPdfUiState(
    val sourceFile: File? = null,
    val sourceName: String = "",
    val originalSize: Long = 0L,
    val selectedQuality: CompressQuality = CompressQuality.MEDIUM,
    val isProcessing: Boolean = false,
    val error: String? = null
)

sealed interface CompressPdfEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : CompressPdfEvent
}

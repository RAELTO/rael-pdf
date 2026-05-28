package com.rael.pdfreadereditor.feature.protect

import java.io.File

enum class ProtectMode { PROTECT, UNLOCK }

data class ProtectPdfUiState(
    val mode: ProtectMode = ProtectMode.PROTECT,
    val sourceFile: File? = null,
    val sourceName: String = "",
    val pageCount: Int = 0,
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isProcessing: Boolean = false,
    val error: String? = null
)

sealed interface ProtectPdfEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : ProtectPdfEvent
}

package com.rael.pdfreadereditor.feature.signature

import androidx.compose.ui.geometry.Offset
import com.rael.pdfreadereditor.core.model.SignaturePlacement
import java.io.File

data class SignatureUiState(
    val strokes: List<List<Offset>> = emptyList(),
    val currentStroke: List<Offset> = emptyList(),
    val sourceFile: File? = null,
    val sourceName: String = "",
    val pageCount: Int = 0,
    val targetPage: Int = 0,
    val placement: SignaturePlacement = SignaturePlacement.BOTTOM_RIGHT,
    val isLoadingFile: Boolean = false,
    val isProcessing: Boolean = false,
    val error: String? = null
) {
    val hasSignature: Boolean get() = strokes.isNotEmpty() || currentStroke.size >= 2
}

sealed interface SignatureEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : SignatureEvent
}

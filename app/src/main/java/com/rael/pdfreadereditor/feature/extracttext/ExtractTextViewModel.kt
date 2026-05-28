package com.rael.pdfreadereditor.feature.extracttext

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ExtractTextViewModel(
    private val transformEngine: PdfTransformEngine,
    private val fileStore: AppFileStore
) : ViewModel() {

    private val _state = MutableStateFlow(ExtractTextUiState())
    val state = _state.asStateFlow()

    fun importAndExtract(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, extractedText = "") }
            try {
                val imported = fileStore.importDocument(uri)
                val text = transformEngine.extractText(imported.file)
                _state.update { it.copy(sourceName = imported.displayName, extractedText = text.trim(), isLoading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Error al extraer texto") }
            }
        }
    }
}

package com.rael.pdfreadereditor.feature.watermark

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import com.rael.pdfreadereditor.data.jobs.PdfJobRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class WatermarkViewModel(
    private val transformEngine: PdfTransformEngine,
    private val fileStore: AppFileStore,
    private val jobRepository: PdfJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(WatermarkUiState())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<WatermarkEvent>()
    val events = _events.asSharedFlow()

    private var pendingExportFile: File? = null

    fun importDocument(uri: Uri) {
        viewModelScope.launch {
            try {
                val imported = fileStore.importDocument(uri)
                val count = transformEngine.getPageCount(imported.file)
                _state.update {
                    it.copy(sourceFile = imported.file, sourceName = imported.displayName, pageCount = count, error = null)
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Error al abrir el archivo") }
            }
        }
    }

    fun setWatermarkText(text: String) = _state.update { it.copy(watermarkText = text) }
    fun setOpacity(opacity: Float) = _state.update { it.copy(opacity = opacity) }
    fun setDiagonal(diagonal: Boolean) = _state.update { it.copy(isDiagonal = diagonal) }

    fun apply() {
        val src = _state.value.sourceFile ?: return
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                val name = "marcadeagua_${_state.value.sourceName}"
                val out = fileStore.createOutputFile(name)
                transformEngine.addWatermark(src, _state.value.watermarkText, _state.value.opacity, _state.value.isDiagonal, out)
                runCatching { jobRepository.record("watermark", _state.value.sourceName, name, "success") }
                pendingExportFile = out
                _events.emit(WatermarkEvent.ReadyToExport(out, name))
            } catch (e: Exception) {
                runCatching { jobRepository.record("watermark", _state.value.sourceName, "", "failed", e.message) }
                _state.update { it.copy(error = e.message ?: "Error al aplicar marca de agua") }
            } finally {
                _state.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun exportToUri(uri: Uri) {
        val file = pendingExportFile ?: return
        viewModelScope.launch { runCatching { fileStore.exportToUri(file, uri) } }
    }
}

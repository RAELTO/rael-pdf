package com.rael.pdfreadereditor.feature.compress

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.model.CompressQuality
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import com.rael.pdfreadereditor.data.jobs.PdfJobRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class CompressPdfViewModel(
    private val transformEngine: PdfTransformEngine,
    private val fileStore: AppFileStore,
    private val jobRepository: PdfJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CompressPdfUiState())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<CompressPdfEvent>()
    val events = _events.asSharedFlow()

    private var pendingExportFile: File? = null

    fun importDocument(uri: Uri) {
        viewModelScope.launch {
            try {
                val imported = fileStore.importDocument(uri)
                _state.update {
                    it.copy(
                        sourceFile = imported.file,
                        sourceName = imported.displayName,
                        originalSize = imported.sizeBytes,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Error al abrir el archivo") }
            }
        }
    }

    fun setQuality(quality: CompressQuality) = _state.update { it.copy(selectedQuality = quality) }

    fun compress() {
        val src = _state.value.sourceFile ?: return
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                val name = "comprimido_${_state.value.sourceName}"
                val out = fileStore.createOutputFile(name)
                transformEngine.compress(src, _state.value.selectedQuality, out)
                runCatching { jobRepository.record("compress", _state.value.sourceName, name, "success") }
                pendingExportFile = out
                _events.emit(CompressPdfEvent.ReadyToExport(out, name))
            } catch (e: Exception) {
                runCatching { jobRepository.record("compress", _state.value.sourceName, "", "failed", e.message) }
                _state.update { it.copy(error = e.message ?: "Error al comprimir") }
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

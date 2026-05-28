package com.rael.pdfreadereditor.feature.merge

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import com.rael.pdfreadereditor.data.jobs.PdfJobRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface MergePdfEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : MergePdfEvent
}

class MergePdfViewModel(
    private val transformEngine: PdfTransformEngine,
    private val fileStore: AppFileStore,
    private val jobRepository: PdfJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MergePdfUiState())
    val state: StateFlow<MergePdfUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<MergePdfEvent>()
    val events: SharedFlow<MergePdfEvent> = _events.asSharedFlow()

    fun addDocuments(uris: List<Uri>) {
        viewModelScope.launch {
            _state.update { it.copy(isImporting = true, error = null) }
            try {
                val newPdfs = uris.map { uri ->
                    val imported = fileStore.importDocument(uri)
                    val pageCount = runCatching { transformEngine.getPageCount(imported.file) }.getOrDefault(0)
                    SelectedPdf(file = imported.file, displayName = imported.displayName, pageCount = pageCount)
                }
                _state.update { it.copy(selectedPdfs = it.selectedPdfs + newPdfs, isImporting = false) }
            } catch (e: Exception) {
                _state.update { it.copy(isImporting = false, error = e.message ?: "Error al importar") }
            }
        }
    }

    fun removeDocument(index: Int) {
        _state.update { state ->
            state.copy(selectedPdfs = state.selectedPdfs.toMutableList().also { it.removeAt(index) })
        }
    }

    fun moveUp(index: Int) {
        if (index <= 0) return
        _state.update { state ->
            val list = state.selectedPdfs.toMutableList()
            val tmp = list[index]; list[index] = list[index - 1]; list[index - 1] = tmp
            state.copy(selectedPdfs = list)
        }
    }

    fun moveDown(index: Int) {
        if (index >= _state.value.selectedPdfs.lastIndex) return
        _state.update { state ->
            val list = state.selectedPdfs.toMutableList()
            val tmp = list[index]; list[index] = list[index + 1]; list[index + 1] = tmp
            state.copy(selectedPdfs = list)
        }
    }

    fun merge() {
        val pdfs = _state.value.selectedPdfs
        if (pdfs.size < 2) return
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                val output = fileStore.createOutputFile("merged_${System.currentTimeMillis()}.pdf")
                transformEngine.merge(pdfs.map { it.file }, output)
                runCatching { jobRepository.record("merge", pdfs.joinToString { it.displayName }, "merged.pdf", "success") }
                _state.update { it.copy(isProcessing = false, outputFile = output) }
                _events.emit(MergePdfEvent.ReadyToExport(output, "merged.pdf"))
            } catch (e: Exception) {
                runCatching { jobRepository.record("merge", pdfs.joinToString { it.displayName }, "", "failed", e.message) }
                _state.update { it.copy(isProcessing = false, error = e.message ?: "Error al unir") }
            }
        }
    }

    fun exportToUri(uri: Uri) {
        val file = _state.value.outputFile ?: return
        viewModelScope.launch {
            runCatching { fileStore.exportToUri(file, uri) }
                .onFailure { e -> _state.update { it.copy(error = e.message ?: "Error al guardar") } }
        }
    }
}

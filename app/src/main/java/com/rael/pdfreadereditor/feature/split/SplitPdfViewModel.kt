package com.rael.pdfreadereditor.feature.split

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.pdf.PagePlan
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

sealed interface SplitEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : SplitEvent
}

class SplitPdfViewModel(
    private val transformEngine: PdfTransformEngine,
    private val fileStore: AppFileStore,
    private val jobRepository: PdfJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SplitPdfUiState())
    val state: StateFlow<SplitPdfUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SplitEvent>()
    val events: SharedFlow<SplitEvent> = _events.asSharedFlow()

    fun loadDocument(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingFile = true, error = null) }
            try {
                val imported = fileStore.importDocument(uri)
                val pageCount = transformEngine.getPageCount(imported.file)
                _state.update {
                    it.copy(
                        sourceFile = imported.file,
                        displayName = imported.displayName,
                        pageCount = pageCount,
                        isLoadingFile = false
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoadingFile = false, error = e.message ?: "Error al cargar") }
            }
        }
    }

    fun updateRangeInput(input: String) {
        _state.update { it.copy(pageRangeInput = input, error = null) }
    }

    fun extractPages() {
        val source = _state.value.sourceFile ?: return
        val pageCount = _state.value.pageCount
        val indices = parsePageRanges(_state.value.pageRangeInput, pageCount)
        if (indices.isEmpty()) {
            _state.update { it.copy(error = "Rango inválido. Ejemplo: 1-3, 5, 7-10") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                val plan = indices.map { PagePlan(it) }
                val output = fileStore.createOutputFile("extraido_${System.currentTimeMillis()}.pdf")
                transformEngine.applyPagePlan(source, plan, output)
                runCatching { jobRepository.record("split", _state.value.displayName, "extraido.pdf", "success") }
                _state.update { it.copy(isProcessing = false, outputFile = output) }
                _events.emit(SplitEvent.ReadyToExport(output, "extraido.pdf"))
            } catch (e: Exception) {
                runCatching { jobRepository.record("split", _state.value.displayName, "", "failed", e.message) }
                _state.update { it.copy(isProcessing = false, error = e.message ?: "Error al extraer") }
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

    private fun parsePageRanges(input: String, maxPage: Int): List<Int> {
        val result = mutableSetOf<Int>()
        input.split(",").forEach { part ->
            val trimmed = part.trim()
            if (trimmed.contains("-")) {
                val parts = trimmed.split("-", limit = 2)
                val start = parts[0].trim().toIntOrNull() ?: return@forEach
                val end = parts[1].trim().toIntOrNull() ?: return@forEach
                if (start >= 1 && end <= maxPage && start <= end) {
                    (start..end).forEach { result.add(it - 1) }
                }
            } else {
                val page = trimmed.toIntOrNull() ?: return@forEach
                if (page in 1..maxPage) result.add(page - 1)
            }
        }
        return result.sorted()
    }
}

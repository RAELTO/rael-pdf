package com.rael.pdfreadereditor.feature.organize

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.pdf.PagePlan
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import com.rael.pdfreadereditor.core.pdf.PdfThumbnailRenderer
import com.rael.pdfreadereditor.data.jobs.PdfJobRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface OrganizeEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : OrganizeEvent
}

class OrganizePagesViewModel(
    private val transformEngine: PdfTransformEngine,
    private val thumbnailRenderer: PdfThumbnailRenderer,
    private val fileStore: AppFileStore,
    private val jobRepository: PdfJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(OrganizePagesUiState())
    val state: StateFlow<OrganizePagesUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<OrganizeEvent>()
    val events: SharedFlow<OrganizeEvent> = _events.asSharedFlow()

    private var thumbnailJob: Job? = null

    fun loadDocument(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingFile = true, error = null) }
            try {
                val imported = fileStore.importDocument(uri)
                val pageCount = transformEngine.getPageCount(imported.file)
                val pages = (0 until pageCount).map { i -> PageItem(originalIndex = i) }
                _state.update {
                    it.copy(
                        sourceFile = imported.file,
                        displayName = imported.displayName,
                        pages = pages,
                        isLoadingFile = false
                    )
                }
                loadThumbnails(imported.file, pageCount)
            } catch (e: Exception) {
                _state.update { it.copy(isLoadingFile = false, error = e.message ?: "Error al cargar") }
            }
        }
    }

    private fun loadThumbnails(file: File, pageCount: Int) {
        thumbnailJob?.cancel()
        thumbnailJob = viewModelScope.launch(Dispatchers.IO) {
            (0 until pageCount).forEach { i ->
                val bmp = runCatching { thumbnailRenderer.renderPage(file, i, 160) }.getOrNull()
                    ?: return@forEach
                _state.update { state ->
                    state.copy(pages = state.pages.map { page ->
                        if (page.originalIndex == i && page.thumbnail == null)
                            page.copy(thumbnail = bmp)
                        else page
                    })
                }
            }
        }
    }

    fun moveUp(listIndex: Int) {
        if (listIndex <= 0) return
        _state.update { state ->
            val list = state.pages.toMutableList()
            val tmp = list[listIndex]; list[listIndex] = list[listIndex - 1]; list[listIndex - 1] = tmp
            state.copy(pages = list)
        }
    }

    fun moveDown(listIndex: Int) {
        if (listIndex >= _state.value.pages.lastIndex) return
        _state.update { state ->
            val list = state.pages.toMutableList()
            val tmp = list[listIndex]; list[listIndex] = list[listIndex + 1]; list[listIndex + 1] = tmp
            state.copy(pages = list)
        }
    }

    fun rotate(listIndex: Int) {
        _state.update { state ->
            state.copy(pages = state.pages.mapIndexed { i, page ->
                if (i == listIndex) page.copy(currentRotation = (page.currentRotation + 90) % 360) else page
            })
        }
    }

    fun toggleSelection(listIndex: Int) {
        _state.update { state ->
            state.copy(pages = state.pages.mapIndexed { i, page ->
                if (i == listIndex) page.copy(isSelected = !page.isSelected) else page
            })
        }
    }

    fun deleteSelected() {
        _state.update { state -> state.copy(pages = state.pages.filter { !it.isSelected }) }
    }

    fun applyAndSave() {
        val source = _state.value.sourceFile ?: return
        val pages = _state.value.pages
        if (pages.isEmpty()) {
            _state.update { it.copy(error = "No hay páginas para guardar") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                val plan = pages.map { PagePlan(it.originalIndex, it.currentRotation) }
                val output = fileStore.createOutputFile("organizado_${System.currentTimeMillis()}.pdf")
                transformEngine.applyPagePlan(source, plan, output)
                runCatching { jobRepository.record("organize", _state.value.displayName, "organizado.pdf", "success") }
                _state.update { it.copy(isProcessing = false, outputFile = output) }
                _events.emit(OrganizeEvent.ReadyToExport(output, "organizado.pdf"))
            } catch (e: Exception) {
                runCatching { jobRepository.record("organize", _state.value.displayName, "", "failed", e.message) }
                _state.update { it.copy(isProcessing = false, error = e.message ?: "Error al procesar") }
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

package com.rael.pdfreadereditor.feature.viewer

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.model.PageAnnotation
import com.rael.pdfreadereditor.core.pdf.PdfThumbnailRenderer
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import com.rael.pdfreadereditor.data.documents.RecentDocumentRepository
import com.rael.pdfreadereditor.pdf.android.AndroidPdfEditEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

private const val PAGE_RENDER_WIDTH = 1600
private const val WINDOW_AHEAD = 4
private const val WINDOW_BEHIND = 2
private const val MAX_CACHED_PAGES = 12

sealed interface PdfViewerEvent {
    data class ReadyToExport(val outputFile: File, val suggestedName: String) : PdfViewerEvent
    data class NavigateToPage(val pageIndex: Int) : PdfViewerEvent
}

class PdfViewerViewModel(
    private val repository: RecentDocumentRepository,
    private val transformEngine: PdfTransformEngine,
    private val thumbnailRenderer: PdfThumbnailRenderer,
    private val editEngine: AndroidPdfEditEngine,
    private val fileStore: AppFileStore
) : ViewModel() {

    private val _state = MutableStateFlow(PdfViewerUiState())
    val state: StateFlow<PdfViewerUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<PdfViewerEvent>()
    val events = _events.asSharedFlow()

    private var documentId: String? = null
    private var sourceDocumentFile: File? = null
    private var documentFile: File? = null
    private var renderJob: Job? = null
    private var saveJob: Job? = null
    private var searchJob: Job? = null
    private var pendingExportFile: File? = null

    fun loadDocument(docId: String) {
        if (documentId == docId) return
        documentId = docId
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val entity = repository.getById(docId) ?: error("Documento no encontrado")
                val file = File(entity.localPath)
                sourceDocumentFile = file
                documentFile = file
                _state.update { it.copy(displayName = entity.displayName) }
                val pageCount = transformEngine.getPageCount(file)
                val lastPage = entity.lastPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                _state.update {
                    it.copy(
                        displayName = entity.displayName,
                        totalPages = pageCount,
                        initialScrollPage = lastPage,
                        currentPage = lastPage,
                        isLoading = false,
                        requiresPassword = false
                    )
                }
                renderWindow(file, lastPage, pageCount)
            } catch (e: Exception) {
                if (e.isPasswordError()) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = null,
                            requiresPassword = true,
                            totalPages = 0,
                            renderedPages = emptyMap()
                        )
                    }
                } else {
                    _state.update { it.copy(isLoading = false, error = e.message ?: "Error al abrir el documento") }
                }
            }
        }
    }

    fun setPasswordInput(value: String) {
        _state.update { it.copy(passwordInput = value, error = null) }
    }

    fun togglePasswordVisible() {
        _state.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun unlockDocument() {
        val source = sourceDocumentFile ?: return
        val password = _state.value.passwordInput
        if (password.isBlank()) {
            _state.update { it.copy(error = "Introduce la contraseña del PDF") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isUnlocking = true, error = null) }
            try {
                val pageCount = transformEngine.getPageCount(source, password)
                val unlocked = fileStore.createOutputFile("unlocked_view_${System.currentTimeMillis()}.pdf")
                transformEngine.unlock(source, password, unlocked)
                documentFile = unlocked
                _state.update {
                    it.copy(
                        totalPages = pageCount,
                        currentPage = 0,
                        initialScrollPage = 0,
                        renderedPages = emptyMap(),
                        requiresPassword = false,
                        isUnlocking = false,
                        passwordInput = "",
                        error = null
                    )
                }
                renderWindow(unlocked, 0, pageCount)
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isUnlocking = false,
                        error = if (e.isPasswordError()) {
                            "Contraseña incorrecta. Inténtalo de nuevo."
                        } else {
                            e.message ?: "No se pudo desbloquear el PDF"
                        }
                    )
                }
            }
        }
    }

    fun onPageChanged(pageIndex: Int) {
        if (pageIndex == _state.value.currentPage) return
        _state.update { it.copy(currentPage = pageIndex) }
        documentFile?.let { renderWindow(it, pageIndex, _state.value.totalPages) }
        val id = documentId ?: return
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(2_000)
            runCatching { repository.updateLastPageIndex(id, pageIndex) }
        }
    }

    private fun renderWindow(file: File, centerPage: Int, totalPages: Int) {
        renderJob?.cancel()
        renderJob = viewModelScope.launch(Dispatchers.IO) {
            val start = maxOf(0, centerPage - WINDOW_BEHIND)
            val end = minOf(totalPages - 1, centerPage + WINDOW_AHEAD)
            if (_state.value.renderedPages.size > MAX_CACHED_PAGES) {
                val keepRange = maxOf(0, centerPage - WINDOW_BEHIND - 2)..
                        minOf(totalPages - 1, centerPage + WINDOW_AHEAD + 2)
                _state.update { s ->
                    s.copy(renderedPages = s.renderedPages.filterKeys { it in keepRange })
                }
            }
            (start..end).forEach { i ->
                if (_state.value.renderedPages.containsKey(i)) return@forEach
                val bmp = runCatching {
                    thumbnailRenderer.renderPage(file, i, PAGE_RENDER_WIDTH)
                }.getOrNull() ?: return@forEach
                _state.update { s -> s.copy(renderedPages = s.renderedPages + (i to bmp)) }
            }
        }
    }

    fun toggleAnnotationMode() {
        _state.update {
            val nextAnnotating = !it.isAnnotating
            it.copy(
                isAnnotating = nextAnnotating,
                activeTool = if (nextAnnotating) AnnotationTool.POINTER else it.activeTool,
                annotationError = null
            )
        }
    }

    fun setAnnotationTool(tool: AnnotationTool) {
        _state.update { it.copy(activeTool = tool) }
    }

    fun setAnnotationColor(colorArgb: Int) {
        _state.update { it.copy(activeColorArgb = colorArgb) }
    }

    fun addAnnotation(pageIndex: Int, annotation: PageAnnotation) {
        _state.update { s ->
            val current = s.annotations[pageIndex] ?: emptyList()
            s.copy(annotations = s.annotations + (pageIndex to current + annotation))
        }
    }

    fun undoLastAnnotation(pageIndex: Int) {
        _state.update { s ->
            val current = s.annotations[pageIndex] ?: return@update s
            if (current.isEmpty()) return@update s
            val updated = current.dropLast(1)
            val newMap = if (updated.isEmpty()) s.annotations - pageIndex else s.annotations + (pageIndex to updated)
            s.copy(annotations = newMap)
        }
    }

    fun saveAnnotations() {
        val file = documentFile ?: return
        if (_state.value.annotations.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(isSavingAnnotations = true, annotationError = null) }
            try {
                val name = "anotado_${_state.value.displayName}"
                val outFile = fileStore.createOutputFile(name)
                editEngine.flattenAnnotations(file, _state.value.annotations, outFile)
                pendingExportFile = outFile
                _events.emit(PdfViewerEvent.ReadyToExport(outFile, name))
            } catch (e: Exception) {
                _state.update { it.copy(annotationError = e.message ?: "Error al guardar") }
            } finally {
                _state.update { it.copy(isSavingAnnotations = false) }
            }
        }
    }

    fun exportAnnotationsToUri(uri: Uri) {
        val file = pendingExportFile ?: return
        viewModelScope.launch { runCatching { fileStore.exportToUri(file, uri) } }
    }

    fun toggleSearch() {
        val visible = !_state.value.isSearchBarVisible
        _state.update {
            it.copy(
                isSearchBarVisible = visible,
                searchQuery = if (!visible) "" else it.searchQuery,
                searchMatchPages = if (!visible) emptyList() else it.searchMatchPages,
                currentMatchIndex = if (!visible) -1 else it.currentMatchIndex,
                isSearchLoading = false
            )
        }
        if (!visible) searchJob?.cancel()
    }

    fun updateSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query, searchMatchPages = emptyList(), currentMatchIndex = -1) }
        searchJob?.cancel()
        if (query.isBlank()) return
        searchJob = viewModelScope.launch {
            delay(300)
            performSearch(query)
        }
    }

    fun searchNext() {
        val results = _state.value.searchMatchPages
        if (results.isEmpty()) return
        val next = (_state.value.currentMatchIndex + 1) % results.size
        _state.update { it.copy(currentMatchIndex = next) }
        viewModelScope.launch { _events.emit(PdfViewerEvent.NavigateToPage(results[next])) }
    }

    fun searchPrev() {
        val results = _state.value.searchMatchPages
        if (results.isEmpty()) return
        val prev = (_state.value.currentMatchIndex - 1 + results.size) % results.size
        _state.update { it.copy(currentMatchIndex = prev) }
        viewModelScope.launch { _events.emit(PdfViewerEvent.NavigateToPage(results[prev])) }
    }

    private fun performSearch(query: String) {
        val file = documentFile ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isSearchLoading = true) }
            try {
                val pages = transformEngine.extractTextPerPage(file)
                val matchPages = pages.mapIndexedNotNull { index, text ->
                    if (text.contains(query, ignoreCase = true)) index else null
                }
                val firstIndex = if (matchPages.isNotEmpty()) 0 else -1
                _state.update {
                    it.copy(
                        searchMatchPages = matchPages,
                        currentMatchIndex = firstIndex,
                        isSearchLoading = false
                    )
                }
                if (matchPages.isNotEmpty()) {
                    _events.emit(PdfViewerEvent.NavigateToPage(matchPages[0]))
                }
            } catch (e: Exception) {
                _state.update { it.copy(isSearchLoading = false) }
            }
        }
    }

    private fun Exception.isPasswordError(): Boolean {
        val message = message.orEmpty()
        return message.contains("decrypt", ignoreCase = true) ||
                message.contains("password", ignoreCase = true)
    }
}

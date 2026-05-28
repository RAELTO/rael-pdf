package com.rael.pdfreadereditor.feature.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.data.database.entity.RecentDocumentEntity
import com.rael.pdfreadereditor.data.documents.RecentDocumentRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface LibraryEvent {
    data class OpenViewer(val documentId: String) : LibraryEvent
}

class LibraryViewModel(
    private val repository: RecentDocumentRepository,
    private val fileStore: AppFileStore
) : ViewModel() {

    private val _state = MutableStateFlow(LibraryUiState())
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<LibraryEvent>()
    val events: SharedFlow<LibraryEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.getAll().collect { entities ->
                _state.update { it.copy(recentDocuments = entities.map { e -> e.toUiItem() }) }
            }
        }
    }

    fun importDocument(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val imported = fileStore.importDocument(uri)
                val docId = UUID.randomUUID().toString()
                repository.insert(
                    RecentDocumentEntity(
                        id = docId,
                        displayName = imported.displayName,
                        localPath = imported.file.absolutePath,
                        sizeBytes = imported.sizeBytes,
                        pageCount = null,
                        openedAt = System.currentTimeMillis()
                    )
                )
                docId
            }.onSuccess { docId ->
                _state.update { it.copy(isLoading = false) }
                _events.emit(LibraryEvent.OpenViewer(docId))
            }.onFailure { e ->
                _state.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun openDocument(documentId: String) {
        viewModelScope.launch {
            repository.markOpened(documentId)
            _events.emit(LibraryEvent.OpenViewer(documentId))
        }
    }

    fun deleteDocument(documentId: String) {
        viewModelScope.launch {
            val doc = repository.getById(documentId) ?: return@launch
            fileStore.deleteDocument(doc.localPath)
            repository.delete(documentId)
        }
    }

    private fun RecentDocumentEntity.toUiItem() = RecentDocumentItem(
        id = id,
        displayName = displayName,
        sizeBytes = sizeBytes,
        pageCount = pageCount,
        openedAt = openedAt
    )
}

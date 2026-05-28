package com.rael.pdfreadereditor.feature.imagetopdf

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.data.jobs.PdfJobRepository
import com.rael.pdfreadereditor.pdf.android.AndroidPdfCreationEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class ImageToPdfViewModel(
    private val creationEngine: AndroidPdfCreationEngine,
    private val fileStore: AppFileStore,
    private val jobRepository: PdfJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ImageToPdfUiState())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<ImageToPdfEvent>()
    val events = _events.asSharedFlow()

    private var pendingExportFile: File? = null

    fun setImages(uris: List<Uri>) = _state.update { it.copy(selectedImages = uris, error = null) }

    fun addImages(uris: List<Uri>) = _state.update { it.copy(selectedImages = it.selectedImages + uris, error = null) }

    fun removeImage(uri: Uri) = _state.update { it.copy(selectedImages = it.selectedImages - uri) }

    fun moveUp(index: Int) {
        if (index <= 0) return
        _state.update { s ->
            val list = s.selectedImages.toMutableList()
            val tmp = list[index]; list[index] = list[index - 1]; list[index - 1] = tmp
            s.copy(selectedImages = list)
        }
    }

    fun moveDown(index: Int) {
        _state.update { s ->
            if (index >= s.selectedImages.size - 1) return@update s
            val list = s.selectedImages.toMutableList()
            val tmp = list[index]; list[index] = list[index + 1]; list[index + 1] = tmp
            s.copy(selectedImages = list)
        }
    }

    fun convert() {
        val images = _state.value.selectedImages
        if (images.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                val name = "imagenes_${System.currentTimeMillis()}.pdf"
                val out = fileStore.createOutputFile(name)
                creationEngine.imagesToPdf(images, out)
                runCatching { jobRepository.record("image_to_pdf", "${images.size} imagen(es)", name, "success") }
                pendingExportFile = out
                _events.emit(ImageToPdfEvent.ReadyToExport(out, name))
            } catch (e: Exception) {
                runCatching { jobRepository.record("image_to_pdf", "${images.size} imagen(es)", "", "failed", e.message) }
                _state.update { it.copy(error = e.message ?: "Error al crear el PDF") }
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

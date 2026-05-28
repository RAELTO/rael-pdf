package com.rael.pdfreadereditor.feature.pdftoimage

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.pdf.PdfThumbnailRenderer
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import com.rael.pdfreadereditor.data.jobs.PdfJobRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PdfToImageViewModel(
    private val transformEngine: PdfTransformEngine,
    private val thumbnailRenderer: PdfThumbnailRenderer,
    private val fileStore: AppFileStore,
    private val jobRepository: PdfJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(PdfToImageUiState())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<PdfToImageEvent>()
    val events = _events.asSharedFlow()

    private var pendingExportFile: File? = null

    fun importDocument(uri: Uri) {
        viewModelScope.launch {
            try {
                val imported = fileStore.importDocument(uri)
                val count = transformEngine.getPageCount(imported.file)
                _state.update { it.copy(sourceFile = imported.file, sourceName = imported.displayName, pageCount = count, error = null) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Error al abrir el archivo") }
            }
        }
    }

    fun setQuality(quality: ImageQuality) = _state.update { it.copy(quality = quality) }

    fun convert() {
        val src = _state.value.sourceFile ?: return
        val totalPages = _state.value.pageCount
        val width = _state.value.quality.targetWidth
        val baseName = _state.value.sourceName.removeSuffix(".pdf")
        if (totalPages <= 0) {
            _state.update { it.copy(error = "El PDF no tiene páginas exportables") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, progress = 0, error = null) }
            try {
                val zipFile = fileStore.createOutputFile("${baseName}_imagenes.zip")
                withContext(Dispatchers.IO) {
                    ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
                        for (i in 0 until totalPages) {
                            val bmp = thumbnailRenderer.renderPage(src, i, width)
                            val entry = ZipEntry("pagina_${String.format("%03d", i + 1)}.jpg")
                            zip.putNextEntry(entry)
                            bmp.compress(Bitmap.CompressFormat.JPEG, 90, zip)
                            zip.closeEntry()
                            bmp.recycle()
                            _state.update { it.copy(progress = ((i + 1) * 100 / totalPages)) }
                        }
                    }
                }
                runCatching { jobRepository.record("pdf_to_image", _state.value.sourceName, "${baseName}_imagenes.zip", "success") }
                pendingExportFile = zipFile
                _events.emit(PdfToImageEvent.ReadyToExport(zipFile, "${baseName}_imagenes.zip"))
            } catch (e: Exception) {
                runCatching { jobRepository.record("pdf_to_image", _state.value.sourceName, "", "failed", e.message) }
                _state.update { it.copy(error = e.message ?: "Error al convertir") }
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

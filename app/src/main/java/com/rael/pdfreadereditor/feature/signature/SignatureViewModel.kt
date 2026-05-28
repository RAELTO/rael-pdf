package com.rael.pdfreadereditor.feature.signature

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.model.SignaturePlacement
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import com.rael.pdfreadereditor.data.jobs.PdfJobRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SignatureViewModel(
    private val transformEngine: PdfTransformEngine,
    private val fileStore: AppFileStore,
    private val jobRepository: PdfJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SignatureUiState())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<SignatureEvent>()
    val events = _events.asSharedFlow()

    private var pendingExportFile: java.io.File? = null

    var canvasSize: IntSize = IntSize.Zero

    fun startStroke(offset: Offset) {
        _state.update { it.copy(currentStroke = listOf(offset)) }
    }

    fun continueStroke(offset: Offset) {
        _state.update { it.copy(currentStroke = it.currentStroke + offset) }
    }

    fun endStroke() {
        val stroke = _state.value.currentStroke
        _state.update {
            if (stroke.size >= 2) {
                it.copy(strokes = it.strokes + listOf(stroke), currentStroke = emptyList())
            } else {
                it.copy(currentStroke = emptyList())
            }
        }
    }

    fun clearSignature() {
        _state.update { it.copy(strokes = emptyList(), currentStroke = emptyList()) }
    }

    fun undoLastStroke() {
        _state.update { it.copy(strokes = it.strokes.dropLast(1)) }
    }

    fun importDocument(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingFile = true, error = null) }
            try {
                val imported = fileStore.importDocument(uri)
                val count = transformEngine.getPageCount(imported.file)
                _state.update {
                    it.copy(
                        sourceFile = imported.file,
                        sourceName = imported.displayName,
                        pageCount = count,
                        targetPage = 0,
                        isLoadingFile = false
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoadingFile = false, error = e.message ?: "Error al abrir el archivo") }
            }
        }
    }

    fun setTargetPage(page: Int) {
        _state.update { it.copy(targetPage = page.coerceIn(0, (it.pageCount - 1).coerceAtLeast(0))) }
    }

    fun setPlacement(placement: SignaturePlacement) {
        _state.update { it.copy(placement = placement) }
    }

    fun apply() {
        val src = _state.value.sourceFile ?: return
        if (!_state.value.hasSignature) {
            _state.update { it.copy(error = "Dibuja una firma primero") }
            return
        }
        val size = canvasSize
        if (size.width == 0) return

        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                val state = _state.value
                val allStrokes = state.strokes +
                    if (state.currentStroke.size >= 2) listOf(state.currentStroke) else emptyList()
                val bitmap = rasterizeSignature(allStrokes, size)
                    ?: error("No se pudo generar la imagen de la firma")

                val outName = "firmado_${state.sourceName}"
                val out = fileStore.createOutputFile(outName)
                transformEngine.applySignature(src, bitmap, state.targetPage, state.placement, out)
                runCatching { jobRepository.record("signature", state.sourceName, outName, "success") }
                pendingExportFile = out
                _events.emit(SignatureEvent.ReadyToExport(out, outName))
            } catch (e: Exception) {
                runCatching { jobRepository.record("signature", _state.value.sourceName, "", "failed", e.message) }
                _state.update { it.copy(error = e.message ?: "Error al aplicar la firma") }
            } finally {
                _state.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun exportToUri(uri: Uri) {
        val file = pendingExportFile ?: return
        viewModelScope.launch { runCatching { fileStore.exportToUri(file, uri) } }
    }

    private fun rasterizeSignature(strokes: List<List<Offset>>, size: IntSize): Bitmap? {
        if (strokes.isEmpty()) return null
        val bmp = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = (size.width * 0.014f).coerceAtLeast(4f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        strokes.forEach { stroke ->
            if (stroke.size >= 2) {
                val path = Path()
                path.moveTo(stroke[0].x, stroke[0].y)
                stroke.drop(1).forEach { pt -> path.lineTo(pt.x, pt.y) }
                canvas.drawPath(path, paint)
            }
        }
        return bmp
    }
}

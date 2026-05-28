package com.rael.pdfreadereditor.feature.techtest

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

data class TechTestState(
    val pdfsCreated: Boolean = false,
    val mergedPdfReady: Boolean = false,
    val renderedPage: Bitmap? = null,
    val isLoading: Boolean = false,
    val log: String = ""
)

class TechTestViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(TechTestState())
    val state: StateFlow<TechTestState> = _state.asStateFlow()

    private val workDir: File
        get() = getApplication<Application>().filesDir

    fun createTestPdfs() {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                createSimplePdf(File(workDir, "test1.pdf"), "PDF de prueba 1", Color.argb(60, 21, 101, 192))
                createSimplePdf(File(workDir, "test2.pdf"), "PDF de prueba 2", Color.argb(60, 183, 28, 28))
            }.onSuccess {
                _state.update { it.copy(
                    isLoading = false,
                    pdfsCreated = true,
                    log = it.log + "\n✓ test1.pdf y test2.pdf creados en almacenamiento interno"
                )}
            }.onFailure { e ->
                _state.update { it.copy(
                    isLoading = false,
                    log = it.log + "\n✗ Error creando PDFs: ${e.message}"
                )}
            }
        }
    }

    private fun createSimplePdf(file: File, title: String, bgColor: Int) {
        val pageW = 595
        val pageH = 842
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val canvas = page.canvas

        val bgPaint = Paint().apply { color = bgColor }
        canvas.drawRect(40f, 40f, (pageW - 40).toFloat(), (pageH - 40).toFloat(), bgPaint)

        val titlePaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 42f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(title, 80f, 180f, titlePaint)

        val subPaint = Paint().apply {
            color = Color.GRAY
            textSize = 22f
        }
        canvas.drawText("Motor: android.graphics.pdf.PdfDocument", 80f, 230f, subPaint)
        canvas.drawText("Fase 0 — Prueba técnica", 80f, 265f, subPaint)

        doc.finishPage(page)
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    fun mergePdfs() {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                val merger = PDFMergerUtility()
                merger.addSource(File(workDir, "test1.pdf"))
                merger.addSource(File(workDir, "test2.pdf"))
                val outputFile = File(workDir, "merged.pdf")
                FileOutputStream(outputFile).use { out ->
                    merger.setDestinationStream(out)
                    merger.mergeDocuments(MemoryUsageSetting.setupMainMemoryOnly())
                }
                outputFile.length()
            }.onSuccess { size ->
                _state.update { it.copy(
                    isLoading = false,
                    mergedPdfReady = true,
                    log = it.log + "\n✓ merged.pdf creado ($size bytes) — Motor: PDFBox-Android"
                )}
            }.onFailure { e ->
                _state.update { it.copy(
                    isLoading = false,
                    log = it.log + "\n✗ Error al unir: ${e.message}"
                )}
            }
        }
    }

    fun renderFirstPage() {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                val file = File(workDir, "merged.pdf")
                val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(fd)
                val page = renderer.openPage(0)
                val scale = 2
                val bitmap = Bitmap.createBitmap(
                    page.width * scale,
                    page.height * scale,
                    Bitmap.Config.ARGB_8888
                )
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                renderer.close()
                fd.close()
                bitmap
            }.onSuccess { bitmap ->
                _state.update { it.copy(
                    isLoading = false,
                    renderedPage = bitmap,
                    log = it.log + "\n✓ Página 0 renderizada (${bitmap.width}×${bitmap.height} px) — Motor: PdfRenderer"
                )}
            }.onFailure { e ->
                _state.update { it.copy(
                    isLoading = false,
                    log = it.log + "\n✗ Error al renderizar: ${e.message}"
                )}
            }
        }
    }
}

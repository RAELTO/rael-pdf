package com.rael.pdfreadereditor.pdf.android

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.rael.pdfreadereditor.core.model.PageAnnotation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AndroidPdfEditEngine {

    suspend fun flattenAnnotations(
        sourceFile: File,
        annotations: Map<Int, List<PageAnnotation>>,
        outputFile: File
    ) = withContext(Dispatchers.IO) {
        PdfRenderer(ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer ->
            val doc = PdfDocument()
            try {
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val w = page.width
                        val h = page.height
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        annotations[i]?.let { anns ->
                            val canvas = Canvas(bmp)
                            anns.forEach { drawAnnotation(canvas, it, w.toFloat(), h.toFloat()) }
                        }
                        val pageInfo = PdfDocument.PageInfo.Builder(w, h, i + 1).create()
                        val docPage = doc.startPage(pageInfo)
                        docPage.canvas.drawBitmap(bmp, 0f, 0f, null)
                        doc.finishPage(docPage)
                        bmp.recycle()
                    }
                }
                outputFile.outputStream().use { doc.writeTo(it) }
            } finally {
                doc.close()
            }
        }
    }

    private fun drawAnnotation(canvas: Canvas, ann: PageAnnotation, w: Float, h: Float) {
        when (ann) {
            is PageAnnotation.Stroke -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ann.colorArgb
                    strokeWidth = ann.strokeWidthNorm * w
                    style = Paint.Style.STROKE
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                }
                val path = Path()
                val pts = ann.normalizedPoints
                if (pts.size >= 4) {
                    path.moveTo(pts[0] * w, pts[1] * h)
                    var k = 2
                    while (k + 1 < pts.size) {
                        path.lineTo(pts[k] * w, pts[k + 1] * h)
                        k += 2
                    }
                }
                canvas.drawPath(path, paint)
            }
            is PageAnnotation.HighlightRect -> {
                val paint = Paint().apply {
                    color = ann.colorArgb
                    style = Paint.Style.FILL
                }
                canvas.drawRect(ann.left * w, ann.top * h, ann.right * w, ann.bottom * h, paint)
            }
            is PageAnnotation.TextLabel -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ann.colorArgb
                    textSize = ann.fontSizeNorm * h
                }
                canvas.drawText(ann.text, ann.x * w, ann.y * h, paint)
            }
        }
    }
}

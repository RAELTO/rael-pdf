package com.rael.pdfreadereditor.pdf.pdfbox

import android.graphics.Bitmap
import com.rael.pdfreadereditor.core.model.CompressQuality
import com.rael.pdfreadereditor.core.model.SignaturePlacement
import com.rael.pdfreadereditor.core.pdf.PagePlan
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

class PdfBoxTransformEngine : PdfTransformEngine {

    override suspend fun getPageCount(file: File): Int = withContext(Dispatchers.IO) {
        PDDocument.load(file).use { it.numberOfPages }
    }

    override suspend fun getPageCount(file: File, password: String): Int = withContext(Dispatchers.IO) {
        PDDocument.load(file, password).use { it.numberOfPages }
    }

    override suspend fun merge(inputs: List<File>, output: File): Unit = withContext(Dispatchers.IO) {
        val merger = PDFMergerUtility()
        merger.destinationFileName = output.absolutePath
        inputs.forEach { merger.addSource(it) }
        merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
    }

    override suspend fun applyPagePlan(input: File, plan: List<PagePlan>, output: File): Unit = withContext(Dispatchers.IO) {
        PDDocument.load(input).use { source ->
            PDDocument().use { result ->
                plan.forEach { pagePlan ->
                    val importedPage = result.importPage(source.getPage(pagePlan.originalIndex))
                    if (pagePlan.additionalRotation != 0) {
                        importedPage.rotation = (importedPage.rotation + pagePlan.additionalRotation + 360) % 360
                    }
                }
                result.save(output)
            }
        }
    }

    override suspend fun splitByRanges(input: File, ranges: List<IntRange>, outputDir: File): List<File> = withContext(Dispatchers.IO) {
        outputDir.mkdirs()
        PDDocument.load(input).use { source ->
            ranges.mapIndexed { idx, range ->
                val outFile = File(outputDir, "parte_${idx + 1}.pdf")
                PDDocument().use { part ->
                    range.forEach { i -> part.importPage(source.getPage(i)) }
                    part.save(outFile)
                }
                outFile
            }
        }
    }

    override suspend fun addWatermark(
        input: File,
        text: String,
        opacity: Float,
        diagonal: Boolean,
        output: File
    ): Unit = withContext(Dispatchers.IO) {
        PDDocument.load(input).use { doc ->
            val font = PDType1Font.HELVETICA_BOLD
            val fontSize = 54f
            val safeText = text.filter { it.code in 32..255 }.ifBlank { "MARCA DE AGUA" }
            val textWidth = font.getStringWidth(safeText) / 1000f * fontSize

            for (page in doc.pages) {
                val box = page.mediaBox
                val pw = box.width
                val ph = box.height

                PDPageContentStream(
                    doc, page,
                    PDPageContentStream.AppendMode.APPEND, true, true
                ).use { cs ->
                    // Gray color to simulate a watermark look
                    val gray = 1f - opacity.coerceIn(0f, 1f) * 0.7f
                    cs.setNonStrokingColor(gray, gray, gray)
                    cs.beginText()
                    cs.setFont(font, fontSize)

                    if (diagonal) {
                        val angle = Math.PI / 4
                        val cosA = cos(angle).toFloat()
                        val sinA = sin(angle).toFloat()
                        val cx = pw / 2f - textWidth / 2f * cosA
                        val cy = ph / 2f - textWidth / 2f * sinA
                        cs.setTextMatrix(Matrix(cosA, sinA, -sinA, cosA, cx, cy))
                    } else {
                        cs.newLineAtOffset((pw - textWidth) / 2f, ph / 2f)
                    }

                    cs.showText(safeText)
                    cs.endText()
                }
            }
            doc.save(output)
        }
    }

    override suspend fun addPageNumbers(
        input: File,
        startFrom: Int,
        output: File
    ): Unit = withContext(Dispatchers.IO) {
        PDDocument.load(input).use { doc ->
            val font = PDType1Font.HELVETICA
            val fontSize = 12f
            val margin = 24f

            doc.pages.forEachIndexed { idx, page ->
                val box = page.mediaBox
                val pw = box.width
                val text = "${startFrom + idx}"
                val textWidth = font.getStringWidth(text) / 1000f * fontSize

                PDPageContentStream(
                    doc, page,
                    PDPageContentStream.AppendMode.APPEND, true, true
                ).use { cs ->
                    cs.setNonStrokingColor(0f, 0f, 0f)
                    cs.beginText()
                    cs.setFont(font, fontSize)
                    cs.newLineAtOffset((pw - textWidth) / 2f, margin)
                    cs.showText(text)
                    cs.endText()
                }
            }
            doc.save(output)
        }
    }

    override suspend fun protect(input: File, password: String, output: File): Unit = withContext(Dispatchers.IO) {
        PDDocument.load(input).use { doc ->
            val ap = AccessPermission()
            val spp = StandardProtectionPolicy(password, password, ap)
            spp.encryptionKeyLength = 128
            doc.protect(spp)
            doc.save(output)
        }
    }

    override suspend fun unlock(input: File, password: String, output: File): Unit = withContext(Dispatchers.IO) {
        PDDocument.load(input, password).use { doc ->
            doc.setAllSecurityToBeRemoved(true)
            doc.save(output)
        }
    }

    override suspend fun extractText(input: File): String = withContext(Dispatchers.IO) {
        PDDocument.load(input).use { doc ->
            PDFTextStripper().getText(doc)
        }
    }

    override suspend fun compress(input: File, quality: CompressQuality, output: File): Unit = withContext(Dispatchers.IO) {
        val (maxDim, jpegQuality) = when (quality) {
            CompressQuality.LOW    -> 800  to 0.40f
            CompressQuality.MEDIUM -> 1400 to 0.65f
            CompressQuality.HIGH   -> 1920 to 0.82f
        }
        PDDocument.load(input).use { doc ->
            for (page in doc.pages) {
                compressResources(doc, page.resources, maxDim, jpegQuality)
            }
            doc.save(output)
        }
    }

    override suspend fun applySignature(
        input: File,
        signature: Bitmap,
        pageIndex: Int,
        placement: SignaturePlacement,
        output: File
    ): Unit = withContext(Dispatchers.IO) {
        PDDocument.load(input).use { doc ->
            val page = doc.getPage(pageIndex.coerceIn(0, doc.numberOfPages - 1))
            val pageW = page.mediaBox.width
            val pageH = page.mediaBox.height
            val sigW = pageW * 0.28f
            val sigH = if (signature.width > 0) sigW * signature.height / signature.width else sigW * 0.4f
            val margin = pageW * 0.04f
            val x = when (placement) {
                SignaturePlacement.BOTTOM_LEFT -> margin
                SignaturePlacement.BOTTOM_CENTER -> (pageW - sigW) / 2f
                SignaturePlacement.BOTTOM_RIGHT -> pageW - sigW - margin
            }
            val y = margin
            val pdImage = LosslessFactory.createFromImage(doc, signature)
            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                cs.drawImage(pdImage, x, y, sigW, sigH)
            }
            doc.save(output)
        }
    }

    override suspend fun extractTextPerPage(input: File): List<String> = withContext(Dispatchers.IO) {
        PDDocument.load(input).use { doc ->
            (0 until doc.numberOfPages).map { pageNum ->
                val stripper = PDFTextStripper().apply {
                    startPage = pageNum + 1
                    endPage = pageNum + 1
                }
                runCatching { stripper.getText(doc) }.getOrDefault("")
            }
        }
    }

    private fun compressResources(
        doc: com.tom_roush.pdfbox.pdmodel.PDDocument,
        resources: com.tom_roush.pdfbox.pdmodel.PDResources?,
        maxDim: Int,
        quality: Float
    ) {
        if (resources == null) return
        val xObjDict = resources.cosObject.getDictionaryObject(COSName.XOBJECT) as? COSDictionary ?: return
        for (name in resources.xObjectNames) {
            val xObj = runCatching { resources.getXObject(name) }.getOrNull() ?: continue
            when (xObj) {
                is PDImageXObject -> {
                    val bmp = runCatching { xObj.image }.getOrNull() ?: continue
                    val scaled = if (bmp.width > maxDim || bmp.height > maxDim) {
                        val ratio = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height)
                        val w = (bmp.width * ratio).toInt().coerceAtLeast(1)
                        val h = (bmp.height * ratio).toInt().coerceAtLeast(1)
                        Bitmap.createScaledBitmap(bmp, w, h, true)
                    } else bmp
                    runCatching {
                        val jpegXObj = JPEGFactory.createFromImage(doc, scaled, quality)
                        xObjDict.setItem(name, jpegXObj.cosObject)
                    }
                    if (scaled !== bmp) scaled.recycle()
                }
                is PDFormXObject -> compressResources(doc, xObj.resources, maxDim, quality)
            }
        }
    }
}

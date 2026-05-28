package com.rael.pdfreadereditor.core.pdf

import android.graphics.Bitmap
import com.rael.pdfreadereditor.core.model.CompressQuality
import com.rael.pdfreadereditor.core.model.SignaturePlacement
import java.io.File

data class PagePlan(
    val originalIndex: Int,
    val additionalRotation: Int = 0
)

interface PdfTransformEngine {
    suspend fun getPageCount(file: File): Int
    suspend fun getPageCount(file: File, password: String): Int
    suspend fun merge(inputs: List<File>, output: File)
    suspend fun applyPagePlan(input: File, plan: List<PagePlan>, output: File)
    suspend fun splitByRanges(input: File, ranges: List<IntRange>, outputDir: File): List<File>
    suspend fun addWatermark(input: File, text: String, opacity: Float, diagonal: Boolean, output: File)
    suspend fun addPageNumbers(input: File, startFrom: Int, output: File)
    suspend fun protect(input: File, password: String, output: File)
    suspend fun unlock(input: File, password: String, output: File)
    suspend fun extractText(input: File): String
    suspend fun compress(input: File, quality: CompressQuality, output: File)
    suspend fun applySignature(input: File, signature: Bitmap, pageIndex: Int, placement: SignaturePlacement, output: File)
    suspend fun extractTextPerPage(input: File): List<String>
}

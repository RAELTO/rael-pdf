package com.rael.pdfreadereditor.pdf.android

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

class AndroidPdfCreationEngine(private val contentResolver: ContentResolver) {
    private companion object {
        const val MAX_DECODE_DIMENSION = 2480
    }

    suspend fun imagesToPdf(imageUris: List<Uri>, outputFile: File) = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            imageUris.forEachIndexed { index, uri ->
                val bmp = decodeBitmap(uri) ?: return@forEachIndexed
                val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, index + 1).create()
                val page = doc.startPage(pageInfo)
                page.canvas.drawBitmap(bmp, 0f, 0f, null)
                doc.finishPage(page)
                bmp.recycle()
            }
            outputFile.outputStream().use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }

    private fun decodeBitmap(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        } ?: return null

        val rawBmp = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(
                it,
                null,
                BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            )
        } ?: return null

        val rotation = contentResolver.openInputStream(uri)?.use { getExifRotation(it) } ?: 0f
        if (rotation == 0f) return rawBmp

        val matrix = Matrix().apply { postRotate(rotation) }
        return Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true)
            .also { if (it != rawBmp) rawBmp.recycle() }
    }

    private fun getExifRotation(stream: InputStream): Float {
        return try {
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (_: Exception) {
            0f
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int): Int {
        var sampleSize = 1
        var scaledWidth = width
        var scaledHeight = height
        while (scaledWidth / 2 >= MAX_DECODE_DIMENSION || scaledHeight / 2 >= MAX_DECODE_DIMENSION) {
            sampleSize *= 2
            scaledWidth /= 2
            scaledHeight /= 2
        }
        return sampleSize
    }
}

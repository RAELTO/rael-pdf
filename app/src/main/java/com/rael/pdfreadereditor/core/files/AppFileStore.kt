package com.rael.pdfreadereditor.core.files

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class ImportedDocument(
    val file: File,
    val displayName: String,
    val sizeBytes: Long
)

class AppFileStore(private val context: Context) {

    private val workspaceDir = File(context.filesDir, "workspace").also { it.mkdirs() }

    suspend fun importDocument(uri: android.net.Uri): ImportedDocument = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri)
        val destFile = File(workspaceDir, "${UUID.randomUUID()}_$displayName")

        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: error("No se pudo abrir el archivo: $uri")

        ImportedDocument(
            file = destFile,
            displayName = displayName,
            sizeBytes = destFile.length()
        )
    }

    fun createOutputFile(name: String): File = File(workspaceDir, name)

    suspend fun exportToUri(file: File, uri: Uri): Unit = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            file.inputStream().use { input -> input.copyTo(out) }
        } ?: error("No se pudo abrir el destino de exportación")
    }

    fun deleteDocument(localPath: String) {
        File(localPath).takeIf { it.exists() }?.delete()
    }

    private fun resolveDisplayName(uri: android.net.Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return "${System.currentTimeMillis()}.pdf"
    }
}

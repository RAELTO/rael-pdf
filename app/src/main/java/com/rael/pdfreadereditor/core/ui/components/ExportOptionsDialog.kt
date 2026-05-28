package com.rael.pdfreadereditor.core.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.core.content.FileProvider
import java.io.File

fun shareFile(context: Context, file: File) {
    val mimeType = when (file.extension.lowercase()) {
        "pdf" -> "application/pdf"
        "zip" -> "application/zip"
        else -> "*/*"
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, null))
}

@Composable
fun ExportOptionsDialog(
    suggestedName: String,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Archivo listo") },
        text = { Text(suggestedName) },
        confirmButton = {
            Button(onClick = { onSave(); onDismiss() }) { Text("Guardar como…") }
        },
        dismissButton = {
            OutlinedButton(onClick = { onShare(); onDismiss() }) {
                Icon(Icons.Outlined.Share, contentDescription = null)
                Text(" Compartir")
            }
        }
    )
}

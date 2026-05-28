package com.rael.pdfreadereditor

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.rael.pdfreadereditor.navigation.AppNavHost
import com.rael.pdfreadereditor.ui.PdfReaderEditorTheme

class MainActivity : ComponentActivity() {
    private var externalPdfUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        externalPdfUri = intent.pdfUri()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        setContent {
            PdfReaderEditorTheme {
                AppNavHost(
                    externalPdfUri = externalPdfUri,
                    onExternalPdfHandled = { externalPdfUri = null },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        externalPdfUri = intent.pdfUri()
    }

    private fun Intent?.pdfUri(): Uri? {
        if (this == null) return null
        return when (action) {
            Intent.ACTION_VIEW -> data
            Intent.ACTION_SEND -> streamUri()
            else -> null
        }
    }

    private fun Intent.streamUri(): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(Intent.EXTRA_STREAM)
        }
}

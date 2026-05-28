package com.rael.pdfreadereditor.feature.techtest

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun TechTestScreen(
    innerPadding: PaddingValues = PaddingValues(),
    viewModel: TechTestViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Fase 0 — Prueba técnica", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Verifica que los tres motores PDF funcionan en el dispositivo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = viewModel::createTestPdfs,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading
        ) {
            Text("1. Crear PDFs de prueba")
        }

        OutlinedButton(
            onClick = viewModel::mergePdfs,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.pdfsCreated && !state.isLoading
        ) {
            Text("2. Unir PDFs con PDFBox-Android")
        }

        OutlinedButton(
            onClick = viewModel::renderFirstPage,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.mergedPdfReady && !state.isLoading
        ) {
            Text("3. Renderizar página con PdfRenderer")
        }

        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (state.log.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = state.log.trimStart('\n'),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        state.renderedPage?.let { bitmap ->
            Spacer(Modifier.height(4.dp))
            Text("Vista previa de merged.pdf:", style = MaterialTheme.typography.labelMedium)
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Página 0 de merged.pdf",
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
            )
        }
    }
}

package com.rael.pdfreadereditor.feature.watermark

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.rael.pdfreadereditor.core.ui.components.ExportOptionsDialog
import com.rael.pdfreadereditor.core.ui.components.shareFile
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatermarkScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: WatermarkViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingExport by remember { mutableStateOf<WatermarkEvent.ReadyToExport?>(null) }

    val pickPdf = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        uri?.let { viewModel.importDocument(it) }
    }
    val saveLauncher = rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        uri?.let { viewModel.exportToUri(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is WatermarkEvent.ReadyToExport -> pendingExport = event
            }
        }
    }

    pendingExport?.let { export ->
        ExportOptionsDialog(
            suggestedName = export.suggestedName,
            onSave = { saveLauncher.launch(export.suggestedName); pendingExport = null },
            onShare = { shareFile(context, export.outputFile); pendingExport = null },
            onDismiss = { pendingExport = null }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Marca de agua") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedButton(onClick = { pickPdf.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.sourceName.isEmpty()) "Seleccionar PDF" else state.sourceName)
            }

            if (state.pageCount > 0) {
                Text("${state.pageCount} páginas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            OutlinedTextField(
                value = state.watermarkText,
                onValueChange = { viewModel.setWatermarkText(it) },
                label = { Text("Texto de marca de agua") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text("Opacidad: ${(state.opacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
            Slider(value = state.opacity, onValueChange = { viewModel.setOpacity(it) }, valueRange = 0.1f..0.9f)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Diagonal", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = state.isDiagonal, onCheckedChange = { viewModel.setDiagonal(it) })
            }

            if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(8.dp))

            if (state.isProcessing) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                Button(
                    onClick = { viewModel.apply() },
                    enabled = state.sourceFile != null && state.watermarkText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Aplicar marca de agua")
                }
            }
        }
    }
}

package com.rael.pdfreadereditor.feature.protect

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProtectPdfScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: ProtectPdfViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingExport by remember { mutableStateOf<ProtectPdfEvent.ReadyToExport?>(null) }

    val pickPdf = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        uri?.let { viewModel.importDocument(it) }
    }
    val saveLauncher = rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        uri?.let { viewModel.exportToUri(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ProtectPdfEvent.ReadyToExport -> pendingExport = event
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
                title = { Text("Proteger / Desbloquear") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.mode == ProtectMode.PROTECT,
                    onClick = { viewModel.setMode(ProtectMode.PROTECT) },
                    label = { Text("Proteger") }
                )
                FilterChip(
                    selected = state.mode == ProtectMode.UNLOCK,
                    onClick = { viewModel.setMode(ProtectMode.UNLOCK) },
                    label = { Text("Desbloquear") }
                )
            }

            OutlinedButton(onClick = { pickPdf.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.sourceName.isEmpty()) "Seleccionar PDF" else state.sourceName)
            }

            if (state.pageCount > 0) {
                Text("${state.pageCount} páginas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            OutlinedTextField(
                value = state.password,
                onValueChange = { viewModel.setPassword(it) },
                label = { Text(if (state.mode == ProtectMode.PROTECT) "Nueva contraseña" else "Contraseña actual") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = if (state.passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { viewModel.togglePasswordVisible() }) {
                        Icon(
                            if (state.passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = null
                        )
                    }
                }
            )

            if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (state.isProcessing) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                Button(
                    onClick = { viewModel.apply() },
                    enabled = state.sourceFile != null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.mode == ProtectMode.PROTECT) "Proteger PDF" else "Desbloquear PDF")
                }
            }
        }
    }
}

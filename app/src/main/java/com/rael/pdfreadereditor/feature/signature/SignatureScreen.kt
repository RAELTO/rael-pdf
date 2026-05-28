package com.rael.pdfreadereditor.feature.signature

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rael.pdfreadereditor.core.model.SignaturePlacement
import com.rael.pdfreadereditor.core.ui.components.ExportOptionsDialog
import com.rael.pdfreadereditor.core.ui.components.shareFile
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignatureScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: SignatureViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingExport by remember { mutableStateOf<SignatureEvent.ReadyToExport?>(null) }

    val pickPdf = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        uri?.let { viewModel.importDocument(it) }
    }
    val saveLauncher = rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        uri?.let { viewModel.exportToUri(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SignatureEvent.ReadyToExport -> pendingExport = event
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
                title = { Text("Firma simple") },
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
            Text("Dibuja tu firma", style = MaterialTheme.typography.titleSmall)

            SignatureCanvas(
                strokes = state.strokes,
                currentStroke = state.currentStroke,
                onDragStart = { viewModel.startStroke(it) },
                onDrag = { viewModel.continueStroke(it) },
                onDragEnd = { viewModel.endStroke() },
                onSizeChanged = { viewModel.canvasSize = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.undoLastStroke() },
                    enabled = state.strokes.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Deshacer", modifier = Modifier.padding(start = 4.dp))
                }
                OutlinedButton(
                    onClick = { viewModel.clearSignature() },
                    enabled = state.hasSignature,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Limpiar", modifier = Modifier.padding(start = 4.dp))
                }
            }

            Text("Documento PDF", style = MaterialTheme.typography.titleSmall)

            if (state.isLoadingFile) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            OutlinedButton(
                onClick = { pickPdf.launch(arrayOf("application/pdf")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.sourceName.isEmpty()) "Seleccionar PDF" else state.sourceName)
            }

            if (state.pageCount > 0) {
                OutlinedTextField(
                    value = if (state.targetPage == 0 && state.pageCount == 0) "" else (state.targetPage + 1).toString(),
                    onValueChange = { v -> v.toIntOrNull()?.let { viewModel.setTargetPage(it - 1) } },
                    label = { Text("Página (1–${state.pageCount})") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("Posición:", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SignaturePlacement.entries.forEach { placement ->
                        FilterChip(
                            selected = state.placement == placement,
                            onClick = { viewModel.setPlacement(placement) },
                            label = { Text(placement.label) }
                        )
                    }
                }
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
                    enabled = state.sourceFile != null && state.hasSignature,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Aplicar firma")
                }
            }
        }
    }
}

@Composable
private fun SignatureCanvas(
    strokes: List<List<Offset>>,
    currentStroke: List<Offset>,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onSizeChanged: (IntSize) -> Unit,
    modifier: Modifier = Modifier
) {
    val strokeStyle = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    Box(
        modifier = modifier
            .background(Color.White, shape = MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape = MaterialTheme.shapes.medium)
            .onSizeChanged(onSizeChanged)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset -> onDragStart(offset) },
                        onDrag = { change, _ ->
                            change.consume()
                            onDrag(change.position)
                        },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragEnd
                    )
                }
        ) {
            fun drawStroke(points: List<Offset>) {
                if (points.size < 2) return
                val path = Path()
                path.moveTo(points[0].x, points[0].y)
                points.drop(1).forEach { path.lineTo(it.x, it.y) }
                drawPath(path, Color.Black, style = strokeStyle)
            }

            strokes.forEach { drawStroke(it) }
            if (currentStroke.size >= 2) drawStroke(currentStroke)
        }

        if (strokes.isEmpty() && currentStroke.isEmpty()) {
            Text(
                text = "Dibuja aquí",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

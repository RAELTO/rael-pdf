package com.rael.pdfreadereditor.feature.viewer

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rael.pdfreadereditor.core.model.PageAnnotation
import com.rael.pdfreadereditor.core.ui.components.ExportOptionsDialog
import com.rael.pdfreadereditor.core.ui.components.shareFile
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.androidx.compose.koinViewModel
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    documentId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PdfViewerViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lazyListState = rememberLazyListState()
    var hasScrolledToInitial by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<PdfViewerEvent.ReadyToExport?>(null) }

    val zoomState = remember { ZoomState() }
    var isZoomed by remember { mutableStateOf(false) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val canNavigateDocument = !state.isAnnotating || state.activeTool == AnnotationTool.POINTER
    val exportLauncher = rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        uri?.let { viewModel.exportAnnotationsToUri(it) }
    }

    LaunchedEffect(documentId) {
        zoomState.reset()
        isZoomed = false
        viewModel.loadDocument(documentId)
    }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading && !hasScrolledToInitial) {
            hasScrolledToInitial = true
            if (state.initialScrollPage > 0) lazyListState.scrollToItem(state.initialScrollPage)
        }
    }

    LaunchedEffect(lazyListState) {
        snapshotFlow { lazyListState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { viewModel.onPageChanged(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is PdfViewerEvent.ReadyToExport -> pendingExport = event
                is PdfViewerEvent.NavigateToPage -> lazyListState.animateScrollToItem(event.pageIndex)
            }
        }
    }

    pendingExport?.let { export ->
        ExportOptionsDialog(
            suggestedName = export.suggestedName,
            onSave = { exportLauncher.launch(export.suggestedName); pendingExport = null },
            onShare = { shareFile(context, export.outputFile); pendingExport = null },
            onDismiss = { pendingExport = null }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.totalPages > 0)
                            "${state.displayName}  ${state.currentPage + 1}/${state.totalPages}"
                        else state.displayName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    if (!state.isAnnotating) {
                        IconButton(
                            enabled = !state.requiresPassword && state.totalPages > 0,
                            onClick = { viewModel.toggleSearch() }
                        ) {
                            Icon(
                                if (state.isSearchBarVisible) Icons.Outlined.Close else Icons.Filled.Search,
                                contentDescription = if (state.isSearchBarVisible) "Cerrar búsqueda" else "Buscar"
                            )
                        }
                    }
                    IconButton(
                        enabled = !state.requiresPassword,
                        onClick = { viewModel.toggleAnnotationMode() }
                    ) {
                        Icon(
                            if (state.isAnnotating) Icons.Filled.Check else Icons.Outlined.Edit,
                            contentDescription = if (state.isAnnotating) "Salir de anotaciones" else "Anotar"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.requiresPassword -> {
                PasswordRequiredContent(
                    password = state.passwordInput,
                    passwordVisible = state.passwordVisible,
                    isUnlocking = state.isUnlocking,
                    error = state.error,
                    onPasswordChange = viewModel::setPasswordInput,
                    onTogglePasswordVisible = viewModel::togglePasswordVisible,
                    onUnlock = viewModel::unlockDocument,
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize()
                )
            }
            state.error != null -> {
                Box(Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
                }
            }
            else -> {
                Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                    AnimatedVisibility(
                        visible = state.isSearchBarVisible,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        SearchBar(
                            query = state.searchQuery,
                            matchCount = state.searchMatchPages.size,
                            currentIndex = state.currentMatchIndex,
                            isLoading = state.isSearchLoading,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onNext = { viewModel.searchNext() },
                            onPrev = { viewModel.searchPrev() }
                        )
                    }

                    val zoomModifier = if (canNavigateDocument) {
                        Modifier
                            .pointerInput(viewportSize) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var previousCentroid: Offset? = null
                                    var previousDistance: Float? = null

                                    do {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.size >= 2) {
                                            event.changes.forEach { it.consume() }
                                            val centroid = pressed.centroid()
                                            val distance = pressed.averageDistanceTo(centroid)
                                            val oldCentroid = previousCentroid
                                            val oldDistance = previousDistance

                                            if (oldCentroid != null && oldDistance != null && oldDistance > 0f) {
                                                val zoomChange = (distance / oldDistance).coerceIn(0.75f, 1.35f)
                                                val panChange = centroid - oldCentroid
                                                val oldScale = zoomState.scale
                                                val newScale = (oldScale * zoomChange).coerceIn(1f, 5f)
                                                if (newScale <= 1.01f) {
                                                    zoomState.reset()
                                                    isZoomed = false
                                                } else {
                                                    val factor = newScale / oldScale
                                                    val targetOffset = Offset(
                                                        x = centroid.x - (centroid.x - zoomState.offsetX) * factor + panChange.x,
                                                        y = centroid.y - (centroid.y - zoomState.offsetY) * factor + panChange.y
                                                    ).clampedForZoom(newScale, viewportSize)
                                                    zoomState.scale = newScale
                                                    zoomState.offsetX = targetOffset.x
                                                    zoomState.offsetY = targetOffset.y
                                                    isZoomed = true
                                                }
                                            }

                                            previousCentroid = centroid
                                            previousDistance = distance
                                        } else {
                                            previousCentroid = null
                                            previousDistance = null
                                            if (zoomState.scale > 1f && pressed.size == 1) {
                                                val change = pressed.first()
                                                val panChange = change.position - change.previousPosition
                                                val targetOffset = Offset(
                                                    x = zoomState.offsetX + panChange.x,
                                                    y = zoomState.offsetY + panChange.y
                                                ).clampedForZoom(zoomState.scale, viewportSize)
                                                zoomState.offsetX = targetOffset.x
                                                zoomState.offsetY = targetOffset.y
                                                change.consume()
                                            }
                                        }
                                    } while (pressed.any { it.pressed })
                                }
                            }
                    } else Modifier

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color.Black)
                            .onSizeChanged { viewportSize = it }
                            .then(zoomModifier)
                    ) {
                        LazyColumn(
                            state = lazyListState,
                            userScrollEnabled = canNavigateDocument && !isZoomed,
                            modifier = Modifier
                                .fillMaxSize()
                                .let {
                                    if (canNavigateDocument)
                                        it.graphicsLayerZoom { zoomState.transform() }
                                    else it
                                }
                                .background(Color.Black),
                            contentPadding = PaddingValues(vertical = 0.dp, horizontal = 0.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = if (state.totalPages == 1) Arrangement.Center else Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.totalPages) { pageIndex ->
                                PageView(
                                    bitmap = state.renderedPages[pageIndex],
                                    pageNumber = pageIndex + 1,
                                    pageIndex = pageIndex,
                                    isAnnotating = state.isAnnotating && state.activeTool != AnnotationTool.POINTER,
                                    annotations = state.annotations[pageIndex] ?: emptyList(),
                                    activeTool = state.activeTool,
                                    activeColorArgb = state.activeColorArgb,
                                    strokeWidthNorm = state.strokeWidthNorm,
                                    onAnnotationAdded = { viewModel.addAnnotation(pageIndex, it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (state.isAnnotating) {
                        AnnotationToolbar(
                            activeTool = state.activeTool,
                            onToolSelected = { viewModel.setAnnotationTool(it) },
                            activeColorArgb = state.activeColorArgb,
                            onColorSelected = { viewModel.setAnnotationColor(it) },
                            onUndo = { viewModel.undoLastAnnotation(state.currentPage) },
                            onSave = { viewModel.saveAnnotations() },
                            isSaving = state.isSavingAnnotations
                        )
                        state.annotationError?.let { error ->
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordRequiredContent(
    password: String,
    passwordVisible: Boolean,
    isUnlocking: Boolean,
    error: String?,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("PDF protegido", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Introduce la contraseña para abrir y editar este documento.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("Contraseña") },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onTogglePasswordVisible) {
                    Icon(
                        if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = null
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onUnlock,
            enabled = !isUnlocking,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isUnlocking) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text("Abrir PDF")
            }
        }
    }
}

private class ZoomState(
    scale: Float = 1f,
    offsetX: Float = 0f,
    offsetY: Float = 0f
) {
    var scale by mutableFloatStateOf(scale)
    var offsetX by mutableFloatStateOf(offsetX)
    var offsetY by mutableFloatStateOf(offsetY)

    fun reset() {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }

    fun transform(): ZoomTransform = ZoomTransform(scale, offsetX, offsetY)
}

private data class ZoomTransform(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float
)

private fun Modifier.graphicsLayerZoom(
    transformProvider: () -> ZoomTransform
): Modifier =
    this.graphicsLayer {
        val transform = transformProvider()
        scaleX = transform.scale
        scaleY = transform.scale
        translationX = transform.offsetX
        translationY = transform.offsetY
        transformOrigin = TransformOrigin(0f, 0f)
    }

private fun Offset.clampedForZoom(scale: Float, viewportSize: IntSize): Offset {
    if (scale <= 1.01f || viewportSize.width <= 0 || viewportSize.height <= 0) {
        return Offset.Zero
    }
    val maxX = viewportSize.width * (scale - 1f)
    val maxY = viewportSize.height * (scale - 1f) * 1.8f
    return Offset(
        x = x.coerceIn(-maxX, 0f),
        y = y.coerceIn(-maxY, 0f)
    )
}

private fun List<PointerInputChange>.centroid(): Offset {
    var x = 0f
    var y = 0f
    forEach { change ->
        x += change.position.x
        y += change.position.y
    }
    return Offset(x / size, y / size)
}

private fun List<PointerInputChange>.averageDistanceTo(centroid: Offset): Float {
    var distance = 0f
    forEach { change ->
        distance += (change.position - centroid).getDistance()
    }
    return distance / size
}

private fun Int.withAlpha(alpha: Int): Int = android.graphics.Color.argb(
    alpha.coerceIn(0, 255),
    android.graphics.Color.red(this),
    android.graphics.Color.green(this),
    android.graphics.Color.blue(this)
)

@Composable
private fun AnnotationToolbar(
    activeTool: AnnotationTool,
    onToolSelected: (AnnotationTool) -> Unit,
    activeColorArgb: Int,
    onColorSelected: (Int) -> Unit,
    onUndo: () -> Unit,
    onSave: () -> Unit,
    isSaving: Boolean
) {
    val colors = listOf(
        android.graphics.Color.RED to Color.Red,
        android.graphics.Color.BLUE to Color.Blue,
        android.graphics.Color.BLACK to Color.Black,
        android.graphics.Color.GREEN to Color(0xFF2E7D32)
    )

    Surface(tonalElevation = 4.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
                ToolButton(
                    icon = { Icon(Icons.Outlined.TouchApp, null, modifier = Modifier.size(20.dp)) },
                    selected = activeTool == AnnotationTool.POINTER,
                    onClick = { onToolSelected(AnnotationTool.POINTER) }
                )
                ToolButton(
                    icon = { Icon(Icons.Outlined.Create, null, modifier = Modifier.size(20.dp)) },
                    selected = activeTool == AnnotationTool.DRAW,
                    onClick = { onToolSelected(AnnotationTool.DRAW) }
                )
                ToolButton(
                    icon = { Icon(Icons.Outlined.BorderColor, null, modifier = Modifier.size(20.dp)) },
                    selected = activeTool == AnnotationTool.HIGHLIGHT,
                    onClick = { onToolSelected(AnnotationTool.HIGHLIGHT) }
                )
                ToolButton(
                    icon = { Icon(Icons.Outlined.TextFields, null, modifier = Modifier.size(20.dp)) },
                    selected = activeTool == AnnotationTool.TEXT,
                    onClick = { onToolSelected(AnnotationTool.TEXT) }
                )
                Spacer(Modifier.width(8.dp))
                colors.forEach { (argb, compose) ->
                    ColorChip(
                        color = compose,
                        selected = activeColorArgb == argb,
                        onClick = { onColorSelected(argb) }
                    )
                }
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onUndo) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Deshacer", modifier = Modifier.size(20.dp))
                }
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                } else {
                    Button(onClick = onSave, modifier = Modifier.height(36.dp)) {
                        Text("Guardar", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolButton(
    icon: @Composable () -> Unit,
    selected: Boolean,
    onClick: () -> Unit
) {
    if (selected) {
        FilledIconButton(onClick = onClick, modifier = Modifier.size(36.dp)) { icon() }
    } else {
        IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) { icon() }
    }
}

@Composable
private fun ColorChip(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(if (selected) 28.dp else 22.dp)
            .background(color, shape = androidx.compose.foundation.shape.CircleShape)
            .then(
                if (selected) Modifier.background(Color.Transparent, shape = androidx.compose.foundation.shape.CircleShape)
                else Modifier
            )
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
    )
}

@Composable
private fun PageView(
    bitmap: Bitmap?,
    pageNumber: Int,
    pageIndex: Int,
    isAnnotating: Boolean,
    annotations: List<PageAnnotation>,
    activeTool: AnnotationTool,
    activeColorArgb: Int,
    strokeWidthNorm: Float,
    onAnnotationAdded: (PageAnnotation) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    var pageSize by remember { mutableStateOf(IntSize.Zero) }
    var inProgressPoints by remember { mutableStateOf<List<Float>>(emptyList()) }
    var hlStart by remember { mutableStateOf<Offset?>(null) }
    var hlEnd by remember { mutableStateOf<Offset?>(null) }
    var showTextDialog by remember { mutableStateOf(false) }
    var tapPos by remember { mutableStateOf(Offset.Zero) }
    val pageAspectRatio = remember(bitmap) {
        if (bitmap != null && bitmap.height > 0) {
            bitmap.width.toFloat() / bitmap.height.toFloat()
        } else {
            1f / 1.4142f
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(pageAspectRatio)
            .background(Color.White)
            .onSizeChanged { pageSize = it },
        contentAlignment = Alignment.TopCenter
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Página $pageNumber",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFFF5F5F5)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
            }
        }

        if (isAnnotating || annotations.isNotEmpty()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = pageSize.width.toFloat()
                val h = pageSize.height.toFloat()
                if (w <= 0f || h <= 0f) return@Canvas
                annotations.forEach { ann ->
                    when (ann) {
                        is PageAnnotation.Stroke -> {
                            val pts = ann.normalizedPoints
                            if (pts.size >= 4) {
                                val path = Path()
                                path.moveTo(pts[0] * w, pts[1] * h)
                                var k = 2
                                while (k + 1 < pts.size) {
                                    path.lineTo(pts[k] * w, pts[k + 1] * h)
                                    k += 2
                                }
                                drawPath(
                                    path = path,
                                    color = Color(ann.colorArgb),
                                    style = Stroke(
                                        width = ann.strokeWidthNorm * w,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                        is PageAnnotation.HighlightRect -> {
                            drawRect(
                                color = Color(ann.colorArgb).copy(alpha = 0.4f),
                                topLeft = Offset(ann.left * w, ann.top * h),
                                size = Size((ann.right - ann.left) * w, (ann.bottom - ann.top) * h)
                            )
                        }
                        is PageAnnotation.TextLabel -> {
                            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                color = ann.colorArgb
                                textSize = ann.fontSizeNorm * h
                            }
                            drawContext.canvas.nativeCanvas.drawText(ann.text, ann.x * w, ann.y * h, paint)
                        }
                    }
                }

                if (inProgressPoints.size >= 4) {
                    val path = Path()
                    path.moveTo(inProgressPoints[0], inProgressPoints[1])
                    var k = 2
                    while (k + 1 < inProgressPoints.size) {
                        path.lineTo(inProgressPoints[k], inProgressPoints[k + 1])
                        k += 2
                    }
                    drawPath(
                        path = path,
                        color = Color(activeColorArgb),
                        style = Stroke(width = strokeWidthNorm * pageSize.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                if (hlStart != null && hlEnd != null) {
                    drawRect(
                        color = Color(activeColorArgb).copy(alpha = 0.35f),
                        topLeft = Offset(minOf(hlStart!!.x, hlEnd!!.x), minOf(hlStart!!.y, hlEnd!!.y)),
                        size = Size(abs(hlEnd!!.x - hlStart!!.x), abs(hlEnd!!.y - hlStart!!.y))
                    )
                }
            }
        }

        if (isAnnotating) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(activeTool, pageSize, activeColorArgb, strokeWidthNorm) {
                        if (pageSize.width == 0) return@pointerInput
                        when (activeTool) {
                            AnnotationTool.POINTER -> Unit
                            AnnotationTool.DRAW -> detectDragGestures(
                                onDragStart = { offset ->
                                    inProgressPoints = listOf(offset.x, offset.y)
                                },
                                onDrag = { _, delta ->
                                    val last = if (inProgressPoints.size >= 2) {
                                        Offset(
                                            inProgressPoints[inProgressPoints.size - 2],
                                            inProgressPoints.last()
                                        )
                                    } else Offset.Zero
                                    inProgressPoints = inProgressPoints + listOf(
                                        last.x + delta.x,
                                        last.y + delta.y
                                    )
                                },
                                onDragEnd = {
                                    if (inProgressPoints.size >= 4) {
                                        val w = pageSize.width.toFloat()
                                        val h = pageSize.height.toFloat()
                                        val normalized = inProgressPoints.mapIndexed { idx, v ->
                                            if (idx % 2 == 0) (v / w).coerceIn(0f, 1f)
                                            else (v / h).coerceIn(0f, 1f)
                                        }
                                        onAnnotationAdded(
                                            PageAnnotation.Stroke(normalized, activeColorArgb, strokeWidthNorm)
                                        )
                                    }
                                    inProgressPoints = emptyList()
                                },
                                onDragCancel = { inProgressPoints = emptyList() }
                            )
                            AnnotationTool.HIGHLIGHT -> detectDragGestures(
                                onDragStart = { offset -> hlStart = offset; hlEnd = offset },
                                onDrag = { _, delta ->
                                    hlEnd = hlEnd?.let { Offset(it.x + delta.x, it.y + delta.y) }
                                },
                                onDragEnd = {
                                    val s = hlStart; val e = hlEnd
                                    if (s != null && e != null && pageSize.width > 0) {
                                        val w = pageSize.width.toFloat()
                                        val h = pageSize.height.toFloat()
                                        onAnnotationAdded(
                                            PageAnnotation.HighlightRect(
                                                left = (minOf(s.x, e.x) / w).coerceIn(0f, 1f),
                                                top = (minOf(s.y, e.y) / h).coerceIn(0f, 1f),
                                                right = (maxOf(s.x, e.x) / w).coerceIn(0f, 1f),
                                                bottom = (maxOf(s.y, e.y) / h).coerceIn(0f, 1f),
                                                colorArgb = activeColorArgb.withAlpha(100)
                                            )
                                        )
                                    }
                                    hlStart = null; hlEnd = null
                                },
                                onDragCancel = { hlStart = null; hlEnd = null }
                            )
                            AnnotationTool.TEXT -> detectTapGestures(
                                onTap = { offset ->
                                    tapPos = offset
                                    showTextDialog = true
                                }
                            )
                        }
                    }
            )

            if (showTextDialog) {
                TextAnnotationDialog(
                    onConfirm = { text ->
                        if (text.isNotBlank() && pageSize.width > 0) {
                            onAnnotationAdded(
                                PageAnnotation.TextLabel(
                                    text = text,
                                    x = (tapPos.x / pageSize.width).coerceIn(0f, 1f),
                                    y = (tapPos.y / pageSize.height).coerceIn(0f, 1f),
                                    colorArgb = activeColorArgb,
                                    fontSizeNorm = 0.05f
                                )
                            )
                        }
                        showTextDialog = false
                    },
                    onDismiss = { showTextDialog = false }
                )
            }
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    matchCount: Int,
    currentIndex: Int,
    isLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit
) {
    Surface(tonalElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Buscar en el documento…", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodySmall
            )
            when {
                isLoading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                query.isNotBlank() -> Text(
                    text = if (matchCount == 0) "0" else "${currentIndex + 1}/$matchCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onPrev, enabled = matchCount > 1, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Anterior", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onNext, enabled = matchCount > 1, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Siguiente", modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun TextAnnotationDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir texto") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Texto") },
                singleLine = true
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(text) }) { Text("Añadir") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

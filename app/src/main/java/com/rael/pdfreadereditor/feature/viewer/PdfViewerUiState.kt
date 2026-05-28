package com.rael.pdfreadereditor.feature.viewer

import android.graphics.Bitmap
import com.rael.pdfreadereditor.core.model.PageAnnotation

data class PdfViewerUiState(
    val displayName: String = "",
    val totalPages: Int = 0,
    val currentPage: Int = 0,
    val initialScrollPage: Int = 0,
    val renderedPages: Map<Int, Bitmap> = emptyMap(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val isAnnotating: Boolean = false,
    val activeTool: AnnotationTool = AnnotationTool.POINTER,
    val activeColorArgb: Int = android.graphics.Color.RED,
    val strokeWidthNorm: Float = 0.005f,
    val annotations: Map<Int, List<PageAnnotation>> = emptyMap(),
    val isSavingAnnotations: Boolean = false,
    val annotationError: String? = null,
    val requiresPassword: Boolean = false,
    val passwordInput: String = "",
    val passwordVisible: Boolean = false,
    val isUnlocking: Boolean = false,
    val isSearchBarVisible: Boolean = false,
    val searchQuery: String = "",
    val searchMatchPages: List<Int> = emptyList(),
    val currentMatchIndex: Int = -1,
    val isSearchLoading: Boolean = false
)

package com.rael.pdfreadereditor.feature.organize

import android.graphics.Bitmap
import java.io.File

data class OrganizePagesUiState(
    val sourceFile: File? = null,
    val displayName: String = "",
    val pages: List<PageItem> = emptyList(),
    val isLoadingFile: Boolean = false,
    val isProcessing: Boolean = false,
    val outputFile: File? = null,
    val error: String? = null
)

data class PageItem(
    val originalIndex: Int,
    val currentRotation: Int = 0,
    val isSelected: Boolean = false,
    val thumbnail: Bitmap? = null
)

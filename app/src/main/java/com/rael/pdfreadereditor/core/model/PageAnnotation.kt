package com.rael.pdfreadereditor.core.model

sealed class PageAnnotation {
    data class Stroke(
        val normalizedPoints: List<Float>,   // x1,y1,x2,y2... in 0..1 page space
        val colorArgb: Int,
        val strokeWidthNorm: Float           // fraction of page width
    ) : PageAnnotation()

    data class HighlightRect(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val colorArgb: Int
    ) : PageAnnotation()

    data class TextLabel(
        val text: String,
        val x: Float,
        val y: Float,
        val colorArgb: Int,
        val fontSizeNorm: Float              // fraction of page height
    ) : PageAnnotation()
}

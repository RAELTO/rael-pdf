package com.rael.pdfreadereditor.core.model

enum class CompressQuality(val label: String, val description: String) {
    LOW("Reducción máxima", "Imágenes a baja resolución, archivo mucho más pequeño"),
    MEDIUM("Calidad media", "Balance entre tamaño y calidad"),
    HIGH("Alta calidad", "Calidad alta, reducción moderada")
}

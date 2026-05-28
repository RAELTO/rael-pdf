package com.rael.pdfreadereditor.navigation

object AppRoute {
    const val LIBRARY = "library"
    const val TOOLS = "tools"
    const val VIEWER = "viewer/{documentId}"
    const val MERGE = "merge"
    const val ORGANIZE = "organize"
    const val SPLIT = "split"
    const val WATERMARK = "watermark"
    const val PAGE_NUMBER = "page_number"
    const val PROTECT = "protect"
    const val EXTRACT_TEXT = "extract_text"
    const val PDF_TO_IMAGE = "pdf_to_image"
    const val IMAGE_TO_PDF = "image_to_pdf"
    const val COMPRESS = "compress"
    const val SIGNATURE = "signature"
    const val HISTORY = "history"
    const val SETTINGS = "settings"

    fun viewer(documentId: String) = "viewer/$documentId"
}

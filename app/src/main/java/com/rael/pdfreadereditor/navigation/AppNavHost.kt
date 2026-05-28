package com.rael.pdfreadereditor.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rael.pdfreadereditor.feature.compress.CompressPdfScreen
import com.rael.pdfreadereditor.feature.history.JobHistoryScreen
import com.rael.pdfreadereditor.feature.settings.SettingsScreen
import com.rael.pdfreadereditor.feature.signature.SignatureScreen
import com.rael.pdfreadereditor.feature.extracttext.ExtractTextScreen
import com.rael.pdfreadereditor.feature.imagetopdf.ImageToPdfScreen
import com.rael.pdfreadereditor.feature.library.LibraryScreen
import com.rael.pdfreadereditor.feature.merge.MergePdfScreen
import com.rael.pdfreadereditor.feature.organize.OrganizePagesScreen
import com.rael.pdfreadereditor.feature.pagenumber.PageNumberScreen
import com.rael.pdfreadereditor.feature.pdftoimage.PdfToImageScreen
import com.rael.pdfreadereditor.feature.protect.ProtectPdfScreen
import com.rael.pdfreadereditor.feature.split.SplitPdfScreen
import com.rael.pdfreadereditor.feature.tools.ToolsScreen
import com.rael.pdfreadereditor.feature.viewer.PdfViewerScreen
import com.rael.pdfreadereditor.feature.watermark.WatermarkScreen

@Composable
fun AppNavHost(
    externalPdfUri: Uri? = null,
    onExternalPdfHandled: () -> Unit = {},
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    LaunchedEffect(externalPdfUri) {
        if (externalPdfUri != null) {
            navController.navigate(AppRoute.LIBRARY) {
                launchSingleTop = true
                popUpTo(AppRoute.LIBRARY)
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppRoute.LIBRARY,
        modifier = modifier
    ) {
        composable(AppRoute.LIBRARY) {
            LibraryScreen(
                externalPdfUri = externalPdfUri,
                onExternalPdfHandled = onExternalPdfHandled,
                onOpenDocument = { docId -> navController.navigate(AppRoute.viewer(docId)) },
                onNavigateToTools = { navController.navigate(AppRoute.TOOLS) { launchSingleTop = true } },
                onNavigateToSettings = { navController.navigate(AppRoute.SETTINGS) }
            )
        }

        composable(AppRoute.TOOLS) {
            ToolsScreen(
                onNavigateToLibrary = { navController.popBackStack() },
                onMerge = { navController.navigate(AppRoute.MERGE) },
                onOrganize = { navController.navigate(AppRoute.ORGANIZE) },
                onSplit = { navController.navigate(AppRoute.SPLIT) },
                onWatermark = { navController.navigate(AppRoute.WATERMARK) },
                onPageNumber = { navController.navigate(AppRoute.PAGE_NUMBER) },
                onProtect = { navController.navigate(AppRoute.PROTECT) },
                onExtractText = { navController.navigate(AppRoute.EXTRACT_TEXT) },
                onPdfToImage = { navController.navigate(AppRoute.PDF_TO_IMAGE) },
                onImageToPdf = { navController.navigate(AppRoute.IMAGE_TO_PDF) },
                onCompress = { navController.navigate(AppRoute.COMPRESS) },
                onSignature = { navController.navigate(AppRoute.SIGNATURE) },
                onHistory = { navController.navigate(AppRoute.HISTORY) }
            )
        }

        composable(AppRoute.VIEWER) { backStackEntry ->
            val documentId = backStackEntry.arguments?.getString("documentId") ?: return@composable
            PdfViewerScreen(
                documentId = documentId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoute.MERGE) {
            MergePdfScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.ORGANIZE) {
            OrganizePagesScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.SPLIT) {
            SplitPdfScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.WATERMARK) {
            WatermarkScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.PAGE_NUMBER) {
            PageNumberScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.PROTECT) {
            ProtectPdfScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.EXTRACT_TEXT) {
            ExtractTextScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.PDF_TO_IMAGE) {
            PdfToImageScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.IMAGE_TO_PDF) {
            ImageToPdfScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.COMPRESS) {
            CompressPdfScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.SIGNATURE) {
            SignatureScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.HISTORY) {
            JobHistoryScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoute.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}

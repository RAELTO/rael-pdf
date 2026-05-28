package com.rael.pdfreadereditor.di

import androidx.room.Room
import com.rael.pdfreadereditor.core.files.AppFileStore
import com.rael.pdfreadereditor.core.pdf.PdfThumbnailRenderer
import com.rael.pdfreadereditor.core.pdf.PdfTransformEngine
import com.rael.pdfreadereditor.data.database.AppDatabase
import com.rael.pdfreadereditor.data.documents.RecentDocumentRepository
import com.rael.pdfreadereditor.data.jobs.PdfJobRepository
import com.rael.pdfreadereditor.feature.compress.CompressPdfViewModel
import com.rael.pdfreadereditor.core.preferences.AppPreferences
import com.rael.pdfreadereditor.feature.history.JobHistoryViewModel
import com.rael.pdfreadereditor.feature.settings.SettingsViewModel
import com.rael.pdfreadereditor.feature.signature.SignatureViewModel
import com.rael.pdfreadereditor.feature.extracttext.ExtractTextViewModel
import com.rael.pdfreadereditor.feature.imagetopdf.ImageToPdfViewModel
import com.rael.pdfreadereditor.feature.library.LibraryViewModel
import com.rael.pdfreadereditor.feature.merge.MergePdfViewModel
import com.rael.pdfreadereditor.feature.organize.OrganizePagesViewModel
import com.rael.pdfreadereditor.feature.pagenumber.PageNumberViewModel
import com.rael.pdfreadereditor.feature.pdftoimage.PdfToImageViewModel
import com.rael.pdfreadereditor.feature.protect.ProtectPdfViewModel
import com.rael.pdfreadereditor.feature.split.SplitPdfViewModel
import com.rael.pdfreadereditor.feature.viewer.PdfViewerViewModel
import com.rael.pdfreadereditor.feature.watermark.WatermarkViewModel
import com.rael.pdfreadereditor.pdf.android.AndroidPdfCreationEngine
import com.rael.pdfreadereditor.pdf.android.AndroidPdfEditEngine
import com.rael.pdfreadereditor.pdf.pdfbox.PdfBoxTransformEngine
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single {
        Room.databaseBuilder(get(), AppDatabase::class.java, "pdf_reader.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
    single { get<AppDatabase>().recentDocumentDao() }
    single { get<AppDatabase>().pdfJobDao() }
    single { RecentDocumentRepository(get()) }
    single { PdfJobRepository(get()) }
    single { AppFileStore(get()) }
    single { AppPreferences(get()) }
    single<PdfTransformEngine> { PdfBoxTransformEngine() }
    single { PdfThumbnailRenderer() }
    single { AndroidPdfEditEngine() }
    single { AndroidPdfCreationEngine(get<android.app.Application>().contentResolver) }

    viewModel { LibraryViewModel(get(), get()) }
    viewModel { MergePdfViewModel(get(), get(), get()) }
    viewModel { OrganizePagesViewModel(get(), get(), get(), get()) }
    viewModel { SplitPdfViewModel(get(), get(), get()) }
    viewModel { PdfViewerViewModel(get(), get(), get(), get(), get()) }
    viewModel { WatermarkViewModel(get(), get(), get()) }
    viewModel { PageNumberViewModel(get(), get(), get()) }
    viewModel { ProtectPdfViewModel(get(), get(), get()) }
    viewModel { ExtractTextViewModel(get(), get()) }
    viewModel { PdfToImageViewModel(get(), get(), get(), get()) }
    viewModel { ImageToPdfViewModel(get(), get(), get()) }
    viewModel { CompressPdfViewModel(get(), get(), get()) }
    viewModel { SignatureViewModel(get(), get(), get()) }
    viewModel { JobHistoryViewModel(get()) }
    viewModel { SettingsViewModel(get()) }
}

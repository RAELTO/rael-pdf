package com.rael.pdfreadereditor.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rael.pdfreadereditor.data.database.dao.PdfJobDao
import com.rael.pdfreadereditor.data.database.dao.RecentDocumentDao
import com.rael.pdfreadereditor.data.database.entity.PdfJobEntity
import com.rael.pdfreadereditor.data.database.entity.RecentDocumentEntity

@Database(
    entities = [RecentDocumentEntity::class, PdfJobEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recentDocumentDao(): RecentDocumentDao
    abstract fun pdfJobDao(): PdfJobDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE recent_documents ADD COLUMN lastPageIndex INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS pdf_jobs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        jobType TEXT NOT NULL,
                        inputName TEXT NOT NULL,
                        outputName TEXT NOT NULL,
                        timestampMs INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        errorMessage TEXT
                    )"""
                )
            }
        }
    }
}

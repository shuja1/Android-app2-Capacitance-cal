package com.example.ui.excel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File

object ExcelFileHelper {

    fun queryDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "imported_file.xlsx"
    }

    fun writeXlsxToUri(context: Context, uri: Uri, sheets: List<ExcelSheet>): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            SpreadsheetEngine.writeXlsx(sheets, out)
        } ?: throw IllegalStateException("Unable to open output stream for selected file.")
    }

    fun readSpreadsheetFromUri(context: Context, uri: Uri): Result<ParsedSpreadsheet> = runCatching {
        val name = queryDisplayName(context, uri)
        context.contentResolver.openInputStream(uri)?.use { input ->
            SpreadsheetEngine.readSpreadsheet(input, fileName = name)
        } ?: throw IllegalStateException("Unable to read selected file.")
    }

    fun shareXlsxFile(context: Context, baseFileName: String, sheets: List<ExcelSheet>): Result<Unit> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = baseFileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "voltlab_export" }
        val fileName = if (safeName.endsWith(".xlsx", ignoreCase = true)) safeName else "$safeName.xlsx"
        val outFile = File(exportDir, fileName)
        outFile.outputStream().use { out ->
            SpreadsheetEngine.writeXlsx(sheets, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = SpreadsheetEngine.mimeTypeXlsx()
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Elemensys VoltLab Cal — Excel Export")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Excel file (.xlsx)"))
    }

    val openSpreadsheetMimeTypes = arrayOf(
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.ms-excel",
        "text/csv",
        "text/comma-separated-values",
        "text/tab-separated-values",
        "text/plain",
        "*/*",
    )
}

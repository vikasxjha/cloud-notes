package com.vikas.cloudnotes.utils

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class ExportUtils {
    companion object {
        private const val TAG = "ExportUtils"

        suspend fun exportNoteToPdf(
            context: Context,
            title: String,
            content: String
        ): Result<Unit> = withContext(Dispatchers.IO) {
            AppLogger.logMethodEntry(TAG, "exportNoteToPdf",
                "titleLength" to title.length,
                "contentLength" to content.length
            )

            try {
                AppLogger.logFile(TAG, "Starting PDF export", "title='${title.take(20)}'")

                val pdfDocument = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
                val page = pdfDocument.startPage(pageInfo)

                AppLogger.d(TAG, "PDF page created: ${pageInfo.pageWidth}x${pageInfo.pageHeight}")

                val canvas = page.canvas
                val paint = android.graphics.Paint().apply {
                    textSize = 16f
                    color = android.graphics.Color.BLACK
                }

                val titlePaint = android.graphics.Paint().apply {
                    textSize = 20f
                    color = android.graphics.Color.BLACK
                    isFakeBoldText = true
                }

                // Draw title
                val displayTitle = title.ifBlank { "Untitled Note" }
                canvas.drawText(displayTitle, 50f, 50f, titlePaint)
                AppLogger.d(TAG, "PDF title drawn: '$displayTitle'")

                // Draw content (simple text rendering)
                val lines = content.split("\n")
                var yPosition = 100f
                val lineHeight = 20f
                var drawnLines = 0

                AppLogger.d(TAG, "Drawing content: ${lines.size} lines")

                for (line in lines) {
                    if (yPosition > pageInfo.pageHeight - 50) {
                        AppLogger.w(TAG, "Content overflow detected at line ${drawnLines + 1}")
                        break // Prevent overflow
                    }
                    canvas.drawText(line, 50f, yPosition, paint)
                    yPosition += lineHeight
                    drawnLines++
                }

                AppLogger.d(TAG, "Content drawn: $drawnLines/${ lines.size} lines")

                pdfDocument.finishPage(page)

                // Save PDF to app's cache directory
                val fileName = "${title.ifBlank { "note" }}_${System.currentTimeMillis()}.pdf"
                val file = File(context.cacheDir, fileName)

                AppLogger.logFile(TAG, "Saving PDF", "fileName=$fileName, path=${file.absolutePath}")

                FileOutputStream(file).use { outputStream ->
                    pdfDocument.writeTo(outputStream)
                }

                pdfDocument.close()
                AppLogger.logFile(TAG, "PDF document closed", "fileSize=${file.length()} bytes")

                // Share the PDF
                shareFile(context, file, "application/pdf")

                AppLogger.logFile(TAG, "PDF export completed successfully", "fileName=$fileName")
                AppLogger.logMethodExit(TAG, "exportNoteToPdf", "Success")
                Result.success(Unit)
            } catch (e: IOException) {
                AppLogger.e(TAG, "IOException during PDF export", e)
                Result.failure(e)
            } catch (e: Exception) {
                AppLogger.e(TAG, "Unexpected error during PDF export", e)
                Result.failure(e)
            }
        }

        suspend fun exportNoteToText(
            context: Context,
            title: String,
            content: String
        ): Result<Unit> = withContext(Dispatchers.IO) {
            AppLogger.logMethodEntry(TAG, "exportNoteToText",
                "titleLength" to title.length,
                "contentLength" to content.length
            )

            try {
                AppLogger.logFile(TAG, "Starting text export", "title='${title.take(20)}'")

                val fileName = "${title.ifBlank { "note" }}_${System.currentTimeMillis()}.txt"
                val file = File(context.cacheDir, fileName)

                val fullContent = if (title.isNotBlank()) {
                    "$title\n\n$content"
                } else {
                    content
                }

                AppLogger.d(TAG, "Prepared text content: ${fullContent.length} characters")
                AppLogger.logFile(TAG, "Writing text file", "fileName=$fileName, path=${file.absolutePath}")

                file.writeText(fullContent)

                AppLogger.logFile(TAG, "Text file written", "fileSize=${file.length()} bytes")

                // Share the text file
                shareFile(context, file, "text/plain")

                AppLogger.logFile(TAG, "Text export completed successfully", "fileName=$fileName")
                AppLogger.logMethodExit(TAG, "exportNoteToText", "Success")
                Result.success(Unit)
            } catch (e: IOException) {
                AppLogger.e(TAG, "IOException during text export", e)
                Result.failure(e)
            } catch (e: Exception) {
                AppLogger.e(TAG, "Unexpected error during text export", e)
                Result.failure(e)
            }
        }

        private fun shareFile(context: Context, file: File, mimeType: String) {
            AppLogger.logMethodEntry(TAG, "shareFile",
                "fileName" to file.name,
                "mimeType" to mimeType,
                "fileSize" to file.length()
            )

            try {
                val uri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                AppLogger.logFile(TAG, "FileProvider URI created", "uri=$uri")

                val shareIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                AppLogger.logFile(TAG, "Share intent prepared", "action=${shareIntent.action}, type=${shareIntent.type}")

                context.startActivity(Intent.createChooser(shareIntent, "Export Note"))

                AppLogger.logFile(TAG, "Share intent launched", "fileName=${file.name}")
                AppLogger.logMethodExit(TAG, "shareFile", "Success")
            } catch (e: Exception) {
                AppLogger.e(TAG, "Error sharing file: ${file.name}", e)
                throw e
            }
        }
    }
}

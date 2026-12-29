package com.legal.aichatbot.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.legal.aichatbot.data.remote.GeminiDataSource
import com.legal.aichatbot.domain.model.DocumentAnalysisResult
import com.legal.aichatbot.utils.NetworkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class DocumentRepository(
    private val context: Context,
    private val geminiDataSource: GeminiDataSource
) {

    fun getFileDisplayName(uri: Uri): String {
        var name = "Selected Document"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    name = cursor.getString(idx) ?: name
                }
            }
        }
        return name
    }

    suspend fun analyzeDocumentUri(
        uri: Uri,
        language: String,
        jurisdiction: String
    ): NetworkResult<DocumentAnalysisResult> {
        val fileName = getFileDisplayName(uri)
        val mimeType = context.contentResolver.getType(uri).orEmpty()

        val extraction = withContext(Dispatchers.IO) {
            try {
                when {
                    mimeType.startsWith("text/") || fileName.endsWith(".txt", ignoreCase = true) -> {
                        val text = readPlainText(uri)
                        if (text.isBlank()) {
                            Pair<String?, List<Bitmap>>(null, emptyList())
                        } else {
                            Pair(text, emptyList())
                        }
                    }
                    mimeType == "application/pdf" || fileName.endsWith(".pdf", ignoreCase = true) -> {
                        val pages = renderPdfPages(uri, maxPages = 4)
                        Pair(null, pages)
                    }
                    mimeType.startsWith("image/") -> {
                        val bmp = decodeScaledBitmap(uri)
                        Pair(null, listOfNotNull(bmp))
                    }
                    else -> {
                        // Attempt plain text fallback
                        val text = readPlainText(uri)
                        Pair(text.ifBlank { null }, emptyList())
                    }
                }
            } catch (e: Exception) {
                return@withContext null
            }
        }

        if (extraction == null || (extraction.first.isNullOrBlank() && extraction.second.isEmpty())) {
            return NetworkResult.Error("Unable to read this file. Please choose a valid PDF, image, or .txt document.")
        }

        return geminiDataSource.analyzeDocument(
            fileName = fileName,
            extractedText = extraction.first,
            bitmaps = extraction.second,
            language = language,
            jurisdiction = jurisdiction
        )
    }

    suspend fun generateTemplateDocument(
        templateTitle: String,
        fields: Map<String, String>,
        language: String,
        jurisdiction: String
    ): NetworkResult<String> {
        return geminiDataSource.generateLegalDocument(
            templateTitle = templateTitle,
            fields = fields,
            language = language,
            jurisdiction = jurisdiction
        )
    }

    private fun readPlainText(uri: Uri): String {
        val sb = StringBuilder()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream)).use { reader ->
                var line = reader.readLine()
                while (line != null && sb.length < 25000) {
                    sb.append(line).append('\n')
                    line = reader.readLine()
                }
            }
        }
        return sb.toString().trim()
    }

    private fun decodeScaledBitmap(uri: Uri, maxDim: Int = 1400): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        var sampleSize = 1
        while (options.outWidth / sampleSize > maxDim || options.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    }

    private fun renderPdfPages(uri: Uri, maxPages: Int = 4): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = minOf(renderer.pageCount, maxPages)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val targetWidth = 1080
                        val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                        val targetHeight = (page.height * scale).toInt().coerceIn(200, 1800)
                        val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        canvas.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        return bitmaps
    }
}

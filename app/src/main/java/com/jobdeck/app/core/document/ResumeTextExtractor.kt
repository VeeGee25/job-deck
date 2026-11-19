package com.jobdeck.app.core.document

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.core.graphics.createBitmap
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

interface ResumeTextExtractor {
    suspend fun extract(uri: Uri, mimeType: String): String
}

@Singleton
class MlKitResumeTextExtractor @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ResumeTextExtractor {
    override suspend fun extract(uri: Uri, mimeType: String): String = withContext(Dispatchers.IO) {
        when {
            mimeType == "application/pdf" -> extractPdf(uri)
            mimeType.startsWith("image/") -> recognize(InputImage.fromFilePath(context, uri))
            mimeType.startsWith("text/") -> context.contentResolver.openInputStream(uri)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            else -> error("Choose a PDF, image, or plain-text résumé.")
        }.trim().ifEmpty { error("No readable text was found in this document.") }
    }

    private suspend fun extractPdf(uri: Uri): String {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("Unable to open this PDF.")
        return PdfRenderer(descriptor).use { renderer ->
            buildString {
                for (index in 0 until renderer.pageCount.coerceAtMost(MAX_PDF_PAGES)) {
                    renderer.openPage(index).use { page ->
                        val width = (page.width * RENDER_SCALE).coerceAtMost(MAX_RENDER_WIDTH)
                        val height = (width.toFloat() / page.width * page.height).toInt()
                        val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        try {
                            bitmap.eraseColor(android.graphics.Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val text = recognize(InputImage.fromBitmap(bitmap, 0))
                            if (text.isNotBlank()) {
                                if (isNotEmpty()) append("\n\n")
                                append(text)
                            }
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
            }
        }
    }

    private suspend fun recognize(image: InputImage): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            recognizer.process(image).await().text
        } finally {
            recognizer.close()
        }
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result -> if (continuation.isActive) continuation.resume(result) }
        addOnFailureListener { error -> if (continuation.isActive) continuation.resumeWithException(error) }
        addOnCanceledListener { continuation.cancel() }
    }

    private companion object {
        const val MAX_PDF_PAGES = 20
        const val RENDER_SCALE = 2
        const val MAX_RENDER_WIDTH = 2400
    }
}

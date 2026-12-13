package com.gamepulse.data.ocr

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * On-device Latin OCR with the bundled ML Kit model.
 * The selected image is read locally and never uploaded or persisted.
 */
class MlKitOcrEngine(context: Context) : OcrEngine {
    private val appContext = context.applicationContext
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override suspend fun recognize(uri: Uri): OcrResult {
        val image = try {
            InputImage.fromFilePath(appContext, uri)
        } catch (e: Exception) {
            return OcrResult.Failure(e.message ?: "Gambar tidak bisa dibaca.")
        }
        return try {
            OcrResult.Success(recognizer.process(image).await().text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            OcrResult.Failure(e.message ?: "OCR gagal memproses gambar.")
        }
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { value ->
        if (continuation.isActive) continuation.resume(value)
    }
    addOnFailureListener { error ->
        if (continuation.isActive) continuation.resumeWithException(error)
    }
}

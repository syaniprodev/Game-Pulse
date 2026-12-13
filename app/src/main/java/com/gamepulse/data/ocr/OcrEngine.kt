package com.gamepulse.data.ocr

import android.net.Uri

sealed interface OcrResult {
    data class Success(val text: String) : OcrResult
    data class Failure(val message: String) : OcrResult
}

interface OcrEngine {
    suspend fun recognize(uri: Uri): OcrResult
}

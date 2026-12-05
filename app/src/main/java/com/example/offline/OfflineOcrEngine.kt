package com.example.offline

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

private const val TAG = "OfflineOcrEngine"

class OfflineOcrEngine {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    /**
     * Runs bundled Google ML Kit on-device text recognition on a photo URI completely offline.
     */
    suspend fun extractText(context: Context, imageUri: Uri): Result<String> {
        return try {
            val image = InputImage.fromFilePath(context, imageUri)
            val result = recognizer.process(image).await()
            val text = result.text.trim()
            if (text.isBlank()) {
                Result.failure(IllegalStateException("Không nhận diện được chữ hoặc công thức rõ nét trong ảnh."))
            } else {
                Result.success(text)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Offline OCR failed", e)
            Result.failure(e)
        }
    }
}

package com.vikas.cloudnotes.data.repository

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

class OcrRepository {

    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun extractTextFromImage(bitmap: Bitmap): Result<String> {
        return try {
            println("OcrRepository: Creating InputImage from bitmap ${bitmap.width}x${bitmap.height}")
            val inputImage = InputImage.fromBitmap(bitmap, 0)

            println("OcrRepository: Starting ML Kit text recognition...")
            val visionText = textRecognizer.process(inputImage).await()
            val extractedText = visionText.text

            println("OcrRepository: Extracted text: '$extractedText'")

            if (extractedText.isNotBlank()) {
                Result.success(extractedText)
            } else {
                println("OcrRepository: No text found in image")
                Result.failure(Exception("No text found in the image. Try taking a clearer photo with better lighting."))
            }
        } catch (e: Exception) {
            println("OcrRepository: Error during OCR processing: ${e.message}")
            e.printStackTrace()
            Result.failure(e)
        }
    }

    fun cleanup() {
        textRecognizer.close()
    }
}

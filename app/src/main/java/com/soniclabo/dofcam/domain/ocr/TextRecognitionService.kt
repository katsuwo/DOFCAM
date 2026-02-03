package com.soniclabo.dofcam.domain.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import kotlinx.coroutines.tasks.await

/**
 * OCR result with position information for each text element.
 */
data class OcrResult(
    val fullText: String,
    val elements: List<OcrElement>,
    val imageWidth: Int,
    val imageHeight: Int
)

data class OcrElement(
    val text: String,
    val boundingBox: Rect?,
    val relativeX: Float,  // X position as percentage of image width (0.0 = left, 1.0 = right)
    val relativeY: Float   // Y position as percentage of image height (0.0 = top, 1.0 = bottom)
)

class TextRecognitionService {

    private val recognizer = TextRecognition.getClient(
        JapaneseTextRecognizerOptions.Builder().build()
    )

    suspend fun recognizeFromBitmap(bitmap: Bitmap): String {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = recognizer.process(image).await()
        return result.text
    }

    /**
     * Recognize text with position information.
     * Returns structured data including relative X/Y positions for price detection.
     */
    suspend fun recognizeWithPosition(bitmap: Bitmap): OcrResult {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = recognizer.process(image).await()
        val imageWidth = bitmap.width.toFloat()
        val imageHeight = bitmap.height.toFloat()

        val elements = mutableListOf<OcrElement>()

        for (block in result.textBlocks) {
            for (line in block.lines) {
                val box = line.boundingBox
                val relativeX = if (box != null && imageWidth > 0) {
                    box.left / imageWidth  // Use left edge for X position
                } else {
                    0.5f
                }
                val relativeY = if (box != null && imageHeight > 0) {
                    box.centerY() / imageHeight
                } else {
                    0.5f
                }
                elements.add(
                    OcrElement(
                        text = line.text,
                        boundingBox = box,
                        relativeX = relativeX,
                        relativeY = relativeY
                    )
                )
            }
        }

        return OcrResult(
            fullText = result.text,
            elements = elements,
            imageWidth = bitmap.width,
            imageHeight = bitmap.height
        )
    }
}

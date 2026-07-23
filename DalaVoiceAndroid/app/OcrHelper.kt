package com.Dalavoice.app

import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream

data class TextBlock(
    val text: String,
    val boundingBox: Rect?,
)

object OcrHelper {

    val sourceLanguages = listOf(
        Pair("en", "English"),
        Pair("ja", "Japanese"),
        Pair("ko", "Korean"),
        Pair("zh", "Chinese"),
        Pair("auto", "Auto"),
    )

    var selectedSourceLang = "en"

    fun recognizeText(
        bitmap: Bitmap,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        recognizeBlocks(
            bitmap = bitmap,
            onSuccess = { blocks ->
                val text = blocks.joinToString("\n") { it.text }
                if (text.isNotEmpty()) onSuccess(text)
                else onSuccess("Текст не найден на экране")
            },
            onError = onError
        )
    }

    fun recognizeBlocks(
        bitmap: Bitmap,
        onSuccess: (List<TextBlock>) -> Unit,
        onError: (String) -> Unit,
    ) {
        val image = InputImage.fromBitmap(bitmap, 0)

        val recognizer = when (selectedSourceLang) {
            "ja" -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
            "ko" -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
            "zh" -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
            else -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }

        recognizer.process(image)
            .addOnSuccessListener { result ->
                val blocks = mutableListOf<TextBlock>()
                for (block in result.textBlocks) {
                    val text = block.text.trim()
                    if (text.isNotEmpty()) {
                        blocks.add(TextBlock(
                            text = text,
                            boundingBox = block.boundingBox,
                        ))
                    }
                }
                Log.d("OcrHelper", "Найдено блоков: ${blocks.size}")
                if (blocks.isNotEmpty()) onSuccess(blocks)
                else onSuccess(emptyList())
            }
            .addOnFailureListener { e ->
                Log.e("OcrHelper", "Ошибка: ${e.message}")
                onError("Ошибка OCR: ${e.message}")
            }
    }

    fun bitmapToBytes(bitmap: Bitmap): ByteArray {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
        return stream.toByteArray()
    }
}
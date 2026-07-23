package com.Dalavoice.app

import android.graphics.Bitmap
import android.util.Log
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

object ServerHelper {

    const val SERVER_URL = "https://heartfelt-rejoicing-production-db53.up.railway.app"

    // Проверить что сервер доступен
    fun checkHealth(onSuccess: () -> Unit, onError: (String) -> Unit) {
        Thread {
            try {
                val url = URL("$SERVER_URL/health")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    Log.d("ServerHelper", "Сервер доступен")
                    onSuccess()
                } else {
                    onError("Сервер недоступен: $responseCode")
                }
                connection.disconnect()
            } catch (e: Exception) {
                Log.e("ServerHelper", "Ошибка: ${e.message}")
                onError(e.message ?: "Нет соединения")
            }
        }.start()
    }

    // Отправить скриншот на сервер для детекции бабблов
    fun detectBubbles(
        bitmap: Bitmap,
        onSuccess: (List<BubbleRegion>) -> Unit,
        onError: (String) -> Unit,
    ) {
        Thread {
            try {
                val url = URL("$SERVER_URL/detect-bubbles")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val boundary = "boundary_${System.currentTimeMillis()}"
                connection.setRequestProperty(
                    "Content-Type",
                    "multipart/form-data; boundary=$boundary"
                )

                // Конвертируем bitmap в байты
                val imageBytes = bitmapToBytes(bitmap)

                // Формируем multipart запрос
                val outputStream = connection.outputStream
                val writer = outputStream.bufferedWriter()

                writer.write("--$boundary\r\n")
                writer.write("Content-Disposition: form-data; name=\"file\"; filename=\"screenshot.jpg\"\r\n")
                writer.write("Content-Type: image/jpeg\r\n\r\n")
                writer.flush()
                outputStream.write(imageBytes)
                outputStream.flush()
                writer.write("\r\n--$boundary--\r\n")
                writer.flush()

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val response = connection.inputStream.bufferedReader().readText()
                    val json = JSONObject(response)
                    val bubblesArray = json.getJSONArray("bubbles")

                    val bubbles = mutableListOf<BubbleRegion>()
                    for (i in 0 until bubblesArray.length()) {
                        val bubble = bubblesArray.getJSONObject(i)
                        bubbles.add(BubbleRegion(
                            x1 = bubble.getInt("x1"),
                            y1 = bubble.getInt("y1"),
                            x2 = bubble.getInt("x2"),
                            y2 = bubble.getInt("y2"),
                            confidence = bubble.getDouble("confidence").toFloat(),
                        ))
                    }

                    Log.d("ServerHelper", "Найдено бабблов: ${bubbles.size}")
                    onSuccess(bubbles)
                } else {
                    onError("Ошибка сервера: $responseCode")
                }
                connection.disconnect()

            } catch (e: Exception) {
                Log.e("ServerHelper", "Ошибка detectBubbles: ${e.message}")
                onError(e.message ?: "Ошибка")
            }
        }.start()
    }

    private fun bitmapToBytes(bitmap: Bitmap): ByteArray {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        return stream.toByteArray()
    }
}

// Координаты одного баббла
data class BubbleRegion(
    val x1: Int,
    val y1: Int,
    val x2: Int,
    val y2: Int,
    val confidence: Float,
) {
    val width get() = x2 - x1
    val height get() = y2 - y1

    // Вырезать баббл из bitmap
    fun cropFrom(bitmap: Bitmap): Bitmap {
        val left = x1.coerceIn(0, bitmap.width)
        val top = y1.coerceIn(0, bitmap.height)
        val width = width.coerceIn(1, bitmap.width - left)
        val height = height.coerceIn(1, bitmap.height - top)
        return Bitmap.createBitmap(bitmap, left, top, width, height)
    }
}
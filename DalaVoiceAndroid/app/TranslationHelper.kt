package com.Dalavoice.app

import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object TranslationHelper {

    private const val DEFAULT_API_KEY = "YOUR_API_KEY_HERE"
    private const val API_URL = "YOUR_API_URL_HERE"
    private var currentApiKey = DEFAULT_API_KEY
    var targetLanguage = "RU"

    fun updateApiKey(newKey: String) {
        currentApiKey = if (newKey.isBlank()) DEFAULT_API_KEY else newKey
    }

    // Проверяем реальный ли язык (локально на телефоне)
    private fun isRealLanguage(text: String): Boolean {
        if (text.trim().length < 2) return false

        val cleaned = text.filter { !it.isWhitespace() }
        val total = cleaned.length
        if (total == 0) return false

        var realChars = 0
        for (char in cleaned) {
            if (char in '\u0020'..'\u007E' || // ASCII латиница
                char in '\u0400'..'\u04FF' || // Кириллица
                char in '\u3040'..'\u309F' || // Хирагана
                char in '\u30A0'..'\u30FF' || // Катакана
                char in '\u4E00'..'\u9FFF' || // CJK китайский/японский
                char in '\uAC00'..'\uD7AF' || // Корейский
                char in '\u0600'..'\u06FF' || // Арабский
                char in '\u0E00'..'\u0E7F'    // Тайский
            ) {
                realChars++
            }
        }

        val ratio = realChars.toFloat() / total
        Log.d("TranslationHelper", "Язык: ratio=$ratio text=${text.take(30)}")

        // Минимум 40% реальных символов
        return ratio >= 0.4f
    }

    fun translate(
        text: String,
        targetLang: String = targetLanguage,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        // Фильтр придуманных языков
        if (!isRealLanguage(text)) {
            Log.d("TranslationHelper", "Придуманный язык — пропускаем: ${text.take(30)}")
            onError("Придуманный язык")
            return
        }

        Thread {
            try {
                val url = URL(API_URL)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Authorization", "DeepL-Auth-Key $currentApiKey")
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val body = "text=${URLEncoder.encode(text, "UTF-8")}&target_lang=$targetLang"
                val writer = OutputStreamWriter(connection.outputStream)
                writer.write(body)
                writer.flush()
                writer.close()

                // Считаем символы для статистики
                addCharUsage(text.length)

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val reader = BufferedReader(InputStreamReader(connection.inputStream))
                    val response = reader.readText()
                    reader.close()

                    val textStart = response.indexOf("\"text\":\"") + 8
                    val textEnd = response.indexOf("\"", textStart)
                    val translated = response.substring(textStart, textEnd)
                        .replace("\\n", "\n")

                    Log.d("TranslationHelper", "Переведено: $translated")
                    onSuccess(translated)
                } else {
                    onError("Ошибка сервера: $responseCode")
                }
                connection.disconnect()

            } catch (e: Exception) {
                Log.e("TranslationHelper", "Ошибка: ${e.message}")
                onError("Ошибка: ${e.message}")
            }
        }.start()
    }

    // Отправляем статистику символов на сервер
    private fun addCharUsage(chars: Int) {
        Thread {
            try {
                val url = URL("${ServerHelper.SERVER_URL}/track-chars")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                val body = "{\"chars\": $chars}"
                connection.outputStream.write(body.toByteArray())
                connection.outputStream.flush()
                connection.responseCode
                connection.disconnect()
            } catch (e: Exception) {
                Log.e("TranslationHelper", "Ошибка статистики: ${e.message}")
            }
        }.start()
    }
}
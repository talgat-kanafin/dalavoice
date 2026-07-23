package com.Dalavoice.app

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

object ElevenLabsHelper {

    private const val API_KEY = "YOUR_API_KEY_HERE"
    private const val BASE_URL = "YOUR_BASE_URL_HERE"

    // Голоса для русского интерфейса
    private val russianVoices = listOf(
        Triple("VOICE_ID", "Мужской низкий \uD83D\uDD12", "👨"),
        Triple("VOICE_ID", "Мужской стандартный", "🧑"),
        Triple("VOICE_ID", "Женский \uD83D\uDD12", "👩"),
    )

    // Голоса для английского интерфейса
    private val englishVoices = listOf(
        Triple("VOICE_ID", "Male Voice", "👨"),
        Triple("VOICE_ID", "Cartoon Boy \uD83D\uDD12", "🧒"),
        Triple("VOICE_ID", "Dark Voice \uD83D\uDD12", "⚫️"),
        Triple("VOICE_ID", "Female Voice", "👩"),
        Triple("VOICE_ID", "Cartoon Girl \uD83D\uDD12", "👧"),
        Triple("VOICE_ID", "Red Voice \uD83D\uDD12", "🔴"),
    )

    // Текущий список голосов зависит от языка интерфейса
    val voices get() = if (AppStrings.isEnglish) englishVoices else russianVoices

    // Настройки эмоциональности для каждого типа контента
    object VoiceSettings {
        // Обычный диалог — баланс между естественностью и эмоциями
        val DIALOG = JSONObject().apply {
            put("stability", 0.35)
            put("similarity_boost", 0.75)
            put("style", 0.65)
            put("use_speaker_boost", true)
        }

        // Экшн/битва — высокая эмоциональность
        val ACTION = JSONObject().apply {
            put("stability", 0.2)
            put("similarity_boost", 0.8)
            put("style", 0.9)
            put("use_speaker_boost", true)
        }

        // Спокойная сцена — мягкий голос
        val CALM = JSONObject().apply {
            put("stability", 0.6)
            put("similarity_boost", 0.7)
            put("style", 0.3)
            put("use_speaker_boost", false)
        }
    }

    var selectedVoiceIndex = 0
    private val currentVoiceId get() = voices[selectedVoiceIndex].first

    private var mediaPlayer: MediaPlayer? = null
    var isReady = false

    fun init() {
        isReady = true
        Log.d("ElevenLabs", "Инициализирован, голос: ${voices[selectedVoiceIndex].second}")
    }

    // Определяем тип контента по тексту
    private fun detectContentType(text: String): JSONObject {
        val upper = text.uppercase()
        val exclamations = text.count { it == '!' }
        val hasActionWords = listOf(
            "ATTACK", "KILL", "FIGHT", "DESTROY", "POWER",
            "АТАКА", "УДАР", "СИЛА", "БОЙ", "СМЕРТЬ",
            "!!!", "!!"
        ).any { upper.contains(it) }

        return when {
            exclamations >= 2 || hasActionWords -> VoiceSettings.ACTION
            text.length < 20 && !text.contains("!") -> VoiceSettings.CALM
            else -> VoiceSettings.DIALOG
        }
    }

    fun speakAndThen(
        context: Context,
        text: String,
        onDone: () -> Unit,
        onError: (String) -> Unit = {},
    ) {
        if (!isReady) {
            onError("ElevenLabs не инициализирован")
            return
        }

        val voiceSettings = detectContentType(text)

        Thread {
            try {
                val url = URL("$BASE_URL/text-to-speech/$currentVoiceId")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("xi-api-key", API_KEY.trim())
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Accept", "audio/mpeg")
                connection.doOutput = true
                connection.doInput = true
                connection.connectTimeout = 15000
                connection.readTimeout = 15000

                val cleanText = text
                    .replace("\"", "'")
                    .replace("\n", " ")
                    .replace("\r", " ")
                    .trim()

                val jsonBody = JSONObject().apply {
                    put("text", cleanText)
                    put("model_id", "eleven_turbo_v2_5")
                    put("language_code", "ru")
                    put("voice_settings", voiceSettings)
                }

                Log.d("ElevenLabs", "Тип контента: ${
                    when(voiceSettings) {
                        VoiceSettings.ACTION -> "ACTION"
                        VoiceSettings.CALM -> "CALM"
                        else -> "DIALOG"
                    }
                }, текст: ${cleanText.take(50)}")

                connection.outputStream.use {
                    it.write(jsonBody.toString().toByteArray(Charsets.UTF_8))
                }

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val tempFile = File(context.cacheDir, "el_audio_${System.currentTimeMillis()}.mp3")
                    connection.inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    Log.d("ElevenLabs", "Аудио получено: ${tempFile.length()} байт")

                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        playAudio(tempFile, onDone)
                    }
                } else {
                    val errorBody = connection.errorStream?.bufferedReader()?.readText() ?: ""
                    Log.e("ElevenLabs", "Ошибка $responseCode: $errorBody")
                    onError("Ошибка API: $responseCode")
                    onDone()
                }
                connection.disconnect()

            } catch (e: Exception) {
                Log.e("ElevenLabs", "Исключение: ${e.message}")
                onError(e.message ?: "Ошибка")
                onDone()
            }
        }.start()
    }

    private fun playAudio(file: File, onDone: () -> Unit) {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    onDone()
                    it.release()
                    mediaPlayer = null
                    file.delete()
                }
                start()
            }
            Log.d("ElevenLabs", "Воспроизведение начато")
        } catch (e: Exception) {
            Log.e("ElevenLabs", "Ошибка воспроизведения: ${e.message}")
            onDone()
        }
    }

    fun stop() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
    }

    fun shutdown() {
        stop()
        isReady = false
    }
}
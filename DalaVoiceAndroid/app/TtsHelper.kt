package com.Dalavoice.app

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

object TtsHelper {

    private var tts: TextToSpeech? = null
    private var isReady = false

    fun init(context: Context, onReady: () -> Unit) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale("ru", "RU"))
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    tts?.setLanguage(Locale.ENGLISH)
                }
                isReady = true
                onReady()
                Log.d("TtsHelper", "TTS готов")
            }
        }
    }

    // Озвучить текст (без колбэка)
    fun speak(text: String) {
        if (!isReady) return
        tts?.stop()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mv_utterance")
    }

    // Озвучить текст и вызвать колбэк когда закончит
    fun speakAndThen(text: String, onDone: () -> Unit) {
        if (!isReady) {
            onDone()
            return
        }

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                if (utteranceId == "mv_continuous") {
                    onDone()
                }
            }
            override fun onError(utteranceId: String?) {
                onDone()
            }
        })

        tts?.stop()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mv_continuous")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        isReady = false
    }
}
package com.Dalavoice.app

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.util.Log

object SoundHelper {

    fun playPageDone() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
            Handler(Looper.getMainLooper()).postDelayed({
                toneGen.release()
            }, 500)
            Log.d("SoundHelper", "Звук завершения страницы")
        } catch (e: Exception) {
            Log.e("SoundHelper", "Ошибка: ${e.message}")
        }
    }

    fun playWaiting() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 50)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
            Handler(Looper.getMainLooper()).postDelayed({
                toneGen.release()
            }, 300)
            Log.d("SoundHelper", "Звук ожидания")
        } catch (e: Exception) {
            Log.e("SoundHelper", "Ошибка: ${e.message}")
        }
    }
}
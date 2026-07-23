package com.Dalavoice.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log

class ScreenCaptureService : Service() {

    companion object {
        const val CHANNEL_ID = "screen_capture_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "START_CAPTURE"
        const val ACTION_STOP = "STOP_CAPTURE"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "data"


        var lastScreenshot: Bitmap? = null
        var captureRegion: android.graphics.Rect? = null
    }

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startForeground(NOTIFICATION_ID, buildNotification())

                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, -1)
                val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_DATA)
                }

                Log.d("DalaVoice", "resultCode=$resultCode, data=$data")

                if (data != null) {
                    mainHandler.postDelayed({
                        startCapture(resultCode, data)
                    }, 500)
                } else {
                    Log.e("DalaVoice", "Нет данных для захвата")
                    stopSelf()
                }
            }
            ACTION_STOP -> {
                stopCapture()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, data: Intent) {
        try {
            val metrics = resources.displayMetrics
            val screenWidth = metrics.widthPixels
            val screenHeight = metrics.heightPixels
            val density = metrics.densityDpi

            val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE)
                    as MediaProjectionManager
            mediaProjection = projectionManager.getMediaProjection(resultCode, data)

            // Android 14+ требует регистрации callback перед использованием
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                mediaProjection?.registerCallback(object : MediaProjection.Callback() {
                    override fun onStop() {
                        Log.d("ScreenCapture", "MediaProjection остановлен системой")
                        stopCapture()
                    }
                }, mainHandler)
            }

            imageReader = ImageReader.newInstance(
                screenWidth, screenHeight,
                PixelFormat.RGBA_8888, 2
            )

            virtualDisplay = mediaProjection?.createVirtualDisplay(
                "DalaVoiceCapture",
                screenWidth, screenHeight, density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null, null
            )

            imageReader?.setOnImageAvailableListener({ reader ->
                val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                try {
                    val planes = image.planes
                    val buffer = planes[0].buffer
                    val pixelStride = planes[0].pixelStride
                    val rowStride = planes[0].rowStride
                    val rowPadding = rowStride - pixelStride * screenWidth

                    val fullBitmap = Bitmap.createBitmap(
                        screenWidth + rowPadding / pixelStride,
                        screenHeight,
                        Bitmap.Config.ARGB_8888
                    )
                    fullBitmap.copyPixelsFromBuffer(buffer)

                    val region = captureRegion
                    lastScreenshot = if (region != null) {
                        val left = region.left.coerceIn(0, fullBitmap.width)
                        val top = region.top.coerceIn(0, fullBitmap.height)
                        val width = (region.right - region.left).coerceIn(1, fullBitmap.width - left)
                        val height = (region.bottom - region.top).coerceIn(1, fullBitmap.height - top)
                        Bitmap.createBitmap(fullBitmap, left, top, width, height)
                    } else {
                        fullBitmap
                    }

                    Log.d("DalaVoice", "Скриншот: ${lastScreenshot?.width}x${lastScreenshot?.height}")

                } finally {
                    image.close()
                }
            }, mainHandler)

            Log.d("DalaVoice", "Захват запущен успешно")

        } catch (e: Exception) {
            Log.e("DalaVoice", "Ошибка захвата: ${e.message}")
            stopSelf()
        }
    }

    private fun stopCapture() {
        virtualDisplay?.release()
        imageReader?.close()
        mediaProjection?.stop()
        virtualDisplay = null
        imageReader = null
        mediaProjection = null
        lastScreenshot = null

        // Останавливаем оверлей тоже
        OverlayService.isRunning = false
        OverlayService.loadingView = null
        Log.d("DalaVoice", "Захват остановлен")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        stopCapture()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Screen Capture",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Active during voiceover"
        }
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification =
        android.app.Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("DalaVoice")
            .setContentText("Screen capture active")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()
}
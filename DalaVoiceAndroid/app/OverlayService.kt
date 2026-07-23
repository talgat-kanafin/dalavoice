package com.Dalavoice.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import java.security.MessageDigest

class OverlayService : Service() {

    companion object {
        const val CHANNEL_ID = "overlay_channel"
        const val NOTIFICATION_ID = 1002
        const val ACTION_START = "START_OVERLAY"
        const val ACTION_STOP = "STOP_OVERLAY"
        var isRunning = false
        var loadingView: LottieAnimationView? = null

        fun setLoading(loading: Boolean) {
            loadingView?.post {
                if (loading) {
                    loadingView?.resumeAnimation()
                    loadingView?.alpha = 1.0f
                } else {
                    loadingView?.pauseAnimation()
                    loadingView?.alpha = 0.3f
                }
            }
        }
    }

    private var windowManager: WindowManager? = null
    private var overlayLayout: LinearLayout? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val cycleDelay = 500L
    private var lastPageHash: String? = null
    private var samePageCount = 0
    private var highlightView: View? = null
    private var statusBarHeight: Int = 0

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        statusBarHeight = resources.getDimensionPixelSize(
            resources.getIdentifier("status_bar_height", "dimen", "android")
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                if (android.os.Build.VERSION.SDK_INT >= 34) {
                    startForeground(
                        NOTIFICATION_ID, buildNotification(),
                        android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, buildNotification())
                }
                TtsHelper.init(this) { Log.d("Overlay", "TTS готов") }
                ElevenLabsHelper.init()
                val prefs = getSharedPreferences("bubblevoice_prefs", MODE_PRIVATE)
                OcrHelper.selectedSourceLang = prefs.getString("source_lang", "en") ?: "en"
                TranslationHelper.targetLanguage = prefs.getString("target_lang", "RU") ?: "RU"
                ElevenLabsHelper.selectedVoiceIndex = prefs.getInt("voice_index", 0)
                showOverlayButtons()
            }
            ACTION_STOP -> {
                isRunning = false
                loadingView = null
                removeHighlight()
                removeOverlayButtons()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun showToast(message: String) {
        mainHandler.post {
            overlayLayout?.background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.argb(220, 30, 30, 30))
                cornerRadius = 32f
            }
            Handler(Looper.getMainLooper()).postDelayed({
                overlayLayout?.background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.argb(210, 15, 20, 30))
                    cornerRadius = 32f
                }
            }, 1000)
            try {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.d("Overlay", "Toast: $message")
            }
        }
    }

    // ── Подсветка баббла ────────────────────────────────

    private fun showHighlight(bubble: BubbleRegion) {
        mainHandler.post {
            try {
                removeHighlightInternal()
                val region = ScreenCaptureService.captureRegion
                val offsetX = region?.left ?: 0
                val offsetY = (region?.top ?: 0) - statusBarHeight
                val screenX = offsetX + bubble.x1
                val screenY = offsetY + bubble.y1
                val width = bubble.width
                val height = bubble.height

                val view = object : View(this) {
                    val borderPaint = Paint().apply {
                        color = Color.argb(220, 255, 210, 0)
                        style = Paint.Style.STROKE
                        strokeWidth = 7f
                        isAntiAlias = true
                    }
                    val fillPaint = Paint().apply {
                        color = Color.argb(35, 255, 210, 0)
                        style = Paint.Style.FILL
                    }

                    override fun onDraw(canvas: Canvas) {
                        super.onDraw(canvas)
                        val r = RectF(6f, 6f, width.toFloat() - 6f, height.toFloat() - 6f)
                        canvas.drawRoundRect(r, 18f, 18f, fillPaint)
                        canvas.drawRoundRect(r, 18f, 18f, borderPaint)
                    }
                }

                val params = WindowManager.LayoutParams(
                    width + 12, height + 12,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = screenX - 6
                    y = screenY - 6
                }

                windowManager?.addView(view, params)
                highlightView = view
                Log.d("Overlay", "Подсветка: x=$screenX y=$screenY w=$width h=$height")
            } catch (e: Exception) {
                Log.e("Overlay", "Ошибка подсветки: ${e.message}")
            }
        }
    }

    private fun removeHighlightInternal() {
        highlightView?.let {
            try { windowManager?.removeView(it) } catch (e: Exception) {}
            highlightView = null
        }
    }

    private fun removeHighlight() {
        mainHandler.post { removeHighlightInternal() }
    }

    // ── Кнопки оверлея ─────────────────────────────────

    private fun makeIconButton(iconType: String, red: Int, green: Int, blue: Int): FrameLayout {
        val normalColor = Color.argb(255, red, green, blue)
        val pressedColor = Color.argb(255,
            (red * 0.7).toInt(), (green * 0.7).toInt(), (blue * 0.7).toInt()
        )

        val container = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(96, 96).apply {
                setMargins(8, 8, 8, 8)
            }
        }

        val bg = View(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(normalColor)
                cornerRadius = 28f
            }
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val iconView = object : View(this) {
            val paint = Paint().apply {
                color = Color.WHITE
                style = Paint.Style.FILL
                isAntiAlias = true
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val w = width.toFloat()
                val h = height.toFloat()
                val cx = w / 2f
                val cy = h / 2f
                val s = minOf(w, h) * 0.28f

                when (iconType) {
                    "camera" -> {
                        val body = RectF(cx - s * 1.3f, cy - s * 0.8f, cx + s * 1.3f, cy + s * 0.9f)
                        canvas.drawRoundRect(body, 12f, 12f, paint)
                        val bump = RectF(cx - s * 0.5f, cy - s * 1.2f, cx + s * 0.5f, cy - s * 0.8f)
                        canvas.drawRoundRect(bump, 6f, 6f, paint)
                        paint.color = normalColor
                        canvas.drawCircle(cx, cy + s * 0.05f, s * 0.6f, paint)
                        paint.color = Color.WHITE
                        canvas.drawCircle(cx, cy + s * 0.05f, s * 0.35f, paint)
                    }
                    "play" -> {
                        val path = android.graphics.Path().apply {
                            moveTo(cx - s * 0.7f, cy - s * 1.1f)
                            lineTo(cx + s * 1.1f, cy)
                            lineTo(cx - s * 0.7f, cy + s * 1.1f)
                            close()
                        }
                        canvas.drawPath(path, paint)
                    }
                    "stop" -> {
                        val rect = RectF(cx - s * 0.9f, cy - s * 0.9f, cx + s * 0.9f, cy + s * 0.9f)
                        canvas.drawRoundRect(rect, 8f, 8f, paint)
                    }
                }
            }
        }.apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        container.addView(bg)
        container.addView(iconView)

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    bg.background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(pressedColor); cornerRadius = 28f
                    }
                    container.scaleX = 0.88f; container.scaleY = 0.88f
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    bg.background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(normalColor); cornerRadius = 28f
                    }
                    container.scaleX = 1.0f; container.scaleY = 1.0f
                    if (event.action == MotionEvent.ACTION_UP) container.performClick()
                }
            }
            true
        }

        return container
    }

    private fun showOverlayButtons() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        overlayLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.argb(210, 15, 20, 30))
                cornerRadius = 32f
            }
            setPadding(16, 20, 16, 20)
            elevation = 16f
        }

        val loadingIndicator = LottieAnimationView(this).apply {
            setAnimation("loading.json")
            repeatCount = LottieDrawable.INFINITE
            layoutParams = LinearLayout.LayoutParams(96, 96).apply {
                setMargins(8, 6, 8, 6)
                gravity = Gravity.CENTER_HORIZONTAL
            }
            pauseAnimation()
            alpha = 0.3f
        }
        loadingView = loadingIndicator

        val btnRegion = makeIconButton("camera", 33, 150, 243)
        btnRegion.setOnClickListener {
            showToast(if (AppStrings.isEnglish) "Draw area with finger" else "Нарисуй область пальцем")
            showRegionSelector()
        }

        val btnStart = makeIconButton("play", 76, 175, 80)
        btnStart.setOnClickListener {
            if (ScreenCaptureService.captureRegion == null) {
                showToast(if (AppStrings.isEnglish) "Select area first" else "Сначала выбери область")
                return@setOnClickListener
            }
            if (ScreenCaptureService.lastScreenshot == null) {
                showToast(if (AppStrings.isEnglish) "Capture not active" else "Захват не активен")
                return@setOnClickListener
            }
            if (!isRunning) {
                isRunning = true
                lastPageHash = null
                samePageCount = 0
                showToast(if (AppStrings.isEnglish) "Voiceover started!" else "Озвучка запущена!")
                startContinuousCapture()
            } else {
                showToast(if (AppStrings.isEnglish) "Already running" else "Уже работает")
            }
        }

        val btnStop = makeIconButton("stop", 211, 47, 47)
        btnStop.setOnClickListener {
            isRunning = false
            TtsHelper.stop()
            ElevenLabsHelper.stop()
            lastPageHash = null
            samePageCount = 0
            setLoading(false)
            removeHighlight()
            showToast(if (AppStrings.isEnglish) "Stopped" else "Остановлено")
        }

        overlayLayout?.addView(loadingIndicator)
        overlayLayout?.addView(btnRegion)
        overlayLayout?.addView(btnStart)
        overlayLayout?.addView(btnStop)

        val params = WindowManager.LayoutParams(
            120, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 12; y = 280
        }

        windowManager?.addView(overlayLayout, params)
    }

    // ── Выбор области ───────────────────────────────────

    private fun showRegionSelector() {
        val metrics = resources.displayMetrics
        val screenWidth = metrics.widthPixels.toFloat()
        val screenHeight = metrics.heightPixels.toFloat()

        var startX = 0f
        var startY = screenHeight * 0.08f
        var endX = screenWidth
        var endY = screenHeight * 0.92f

        val selectorLayout = FrameLayout(this)

        val background = View(this).apply {
            setBackgroundColor(Color.argb(100, 0, 0, 0))
        }
        selectorLayout.addView(background, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
        ))

        val drawView = object : View(this) {
            val borderPaint = Paint().apply {
                color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 4f
            }
            val fillPaint = Paint().apply {
                color = Color.argb(40, 255, 255, 255); style = Paint.Style.FILL
            }
            val cornerPaint = Paint().apply {
                color = Color.WHITE; style = Paint.Style.STROKE
                strokeWidth = 8f; strokeCap = Paint.Cap.ROUND
            }
            val rect = RectF()

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                if (rect.width() > 0) {
                    canvas.drawRect(rect, fillPaint)
                    canvas.drawRect(rect, borderPaint)
                    val cl = 40f
                    val l = rect.left; val t = rect.top
                    val r = rect.right; val b = rect.bottom
                    canvas.drawLine(l, t, l + cl, t, cornerPaint)
                    canvas.drawLine(l, t, l, t + cl, cornerPaint)
                    canvas.drawLine(r, t, r - cl, t, cornerPaint)
                    canvas.drawLine(r, t, r, t + cl, cornerPaint)
                    canvas.drawLine(l, b, l + cl, b, cornerPaint)
                    canvas.drawLine(l, b, l, b - cl, cornerPaint)
                    canvas.drawLine(r, b, r - cl, b, cornerPaint)
                    canvas.drawLine(r, b, r, b - cl, cornerPaint)
                }
            }
        }
        selectorLayout.addView(drawView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
        ))

        // Инициализируем рамку по умолчанию
        drawView.post {
            drawView.rect.set(startX, startY, endX, endY)
            drawView.invalidate()
        }

        val btnDone = Button(this).apply {
            text = if (AppStrings.isEnglish) "✓ Done" else "✓ Готово"
            setBackgroundColor(Color.argb(230, 76, 175, 80))
            setTextColor(Color.WHITE); textSize = 16f
        }
        selectorLayout.addView(btnDone, FrameLayout.LayoutParams(300, 120).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            bottomMargin = 80
        })

        val btnCancel = Button(this).apply {
            text = if (AppStrings.isEnglish) "✕ Cancel" else "✕ Отмена"
            setBackgroundColor(Color.argb(230, 211, 47, 47))
            setTextColor(Color.WHITE); textSize = 16f
        }
        selectorLayout.addView(btnCancel, FrameLayout.LayoutParams(300, 120).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            bottomMargin = 210
        })

        val selectorParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        )

        windowManager?.addView(selectorLayout, selectorParams)

        // Кастомная подсказка — TextView поверх экрана
        val hintView = TextView(this).apply {
            text = if (AppStrings.isEnglish)
                "Tap 'Done' to capture full screen\nor draw an area with your finger"
            else
                "Нажми 'Готово' для захвата всего экрана\nили проведи пальцем для выбора области"
            setTextColor(Color.WHITE)
            textSize = 16f
            gravity = Gravity.CENTER
            setShadowLayer(8f, 0f, 0f, Color.BLACK)
            alpha = 0.95f
        }

        val hintParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
            y = -200 // немного выше центра
        }

        windowManager?.addView(hintView, hintParams)

        fun removeHint() {
            try { windowManager?.removeView(hintView) } catch (e: Exception) {}
        }

        drawView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    removeHint()
                    startX = event.rawX; startY = event.rawY
                    endX = startX; endY = startY
                }
                MotionEvent.ACTION_MOVE -> {
                    endX = event.rawX; endY = event.rawY
                    drawView.rect.set(
                        minOf(startX, endX), minOf(startY, endY),
                        maxOf(startX, endX), maxOf(startY, endY)
                    )
                    drawView.invalidate()
                }
                MotionEvent.ACTION_UP -> {
                    endX = event.rawX; endY = event.rawY
                }
            }
            true
        }

        btnDone.setOnClickListener {
            removeHint()
            if (startX != endX && startY != endY) {
                ScreenCaptureService.captureRegion = android.graphics.Rect(
                    minOf(startX, endX).toInt(), minOf(startY, endY).toInt(),
                    maxOf(startX, endX).toInt(), maxOf(startY, endY).toInt()
                )
            } else {
                // Зона по умолчанию
                ScreenCaptureService.captureRegion = android.graphics.Rect(
                    0, (screenHeight * 0.08f).toInt(),
                    screenWidth.toInt(), (screenHeight * 0.92f).toInt()
                )
            }
            showToast(if (AppStrings.isEnglish) "Area selected!" else "Область выбрана!")
            windowManager?.removeView(selectorLayout)
        }

        btnCancel.setOnClickListener {
            removeHint()
            windowManager?.removeView(selectorLayout)
        }
    }

    // ── Основной пайплайн ───────────────────────────────

    private fun bitmapHash(bitmap: Bitmap): String {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val bytes = pixels.flatMap {
            listOf(
                (it shr 16 and 0xFF).toByte(),
                (it shr 8 and 0xFF).toByte(),
                (it and 0xFF).toByte()
            )
        }.toByteArray()
        return MessageDigest.getInstance("MD5")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    private fun startContinuousCapture() {
        if (!isRunning) return

        val bmp = ScreenCaptureService.lastScreenshot
        if (bmp == null) {
            mainHandler.postDelayed({ startContinuousCapture() }, cycleDelay)
            return
        }

        val currentHash = bitmapHash(bmp)

        if (currentHash == lastPageHash) {
            samePageCount++
            when (samePageCount) {
                1 -> {
                    SoundHelper.playPageDone()
                    showToast(if (AppStrings.isEnglish) "Page complete — waiting..." else "Страница готова — ждём...")
                    mainHandler.postDelayed({ startContinuousCapture() }, 3000)
                }
                2 -> {
                    SoundHelper.playWaiting()
                    mainHandler.postDelayed({ startContinuousCapture() }, 3000)
                }
                else -> {
                    samePageCount = 0
                    readPage(bmp)
                }
            }
            return
        }

        lastPageHash = currentHash
        samePageCount = 0
        readPage(bmp)
    }

    private fun readPage(bmp: Bitmap) {
        setLoading(true)
        ServerHelper.detectBubbles(
            bitmap = bmp,
            onSuccess = { bubbles ->
                if (!isRunning) return@detectBubbles
                if (bubbles.isEmpty()) {
                    setLoading(false)
                    mainHandler.postDelayed({ startContinuousCapture() }, cycleDelay)
                    return@detectBubbles
                }
                processBubbles(bmp, bubbles.take(5), 0)
            },
            onError = { error ->
                Log.e("Overlay", "Ошибка сервера: $error")
                OcrHelper.recognizeText(
                    bitmap = bmp,
                    onSuccess = { text ->
                        if (!isRunning) return@recognizeText
                        if (text.isBlank()) {
                            setLoading(false)
                            mainHandler.postDelayed({ startContinuousCapture() }, cycleDelay)
                            return@recognizeText
                        }
                        translateAndSpeak(text) {
                            if (isRunning) {
                                setLoading(false)
                                SoundHelper.playPageDone()
                                mainHandler.postDelayed({ startContinuousCapture() }, cycleDelay)
                            }
                        }
                    },
                    onError = {
                        setLoading(false)
                        if (isRunning) mainHandler.postDelayed({ startContinuousCapture() }, cycleDelay)
                    }
                )
            }
        )
    }

    private fun processBubbles(bmp: Bitmap, bubbles: List<BubbleRegion>, index: Int) {
        if (!isRunning) return

        if (index >= bubbles.size) {
            setLoading(false)
            removeHighlight()
            SoundHelper.playPageDone()
            mainHandler.postDelayed({ startContinuousCapture() }, cycleDelay)
            return
        }

        val bubble = bubbles[index]

        if (bubble.width < 50 || bubble.height < 50) {
            processBubbles(bmp, bubbles, index + 1)
            return
        }

        showHighlight(bubble)

        val croppedBitmap = bubble.cropFrom(bmp)

        OcrHelper.recognizeText(
            bitmap = croppedBitmap,
            onSuccess = { text ->
                if (!isRunning) { removeHighlight(); return@recognizeText }
                if (text.isBlank() || text == "Текст не найден на экране") {
                    removeHighlight()
                    processBubbles(bmp, bubbles, index + 1)
                    return@recognizeText
                }
                setLoading(false)
                translateAndSpeak(text) {
                    removeHighlight()
                    processBubbles(bmp, bubbles, index + 1)
                }
            },
            onError = {
                removeHighlight()
                processBubbles(bmp, bubbles, index + 1)
            }
        )
    }

    private fun translateAndSpeak(text: String, onDone: () -> Unit) {
        TranslationHelper.translate(
            text = text,
            onSuccess = { translated ->
                if (!isRunning) return@translate
                mainHandler.post {
                    ElevenLabsHelper.speakAndThen(
                        context = this,
                        text = translated,
                        onDone = onDone,
                        onError = { TtsHelper.speakAndThen(translated, onDone) }
                    )
                }
            },
            onError = { if (isRunning) mainHandler.post { onDone() } }
        )
    }

    private fun removeOverlayButtons() {
        loadingView = null
        overlayLayout?.let {
            try { windowManager?.removeView(it) } catch (e: Exception) {}
            overlayLayout = null
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        ElevenLabsHelper.shutdown()
        removeHighlight()
        removeOverlayButtons()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "DalaVoice Overlay",
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = "Floating control buttons" }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification =
        android.app.Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("DalaVoice")
            .setContentText(if (AppStrings.isEnglish) "Tap ▶ to start voiceover" else "Нажми ▶ чтобы начать озвучку")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()
}
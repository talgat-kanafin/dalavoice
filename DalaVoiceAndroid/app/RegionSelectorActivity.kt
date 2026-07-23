package com.Dalavoice.app

import android.app.Activity
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.ViewGroup

class RegionSelectorActivity : Activity() {

    companion object {
        const val EXTRA_LEFT = "left"
        const val EXTRA_TOP = "top"
        const val EXTRA_RIGHT = "right"
        const val EXTRA_BOTTOM = "bottom"
    }

    private var startX = 0f
    private var startY = 0f
    private var endX = 0f
    private var endY = 0f
    private var isDrawing = false
    private lateinit var overlayView: SelectionOverlayView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Делаем Activity полупрозрачной
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.statusBarColor = Color.TRANSPARENT

        val container = FrameLayout(this)

        // Полупрозрачный фон
        val background = View(this).apply {
            setBackgroundColor(Color.argb(120, 0, 0, 0))
        }
        container.addView(background, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        ))

        // Вид для рисования рамки
        overlayView = SelectionOverlayView(this)
        container.addView(overlayView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        ))

        // Кнопка "Готово"
        val btnDone = Button(this).apply {
            text = "✓ Готово"
            setBackgroundColor(Color.argb(220, 76, 175, 80))
            setTextColor(Color.WHITE)
            textSize = 16f
        }
        val btnParams = FrameLayout.LayoutParams(300, 120).apply {
            gravity = android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
            bottomMargin = 100
        }
        container.addView(btnDone, btnParams)

        // Кнопка "Отмена"
        val btnCancel = Button(this).apply {
            text = "✕ Отмена"
            setBackgroundColor(Color.argb(220, 211, 47, 47))
            setTextColor(Color.WHITE)
            textSize = 16f
        }
        val cancelParams = FrameLayout.LayoutParams(300, 120).apply {
            gravity = android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
            bottomMargin = 220
        }
        container.addView(btnCancel, cancelParams)

        setContentView(container)

        // Обработка касаний — рисуем рамку
        overlayView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    endX = event.rawX
                    endY = event.rawY
                    isDrawing = true
                }
                MotionEvent.ACTION_MOVE -> {
                    endX = event.rawX
                    endY = event.rawY
                    overlayView.updateRect(startX, startY, endX, endY)
                }
                MotionEvent.ACTION_UP -> {
                    endX = event.rawX
                    endY = event.rawY
                    overlayView.updateRect(startX, startY, endX, endY)
                    isDrawing = false
                }
            }
            true
        }

        btnDone.setOnClickListener {
            if (startX != endX && startY != endY) {
                // Возвращаем координаты выбранной области
                val result = Intent().apply {
                    putExtra(EXTRA_LEFT, minOf(startX, endX).toInt())
                    putExtra(EXTRA_TOP, minOf(startY, endY).toInt())
                    putExtra(EXTRA_RIGHT, maxOf(startX, endX).toInt())
                    putExtra(EXTRA_BOTTOM, maxOf(startY, endY).toInt())
                }
                setResult(RESULT_OK, result)
            } else {
                setResult(RESULT_CANCELED)
            }
            finish()
        }

        btnCancel.setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }
    }
}

// Вид который рисует рамку выделения
class SelectionOverlayView(context: android.content.Context) : View(context) {

    private val paint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    private val fillPaint = Paint().apply {
        color = Color.argb(40, 255, 255, 255)
        style = Paint.Style.FILL
    }

    private val cornerPaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 8f
        strokeCap = Paint.Cap.ROUND
    }

    private val rect = RectF()

    fun updateRect(x1: Float, y1: Float, x2: Float, y2: Float) {
        rect.set(
            minOf(x1, x2), minOf(y1, y2),
            maxOf(x1, x2), maxOf(y1, y2)
        )
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (rect.width() > 0 && rect.height() > 0) {
            // Заливка
            canvas.drawRect(rect, fillPaint)
            // Рамка
            canvas.drawRect(rect, paint)
            // Уголки
            val cornerLen = 40f
            val l = rect.left
            val t = rect.top
            val r = rect.right
            val b = rect.bottom
            // Левый верхний
            canvas.drawLine(l, t, l + cornerLen, t, cornerPaint)
            canvas.drawLine(l, t, l, t + cornerLen, cornerPaint)
            // Правый верхний
            canvas.drawLine(r, t, r - cornerLen, t, cornerPaint)
            canvas.drawLine(r, t, r, t + cornerLen, cornerPaint)
            // Левый нижний
            canvas.drawLine(l, b, l + cornerLen, b, cornerPaint)
            canvas.drawLine(l, b, l, b - cornerLen, cornerPaint)
            // Правый нижний
            canvas.drawLine(r, b, r - cornerLen, b, cornerPaint)
            canvas.drawLine(r, b, r, b - cornerLen, cornerPaint)
        }
    }
}
package com.forreal.liquidglass

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max

/** 2. Glass Button — tombol kaca dengan efek tekan / pressed liquid effect. */
class GlassButton @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val painter = GlassPainter(this)
    private val rect = RectF()
    private var press = 0f
    private var anim: ValueAnimator? = null

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        setShadowLayer(3f, 0f, 1.5f, 0x55000000)
    }

    var text: String = "Button"
        set(v) { field = v; requestLayout(); invalidate() }

    /** Accent tint ARGB (0 = clear glass) / warna aksen (0 = kaca bening). */
    var accent: Int
        get() = painter.accent
        set(v) { painter.accent = v; invalidate() }

    init {
        isClickable = true
        textPaint.textSize = sp(16f)
    }

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        val pad = dp(GlassPainter.PAD_DP)
        val w = (textPaint.measureText(text) + 2 * pad + dp(44f)).toInt()
        val h = (2 * pad + dp(48f)).toInt()
        setMeasuredDimension(
            resolveSize(max(w, dp(120f).toInt()), wSpec),
            resolveSize(h, hSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        val pad = dp(GlassPainter.PAD_DP)
        val shrink = press * dp(2.5f)
        rect.set(pad + shrink, pad + shrink, width - pad - shrink, height - pad - shrink)
        painter.draw(canvas, rect, rect.height() / 2f, pressed = press)
        val fm = textPaint.fontMetrics
        canvas.drawText(text, width / 2f, rect.centerY() - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    private fun animPress(to: Float) {
        anim?.cancel()
        anim = animateFloat(press, to, 200L) { press = it; invalidate() }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> animPress(1f)
            MotionEvent.ACTION_UP -> {
                animPress(0f)
                if (e.x in 0f..width.toFloat() && e.y in 0f..height.toFloat()) performClick()
            }
            MotionEvent.ACTION_CANCEL -> animPress(0f)
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()
}

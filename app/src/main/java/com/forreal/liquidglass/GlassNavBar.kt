package com.forreal.liquidglass

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/** 5. Navigation Bar — bar atas melayang: back, judul, search, more. */
class GlassNavBar @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val painter = GlassPainter(this)
    private val rect = RectF()
    private var pressedIdx = -1

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        setShadowLayer(3f, 0f, 1f, 0x55000000)
    }
    private val backPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.LEFT
    }
    private val icon = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val hi = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 255, 255, 255) }

    var title = "Liquid Glass"
        set(v) { field = v; invalidate() }
    var backLabel = "Back"
        set(v) { field = v; invalidate() }
    var topInset = 0
        set(v) { field = v; requestLayout() }
    var onBack: (() -> Unit)? = null
    var onSearch: (() -> Unit)? = null
    var onMore: (() -> Unit)? = null

    init {
        isClickable = true
        titlePaint.textSize = sp(17f)
        backPaint.textSize = sp(16f)
        icon.strokeWidth = dp(2.2f)
    }

    override fun onMeasure(w: Int, h: Int) {
        val hh = topInset + dp(6f) + dp(52f) + dp(GlassPainter.PAD_DP)
        setMeasuredDimension(resolveSize(dp(320f).toInt(), w), hh.toInt())
    }

    override fun onDraw(c: Canvas) {
        val pad = dp(GlassPainter.PAD_DP)
        rect.set(pad, topInset + dp(6f), width - pad, height - pad)
        painter.draw(c, rect, rect.height() / 2f)
        val cy = rect.centerY()

        if (pressedIdx == 0) c.drawRoundRect(rect.left + dp(6f), cy - dp(18f), rect.left + dp(92f), cy + dp(18f), dp(18f), dp(18f), hi)
        GlassIcons.draw(c, GlassIcons.CHEVRON_LEFT, rect.left + dp(24f), cy, dp(7f), icon)
        val fm = backPaint.fontMetrics
        c.drawText(backLabel, rect.left + dp(38f), cy - (fm.ascent + fm.descent) / 2f, backPaint)

        val tf = titlePaint.fontMetrics
        c.drawText(title, width / 2f, cy - (tf.ascent + tf.descent) / 2f, titlePaint)

        val sx = rect.right - dp(78f); val mx = rect.right - dp(28f)
        if (pressedIdx == 1) c.drawCircle(sx, cy, dp(20f), hi)
        if (pressedIdx == 2) c.drawCircle(mx, cy, dp(20f), hi)
        GlassIcons.draw(c, GlassIcons.SEARCH, sx, cy, dp(8f), icon)
        GlassIcons.draw(c, GlassIcons.MORE, mx, cy, dp(8f), icon)
    }

    private fun hit(x: Float, y: Float): Int = when {
        y < rect.top || y > rect.bottom -> -1
        x < rect.left + dp(96f) -> 0
        x > rect.right - dp(54f) -> 2
        x > rect.right - dp(102f) -> 1
        else -> -1
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pressedIdx = hit(e.x, e.y); invalidate()
                if (pressedIdx == -1) return false
            }
            MotionEvent.ACTION_UP -> {
                val idx = hit(e.x, e.y)
                if (idx == pressedIdx) when (idx) {
                    0 -> onBack?.invoke()
                    1 -> onSearch?.invoke()
                    2 -> onMore?.invoke()
                }
                pressedIdx = -1; invalidate()
            }
            MotionEvent.ACTION_CANCEL -> { pressedIdx = -1; invalidate() }
        }
        return true
    }
}

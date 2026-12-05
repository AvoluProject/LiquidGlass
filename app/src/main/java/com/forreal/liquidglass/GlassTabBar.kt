package com.forreal.liquidglass

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** 8. Tab Bar — bar bawah melayang dengan indikator kaca yang bisa di-drag. */
class GlassTabBar @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    class Tab(val label: String, val icon: Int)

    private val barPainter = GlassPainter(this)
    private val indPainter = GlassPainter(this)
    private val bar = RectF()
    private val ind = RectF()
    private var pos = 0f
    private var anim: ValueAnimator? = null
    private var tabW = 1f
    private var inner = 0f

    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
    }

    var tabs: List<Tab> = emptyList()
        set(v) { field = v; invalidate() }
    var selected = 0
        private set
    var onSelect: ((Int) -> Unit)? = null

    init {
        isClickable = true
        iconPaint.strokeWidth = dp(1.9f)
        labelPaint.textSize = sp(10.5f)
    }

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(
            resolveSize(dp(320f).toInt(), w),
            (2 * dp(GlassPainter.PAD_DP) + dp(66f)).toInt()
        )
    }

    override fun onDraw(c: Canvas) {
        val pad = dp(GlassPainter.PAD_DP)
        bar.set(pad, pad, width - pad, height - pad)
        barPainter.draw(c, bar, bar.height() / 2f)
        val n = tabs.size
        if (n == 0) return
        inner = dp(6f)
        tabW = (bar.width() - 2 * inner) / n
        val l = bar.left + inner + pos * tabW
        ind.set(l, bar.top + dp(5f), l + tabW, bar.bottom - dp(5f))
        indPainter.draw(c, ind, ind.height() / 2f, strength = 1.5f, shadow = false)

        for (i in 0 until n) {
            val cx = bar.left + inner + tabW * (i + 0.5f)
            val near = 1f - min(1f, abs(pos - i))
            val col = Color.argb(lerp(165f, 255f, near).toInt(), 255, 255, 255)
            iconPaint.color = col; labelPaint.color = col
            GlassIcons.draw(c, tabs[i].icon, cx, ind.top + dp(20f), dp(8.5f), iconPaint)
            c.drawText(tabs[i].label, cx, ind.top + dp(45f), labelPaint)
        }
    }

    fun select(i: Int, notify: Boolean = true) {
        if (tabs.isEmpty()) return
        val idx = i.coerceIn(0, tabs.size - 1)
        val changed = idx != selected
        selected = idx
        anim?.cancel()
        anim = animateFloat(pos, idx.toFloat(), 420L, OvershootInterpolator(1.1f)) { pos = it; invalidate() }
        if (changed && notify) onSelect?.invoke(idx)
    }

    private fun follow(x: Float) {
        if (tabs.isEmpty()) return
        anim?.cancel()
        pos = ((x - bar.left - inner) / tabW - 0.5f).coerceIn(0f, (tabs.size - 1).toFloat())
        invalidate()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { parent?.requestDisallowInterceptTouchEvent(true); follow(e.x) }
            MotionEvent.ACTION_MOVE -> follow(e.x)
            MotionEvent.ACTION_UP -> select(pos.roundToInt())
            MotionEvent.ACTION_CANCEL -> select(selected, false)
        }
        return true
    }
}

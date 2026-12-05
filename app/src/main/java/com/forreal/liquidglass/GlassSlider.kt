package com.forreal.liquidglass

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/** 3. Glass Slider — track kaca, thumb kaca yang membesar saat disentuh. */
class GlassSlider @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val painter = GlassPainter(this)
    private val track = RectF()
    private val thumb = RectF()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private var thumbPress = 0f
    private var anim: ValueAnimator? = null

    var accent: Int = GlassColors.BLUE
    var value: Float = 0.5f
        private set
    var onChange: ((Float) -> Unit)? = null

    init { isClickable = true }

    fun setValue(v: Float, notify: Boolean = false) {
        value = clamp01(v)
        invalidate()
        if (notify) onChange?.invoke(value)
    }

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(resolveSize(dp(240f).toInt(), w), resolveSize(dp(64f).toInt(), h))
    }

    private fun lo() = dp(GlassPainter.PAD_DP) + dp(21f)
    private fun hi() = width - dp(GlassPainter.PAD_DP) - dp(21f)

    override fun onDraw(c: Canvas) {
        val pad = dp(GlassPainter.PAD_DP)
        val cy = height / 2f
        val th = dp(10f)
        track.set(pad, cy - th / 2f, width - pad, cy + th / 2f)
        painter.draw(c, track, th / 2f, strength = 0.6f, shadow = false)

        val tw = dp(42f) * (1f + 0.15f * thumbPress)
        val thh = dp(28f) * (1f + 0.15f * thumbPress)
        val cx = lo() + (hi() - lo()) * value

        fill.color = GlassColors.alpha(accent, 235)
        val inset = dp(1f)
        c.drawRoundRect(track.left + inset, track.top + inset, cx, track.bottom - inset,
            th / 2f, th / 2f, fill)

        thumb.set(cx - tw / 2f, cy - thh / 2f, cx + tw / 2f, cy + thh / 2f)
        painter.draw(c, thumb, thh / 2f, strength = 1.8f, shadow = true,
            pressed = thumbPress, spread = 0.7f)
    }

    private fun press(to: Float) {
        anim?.cancel()
        anim = animateFloat(thumbPress, to, 220L) { thumbPress = it; invalidate() }
    }

    private fun fromX(x: Float) {
        val v = clamp01((x - lo()) / (hi() - lo()))
        if (v != value) { value = v; onChange?.invoke(v); invalidate() }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { parent?.requestDisallowInterceptTouchEvent(true); press(1f); fromX(e.x) }
            MotionEvent.ACTION_MOVE -> fromX(e.x)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> press(0f)
        }
        return true
    }
}

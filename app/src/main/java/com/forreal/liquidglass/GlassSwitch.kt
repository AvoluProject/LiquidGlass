package com.forreal.liquidglass

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.OvershootInterpolator
import kotlin.math.abs

/** 4. Glass Switch — knob kaca yang melebar saat ditekan, bisa di-drag. */
class GlassSwitch @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val trackPainter = GlassPainter(this)
    private val knobPainter = GlassPainter(this)
    private val trackRect = RectF()
    private val knobRect = RectF()
    private var progress = 0f
    private var press = 0f
    private var progAnim: ValueAnimator? = null
    private var pressAnim: ValueAnimator? = null
    private var downX = 0f
    private var startProgress = 0f
    private var dragging = false
    private val slop = ViewConfiguration.get(context).scaledTouchSlop

    var isChecked = false
        private set
    var onToggle: ((Boolean) -> Unit)? = null

    init { isClickable = true }

    fun setCheckedState(v: Boolean, animate: Boolean = true) {
        isChecked = v
        progAnim?.cancel()
        val target = if (v) 1f else 0f
        if (animate) {
            progAnim = animateFloat(progress, target, 380L, OvershootInterpolator(1.3f)) { progress = it; invalidate() }
        } else { progress = target; invalidate() }
    }

    override fun onMeasure(w: Int, h: Int) {
        val pad = dp(GlassPainter.PAD_DP)
        setMeasuredDimension(
            resolveSize((dp(64f) + 2 * pad).toInt(), w),
            resolveSize((dp(38f) + 2 * pad).toInt(), h)
        )
    }

    private fun trackW() = dp(64f)
    private fun knobW() = dp(30f) + dp(10f) * press
    private fun travel() = trackW() - 2 * dp(4f) - knobW()

    override fun onDraw(c: Canvas) {
        val tw = trackW(); val th = dp(38f)
        val cx = width / 2f; val cy = height / 2f
        trackRect.set(cx - tw / 2f, cy - th / 2f, cx + tw / 2f, cy + th / 2f)
        trackPainter.accent = Color.argb((190 * clamp01(progress)).toInt(), 48, 209, 88)
        trackPainter.draw(c, trackRect, th / 2f, strength = 0.9f, shadow = false)

        val kw = knobW(); val kh = dp(30f)
        val p = progress.coerceIn(-0.05f, 1.05f)
        val kl = trackRect.left + dp(4f) + travel() * p
        knobRect.set(kl, cy - kh / 2f, kl + kw, cy + kh / 2f)
        knobPainter.draw(c, knobRect, kh / 2f, strength = 2.0f, shadow = true,
            pressed = press * 0.5f, spread = 0.6f)
    }

    private fun pressTo(to: Float) {
        pressAnim?.cancel()
        pressAnim = animateFloat(press, to, 200L) { press = it; invalidate() }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                downX = e.x; startProgress = progress; dragging = false
                progAnim?.cancel(); pressTo(1f)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.x - downX
                if (!dragging && abs(dx) > slop) dragging = true
                if (dragging) { progress = clamp01(startProgress + dx / travel()); invalidate() }
            }
            MotionEvent.ACTION_UP -> {
                pressTo(0f)
                val target = if (dragging) progress > 0.5f else !isChecked
                val changed = target != isChecked
                setCheckedState(target)
                if (changed) onToggle?.invoke(target)
            }
            MotionEvent.ACTION_CANCEL -> { pressTo(0f); setCheckedState(isChecked) }
        }
        return true
    }
}

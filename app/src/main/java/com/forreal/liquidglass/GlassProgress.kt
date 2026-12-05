package com.forreal.liquidglass

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.max

/** 10. Progress Bar — determinate + indeterminate dengan kilau bergerak. */
class GlassProgress @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val painter = GlassPainter(this)
    private val track = RectF()
    private val inner = RectF()
    private val fillR = RectF()
    private val clip = Path()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(2f, 0f, 1f, 0x66000000)
    }
    private var phase = 0f
    private var shimmer: ValueAnimator? = null
    private var progAnim: ValueAnimator? = null

    var accent: Int = GlassColors.BLUE
    var showLabel = true
    var progress = 0f
        private set
    var indeterminate = false
        set(v) { field = v; invalidate() }

    init { label.textSize = sp(10f) }

    fun setProgress(p: Float, animate: Boolean = true) {
        val t = clamp01(p)
        progAnim?.cancel()
        if (animate) progAnim = animateFloat(progress, t, 350L) { progress = it; invalidate() }
        else { progress = t; invalidate() }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        shimmer = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1500L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { phase = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        shimmer?.cancel(); progAnim?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(resolveSize(dp(240f).toInt(), w), (2 * dp(GlassPainter.PAD_DP) + dp(18f)).toInt())
    }

    override fun onDraw(c: Canvas) {
        val pad = dp(GlassPainter.PAD_DP)
        val h = dp(18f)
        val cy = height / 2f
        track.set(pad, cy - h / 2f, width - pad, cy + h / 2f)
        painter.draw(c, track, h / 2f, strength = 0.7f, shadow = false)

        val g = dp(1.5f)
        inner.set(track.left + g, track.top + g, track.right - g, track.bottom - g)
        val r = inner.height() / 2f
        clip.reset()
        clip.addRoundRect(inner, r, r, Path.Direction.CW)
        c.save()
        c.clipPath(clip)

        if (indeterminate) {
            val segW = inner.width() * 0.38f
            val x = inner.left - segW + (inner.width() + segW) * phase
            fillR.set(x, inner.top, x + segW, inner.bottom)
        } else if (progress > 0.001f) {
            fillR.set(inner.left, inner.top, inner.left + max(inner.height(), inner.width() * progress), inner.bottom)
        } else fillR.setEmpty()

        if (!fillR.isEmpty) {
            val light = Color.argb(255, 140, 200, 255)
            paint.shader = LinearGradient(fillR.left, 0f, fillR.right, 0f, GlassColors.alpha(accent, 245), light, Shader.TileMode.CLAMP)
            c.drawRoundRect(fillR, r, r, paint)
            paint.shader = LinearGradient(0f, fillR.top, 0f, fillR.top + fillR.height() * 0.55f,
                Color.argb(110, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP)
            c.drawRoundRect(fillR, r, r, paint)
            // Moving sheen / kilau bergerak
            c.save()
            c.clipRect(fillR)
            val bw = dp(64f)
            val bx = lerp(fillR.left - bw, fillR.right, phase)
            paint.shader = LinearGradient(bx, 0f, bx + bw, 0f,
                intArrayOf(Color.argb(0, 255, 255, 255), Color.argb(95, 255, 255, 255), Color.argb(0, 255, 255, 255)),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(bx, fillR.top, bx + bw, fillR.bottom, paint)
            c.restore()
            paint.shader = null
        }
        c.restore()

        if (showLabel && !indeterminate) {
            val fm = label.fontMetrics
            c.drawText("${(progress * 100).toInt()}%", width / 2f, cy - (fm.ascent + fm.descent) / 2f, label)
        }
    }
}

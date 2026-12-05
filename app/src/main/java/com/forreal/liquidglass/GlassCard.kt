package com.forreal.liquidglass

import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.util.AttributeSet
import android.widget.FrameLayout

/** 1. Glass Card — container kaca / glass container. */
open class GlassCard @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    val painter = GlassPainter(this)
    private val rect = RectF()

    var cornerRadius: Float = context.dp(28f)
        set(v) { field = v; invalidate() }

    init {
        setWillNotDraw(false)
        setContentPadding(16f)
    }

    fun setContentPadding(dpValue: Float) {
        val p = (context.dp(GlassPainter.PAD_DP) + context.dp(dpValue)).toInt()
        setPadding(p, p, p, p)
    }

    override fun onDraw(canvas: Canvas) {
        val i = context.dp(GlassPainter.PAD_DP)
        rect.set(i, i, width - i, height - i)
        painter.draw(canvas, rect, cornerRadius)
    }
}

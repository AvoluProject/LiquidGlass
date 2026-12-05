package com.forreal.liquidglass

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/** Vector icons drawn with Canvas (no drawable assets). / Ikon vektor via Canvas (tanpa aset). */
object GlassIcons {
    const val HOME = 0
    const val SEARCH = 1
    const val HEART = 2
    const val USER = 3
    const val SLIDERS = 4
    const val LAYERS = 5
    const val LENS = 6
    const val CHEVRON_LEFT = 7
    const val CHEVRON_DOWN = 8
    const val MORE = 9
    const val CHECK = 10
    const val CLOSE = 11

    private val path = Path()
    private val oval = RectF()

    fun draw(c: Canvas, type: Int, cx: Float, cy: Float, s: Float, p: Paint) {
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        path.reset()
        when (type) {
            HOME -> {
                path.moveTo(cx - s * 1.15f, cy - s * 0.05f); path.lineTo(cx, cy - s); path.lineTo(cx + s * 1.15f, cy - s * 0.05f)
                path.moveTo(cx - s * 0.8f, cy - s * 0.3f); path.lineTo(cx - s * 0.8f, cy + s * 0.95f)
                path.lineTo(cx + s * 0.8f, cy + s * 0.95f); path.lineTo(cx + s * 0.8f, cy - s * 0.3f)
                c.drawPath(path, p)
            }
            SEARCH -> {
                c.drawCircle(cx - s * 0.2f, cy - s * 0.2f, s * 0.75f, p)
                c.drawLine(cx + s * 0.35f, cy + s * 0.35f, cx + s, cy + s, p)
            }
            HEART -> {
                path.moveTo(cx, cy + s * 0.95f)
                path.cubicTo(cx - s * 1.6f, cy - s * 0.1f, cx - s * 0.6f, cy - s * 1.15f, cx, cy - s * 0.3f)
                path.cubicTo(cx + s * 0.6f, cy - s * 1.15f, cx + s * 1.6f, cy - s * 0.1f, cx, cy + s * 0.95f)
                c.drawPath(path, p)
            }
            USER -> {
                c.drawCircle(cx, cy - s * 0.45f, s * 0.5f, p)
                oval.set(cx - s * 0.95f, cy + s * 0.2f, cx + s * 0.95f, cy + s * 2.0f)
                path.addArc(oval, 180f, 180f)
                c.drawPath(path, p)
            }
            SLIDERS -> {
                val xs = floatArrayOf(-0.4f, 0.5f, -0.1f)
                for (i in 0 until 3) {
                    val y = cy + (i - 1) * s * 0.8f
                    c.drawLine(cx - s, y, cx + s, y, p)
                    c.drawCircle(cx + xs[i] * s, y, s * 0.26f, p)
                }
            }
            LAYERS -> {
                path.moveTo(cx, cy - s); path.lineTo(cx + s * 1.2f, cy - s * 0.3f)
                path.lineTo(cx, cy + s * 0.4f); path.lineTo(cx - s * 1.2f, cy - s * 0.3f); path.close()
                path.moveTo(cx - s * 1.2f, cy + s * 0.2f); path.lineTo(cx, cy + s * 0.9f); path.lineTo(cx + s * 1.2f, cy + s * 0.2f)
                c.drawPath(path, p)
            }
            LENS -> {
                c.drawCircle(cx, cy, s, p)
                c.drawCircle(cx, cy, s * 0.45f, p)
            }
            CHEVRON_LEFT -> {
                path.moveTo(cx + s * 0.45f, cy - s); path.lineTo(cx - s * 0.45f, cy); path.lineTo(cx + s * 0.45f, cy + s)
                c.drawPath(path, p)
            }
            CHEVRON_DOWN -> {
                path.moveTo(cx - s, cy - s * 0.45f); path.lineTo(cx, cy + s * 0.45f); path.lineTo(cx + s, cy - s * 0.45f)
                c.drawPath(path, p)
            }
            MORE -> {
                p.style = Paint.Style.FILL
                for (k in -1..1) c.drawCircle(cx + k * s * 0.9f, cy, s * 0.22f, p)
                p.style = Paint.Style.STROKE
            }
            CHECK -> {
                path.moveTo(cx - s, cy); path.lineTo(cx - s * 0.3f, cy + s * 0.7f); path.lineTo(cx + s, cy - s * 0.7f)
                c.drawPath(path, p)
            }
            CLOSE -> {
                c.drawLine(cx - s * 0.7f, cy - s * 0.7f, cx + s * 0.7f, cy + s * 0.7f, p)
                c.drawLine(cx + s * 0.7f, cy - s * 0.7f, cx - s * 0.7f, cy + s * 0.7f, p)
            }
        }
    }
}

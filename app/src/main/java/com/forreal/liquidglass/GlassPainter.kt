package com.forreal.liquidglass

import android.graphics.*
import android.view.View
import android.view.ViewTreeObserver
import kotlin.math.max
import kotlin.math.min

/**
 * EN: Core Liquid Glass renderer (pure Canvas). Layers: soft shadow → blurred backdrop (BitmapShader)
 *     → accent tint → white tint gradient → refracted rim (sharp backdrop squeezed at the edge)
 *     → chromatic fringe → top glow → specular rim.
 * ID: Renderer inti Liquid Glass (murni Canvas). Lapisan: bayangan → backdrop blur → tint aksen →
 *     gradien putih → rim refraksi → fringe kromatik → glow atas → rim specular.
 *
 * Usable from Java too / Bisa dipakai dari Java juga (@JvmOverloads).
 */
class GlassPainter(private val host: View) {

    companion object { const val PAD_DP = 14f }

    var refraction = 1f      // 0 = off
    var accent = 0           // ARGB tint over the glass / tint warna di atas kaca
    var tint = 1f
    var chromatic = true

    private val d = host.resources.displayMetrics.density
    private val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val matrix = Matrix()
    private val ring = Path()
    private val tmp = RectF()
    private val inner = RectF()
    private val loc = IntArray(2)
    private val aloc = IntArray(2)
    private var lastX = Int.MIN_VALUE
    private var lastY = Int.MIN_VALUE
    private var observer: ViewTreeObserver? = null

    private val sat = ColorMatrixColorFilter(ColorMatrix().apply {
        setSaturation(1.55f)
        postConcat(ColorMatrix(floatArrayOf(
            1.06f, 0f, 0f, 0f, 8f,
            0f, 1.06f, 0f, 0f, 8f,
            0f, 0f, 1.06f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f
        )))
    })

    // Re-render when the view moves (scroll / animation) so the backdrop crop stays aligned.
    // Render ulang saat view bergerak (scroll / animasi) supaya potongan backdrop tetap sejajar.
    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        if (host.isShown) {
            host.getLocationOnScreen(loc)
            if (loc[0] != lastX || loc[1] != lastY) {
                lastX = loc[0]; lastY = loc[1]
                host.invalidate()
            }
        }
        true
    }

    init {
        host.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) { attach() }
            override fun onViewDetachedFromWindow(v: View) { detach() }
        })
        if (host.isAttachedToWindow) attach()
    }

    private fun attach() {
        detach()
        observer = host.viewTreeObserver.also { it.addOnPreDrawListener(preDraw) }
    }

    private fun detach() {
        observer?.let { if (it.isAlive) it.removeOnPreDrawListener(preDraw) }
        observer = null
    }

    private fun inset(r: RectF, v: Float): Boolean {
        tmp.set(r.left + v, r.top + v, r.right - v, r.bottom - v)
        return tmp.width() > 2f && tmp.height() > 2f
    }

    private fun drawShadow(c: Canvas, r: RectF, rad: Float, strength: Float, spread: Float) {
        fill.shader = null
        for (i in 0 until 4) {
            val g = (i + 1) * 2.4f * d * spread
            fill.color = Color.argb((13 * strength).toInt().coerceIn(0, 255), 8, 12, 40)
            c.drawRoundRect(r.left - g, r.top - g + d * 3.5f * spread, r.right + g,
                r.bottom + g + d * 3.5f * spread, rad + g, rad + g, fill)
        }
    }

    @JvmOverloads
    fun draw(
        c: Canvas, r: RectF, radius: Float,
        strength: Float = 1f, shadow: Boolean = true,
        pressed: Float = 0f, focus: Float = 0f, spread: Float = 1f
    ) {
        if (r.width() <= 1f || r.height() <= 1f) return
        val rad = min(radius, min(r.width(), r.height()) / 2f)
        if (shadow) drawShadow(c, r, rad, strength, spread)

        val bd = GlassBackdrop
        val blur = bd.blur
        val sharp = bd.sharp
        val anchor = bd.anchor
        val live = blur != null && sharp != null && anchor != null && anchor.isAttachedToWindow
        var ox = 0f
        var oy = 0f
        if (live) {
            host.getLocationOnScreen(loc)
            anchor!!.getLocationOnScreen(aloc)
            ox = (loc[0] - aloc[0]).toFloat()
            oy = (loc[1] - aloc[1]).toFloat()
        }

        // 1) Blurred backdrop / backdrop blur
        if (live) {
            val s = 1f / bd.blurScale
            matrix.setScale(s, s)
            matrix.postTranslate(-ox, -oy)
            val sh = BitmapShader(blur!!, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            sh.setLocalMatrix(matrix)
            blurPaint.shader = sh
            blurPaint.colorFilter = sat
            c.drawRoundRect(r, rad, rad, blurPaint)
        } else {
            fill.shader = null
            fill.color = 0x55FFFFFF
            c.drawRoundRect(r, rad, rad, fill)
        }

        // 2) Accent tint
        if (accent != 0) {
            fill.shader = null
            fill.color = accent
            c.drawRoundRect(r, rad, rad, fill)
        }

        // 3) White tint gradient
        val t = tint * strength
        val aTop = (255 * 0.30f * t).toInt().coerceIn(0, 255)
        val aBot = (255 * 0.07f * t).toInt().coerceIn(0, 255)
        fill.shader = LinearGradient(
            r.left, r.top, r.right, r.bottom,
            Color.argb(aTop, 255, 255, 255), Color.argb(aBot, 255, 255, 255), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(r, rad, rad, fill)
        fill.shader = null

        // 4) Refracted rim: sharp backdrop squeezed toward the center, fading inward
        if (live && refraction > 0f) {
            val rimMax = min(16f * d, min(r.width(), r.height()) * 0.32f) * (0.5f + 0.5f * refraction)
            val sc = 1f / bd.sharpScale
            matrix.setScale(sc, sc)
            matrix.postTranslate(-ox, -oy)
            val k = 1f - 0.075f * refraction
            matrix.postScale(k, k, r.centerX(), r.centerY())
            val sh2 = BitmapShader(sharp!!, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            sh2.setLocalMatrix(matrix)
            ringPaint.shader = sh2
            ringPaint.colorFilter = sat
            ringPaint.alpha = 95
            for (i in 0 until 3) {
                val rim = rimMax * (1f - i * 0.3f)
                ring.reset()
                ring.fillType = Path.FillType.EVEN_ODD
                ring.addRoundRect(r, rad, rad, Path.Direction.CW)
                inner.set(r.left + rim, r.top + rim, r.right - rim, r.bottom - rim)
                val ir = max(rad - rim, 0f)
                ring.addRoundRect(inner, ir, ir, Path.Direction.CW)
                c.drawPath(ring, ringPaint)
            }
        }

        // 5) Chromatic fringe / fringe kromatik
        stroke.shader = null
        if (chromatic && live) {
            stroke.strokeWidth = 1.5f * d
            if (inset(r, 1.3f * d)) {
                stroke.color = Color.argb((60 * strength).toInt().coerceIn(0, 255), 255, 60, 110)
                val rr = max(rad - 1.3f * d, 0f)
                c.drawRoundRect(tmp, rr, rr, stroke)
            }
            if (inset(r, 2.4f * d)) {
                stroke.color = Color.argb((55 * strength).toInt().coerceIn(0, 255), 60, 200, 255)
                val rr = max(rad - 2.4f * d, 0f)
                c.drawRoundRect(tmp, rr, rr, stroke)
            }
        }

        // 6) Top inner glow
        val glowH = min(r.height() * 0.6f, 46f * d)
        stroke.strokeWidth = 2.4f * d
        stroke.shader = LinearGradient(
            0f, r.top, 0f, r.top + glowH,
            Color.argb(100, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP
        )
        if (inset(r, 3f * d)) {
            val rr = max(rad - 3f * d, 0f)
            c.drawRoundRect(tmp, rr, rr, stroke)
        }

        // 7) Pressed overlay
        if (pressed > 0.01f) {
            fill.shader = null
            fill.color = Color.argb((75 * pressed).toInt().coerceIn(0, 255), 255, 255, 255)
            c.drawRoundRect(r, rad, rad, fill)
        }

        // 8) Specular rim light
        val boost = 1f + 0.35f * max(pressed, focus)
        val aa = min(255, (235 * boost).toInt())
        val ab = min(255, (175 * boost).toInt())
        stroke.strokeWidth = 1.3f * d
        stroke.shader = LinearGradient(
            r.left, r.top, r.right, r.bottom,
            intArrayOf(
                Color.argb(aa, 255, 255, 255), Color.argb(30, 255, 255, 255),
                Color.argb(30, 255, 255, 255), Color.argb(ab, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.42f, 0.58f, 1f), Shader.TileMode.CLAMP
        )
        val half = stroke.strokeWidth / 2f
        if (inset(r, half)) {
            val rr = max(rad - half, 0f)
            c.drawRoundRect(tmp, rr, rr, stroke)
        }
        stroke.shader = null
    }
}

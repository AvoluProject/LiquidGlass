package com.forreal.liquidglass

import android.content.Context
import android.graphics.*
import android.view.View
import java.util.Random
import kotlin.math.max
import kotlin.math.min

/**
 * EN: Holds the procedural backdrop (sharp + pre-blurred). Glass components crop it by their
 *     on-screen position, so we get real "backdrop blur" WITHOUT RenderEffect (Android 12+ only).
 * ID: Menyimpan backdrop prosedural (tajam + sudah di-blur). Tiap komponen kaca memotongnya sesuai
 *     posisi di layar, jadi blur-nya asli TANPA RenderEffect (hanya Android 12+).
 */
object GlassBackdrop {
    @Volatile var sharp: Bitmap? = null
    @Volatile var blur: Bitmap? = null
    @Volatile var version = 0
    var sharpScale = 1f   // bitmap px per screen px
    var blurScale = 1f
    var anchor: View? = null

    fun build(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val s = if (w > 720) 720f / w else 1f
        val bw = max(2, (w * s).toInt())
        val bh = max(2, (h * s).toInt())
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        paintScene(Canvas(bmp), bw, bh)

        val lw = max(2, (bw * 0.2f).toInt())
        val lh = max(2, (bh * 0.2f).toInt())
        val small = Bitmap.createScaledBitmap(bmp, lw, lh, true)
        val px = IntArray(lw * lh)
        small.getPixels(px, 0, lw, 0, 0, lw, lh)
        boxBlur(px, lw, lh, 5)
        val out = Bitmap.createBitmap(lw, lh, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, lw, 0, 0, lw, lh)

        sharpScale = bw.toFloat() / w
        blurScale = lw.toFloat() / w
        sharp = bmp
        blur = out
        version++
    }

    private fun paintScene(c: Canvas, w: Int, h: Int) {
        val wf = w.toFloat(); val hf = h.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(
            0f, 0f, wf * 0.7f, hf,
            intArrayOf(Color.parseColor("#141E5E"), Color.parseColor("#4A2480"), Color.parseColor("#0B5D86")),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, wf, hf, p)

        fun blob(cx: Float, cy: Float, r: Float, color: Int) {
            p.shader = RadialGradient(
                cx * wf, cy * hf, r * wf,
                Color.argb(235, Color.red(color), Color.green(color), Color.blue(color)),
                Color.argb(0, Color.red(color), Color.green(color), Color.blue(color)),
                Shader.TileMode.CLAMP
            )
            c.drawCircle(cx * wf, cy * hf, r * wf, p)
        }
        blob(0.12f, 0.10f, 0.50f, Color.parseColor("#FF2D95"))
        blob(0.88f, 0.22f, 0.52f, Color.parseColor("#FF9F0A"))
        blob(0.18f, 0.50f, 0.58f, Color.parseColor("#32D4FF"))
        blob(0.92f, 0.62f, 0.45f, Color.parseColor("#30D158"))
        blob(0.50f, 0.84f, 0.60f, Color.parseColor("#BF5AF2"))
        blob(0.08f, 0.94f, 0.40f, Color.parseColor("#FFD60A"))

        // Sharp details so refraction is visible / detail tajam supaya refraksi terlihat
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = max(1f, wf / 300f)
        p.color = Color.argb(36, 255, 255, 255)
        val step = wf / 8f
        var x = 0f
        while (x <= wf) { c.drawLine(x, 0f, x, hf, p); x += step }
        var y = 0f
        while (y <= hf) { c.drawLine(0f, y, wf, y, p); y += step }

        p.strokeWidth = wf / 70f
        p.color = Color.argb(50, 255, 255, 255)
        c.drawCircle(wf * 0.78f, hf * 0.18f, wf * 0.20f, p)
        c.drawCircle(wf * 0.22f, hf * 0.62f, wf * 0.28f, p)
        c.drawCircle(wf * 0.70f, hf * 0.82f, wf * 0.16f, p)
        c.drawCircle(wf * 0.30f, hf * 0.28f, wf * 0.12f, p)

        p.strokeWidth = wf / 40f
        p.color = Color.argb(26, 255, 255, 255)
        var k = -hf
        while (k < wf) { c.drawLine(k, 0f, k + hf * 0.6f, hf, p); k += wf / 3.2f }

        p.style = Paint.Style.FILL
        val rnd = Random(7)
        for (i in 0 until 110) {
            p.color = Color.argb(60 + rnd.nextInt(90), 255, 255, 255)
            c.drawCircle(rnd.nextFloat() * wf, rnd.nextFloat() * hf, wf * (0.004f + rnd.nextFloat() * 0.01f), p)
        }
    }

    // ---- Box blur x3 ≈ Gaussian / Box blur 3x ≈ Gaussian ----
    private fun boxBlur(px: IntArray, w: Int, h: Int, r: Int) {
        val tmp = IntArray(px.size)
        repeat(3) {
            for (y in 0 until h) blurLine(px, tmp, y * w, 1, w, r)
            for (x in 0 until w) blurLine(tmp, px, x, w, h, r)
        }
    }

    private fun blurLine(src: IntArray, dst: IntArray, start: Int, step: Int, len: Int, r: Int) {
        val div = 2 * r + 1
        var sr = 0; var sg = 0; var sb = 0
        for (i in -r..r) {
            val p = src[start + min(max(i, 0), len - 1) * step]
            sr += (p shr 16) and 255; sg += (p shr 8) and 255; sb += p and 255
        }
        for (i in 0 until len) {
            dst[start + i * step] = (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
            val add = src[start + min(i + r + 1, len - 1) * step]
            val rem = src[start + max(i - r, 0) * step]
            sr += ((add shr 16) and 255) - ((rem shr 16) and 255)
            sg += ((add shr 8) and 255) - ((rem shr 8) and 255)
            sb += (add and 255) - (rem and 255)
        }
    }
}

/** Full-screen view that paints the sharp backdrop and acts as the coordinate anchor. */
class BackdropView(context: Context) : View(context) {
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val dst = RectF()

    init { setWillNotDraw(false) }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        GlassBackdrop.anchor = this
    }

    override fun onDetachedFromWindow() {
        if (GlassBackdrop.anchor === this) GlassBackdrop.anchor = null
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        GlassBackdrop.anchor = this
        GlassBackdrop.build(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        val b = GlassBackdrop.sharp ?: return
        dst.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawBitmap(b, null, dst, paint)
    }
}

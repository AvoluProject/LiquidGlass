package com.forreal.liquidglass

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow

/** 11. Dropdown — pemicu kaca + menu popup kaca. */
class GlassDropdown @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val painter = GlassPainter(this)
    private val rect = RectF()
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(3f, 0f, 1f, 0x55000000)
    }
    private val icon = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private var chev = 0f
    private var press = 0f
    private var chevAnim: ValueAnimator? = null
    private var pressAnim: ValueAnimator? = null
    private var popup: PopupWindow? = null

    var items: List<String> = emptyList()
        set(v) { field = v; invalidate() }
    var selectedIndex = 0
        set(v) { field = v; invalidate() }
    var onSelected: ((Int, String) -> Unit)? = null

    init {
        isClickable = true
        text.textSize = sp(16f)
        icon.strokeWidth = dp(2.2f)
    }

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(resolveSize(dp(220f).toInt(), w), (2 * dp(GlassPainter.PAD_DP) + dp(50f)).toInt())
    }

    override fun onDraw(c: Canvas) {
        val pad = dp(GlassPainter.PAD_DP)
        rect.set(pad, pad, width - pad, height - pad)
        painter.draw(c, rect, rect.height() / 2f, pressed = press, focus = chev * 0.6f)
        val fm = text.fontMetrics
        c.drawText(items.getOrNull(selectedIndex) ?: "—", rect.left + dp(22f),
            rect.centerY() - (fm.ascent + fm.descent) / 2f, text)
        val cx = rect.right - dp(26f)
        c.save()
        c.rotate(180f * chev, cx, rect.centerY())
        GlassIcons.draw(c, GlassIcons.CHEVRON_DOWN, cx, rect.centerY(), dp(6.5f), icon)
        c.restore()
    }

    private fun animChevron(to: Float) {
        chevAnim?.cancel()
        chevAnim = animateFloat(chev, to, 240L) { chev = it; invalidate() }
    }

    private fun animPress(to: Float) {
        pressAnim?.cancel()
        pressAnim = animateFloat(press, to, 180L) { press = it; invalidate() }
    }

    private fun showPopup() {
        if (items.isEmpty() || popup != null) return
        val menu = GlassMenu(context, items, selectedIndex) { i ->
            selectedIndex = i
            onSelected?.invoke(i, items[i])
            popup?.dismiss()
        }
        val p = PopupWindow(menu, width, ViewGroup.LayoutParams.WRAP_CONTENT, true)
        p.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        p.isOutsideTouchable = true
        p.elevation = 0f
        p.setOnDismissListener { popup = null; animChevron(0f) }
        popup = p
        animChevron(1f)
        p.showAsDropDown(this, 0, (-2 * dp(GlassPainter.PAD_DP) + dp(4f)).toInt())
        menu.alpha = 0f
        menu.translationY = -dp(8f)
        menu.animate().alpha(1f).translationY(0f).setDuration(180L).start()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> animPress(1f)
            MotionEvent.ACTION_UP -> {
                animPress(0f)
                if (e.x in 0f..width.toFloat() && e.y in 0f..height.toFloat()) showPopup()
            }
            MotionEvent.ACTION_CANCEL -> animPress(0f)
        }
        return true
    }

    override fun onDetachedFromWindow() {
        popup?.dismiss()
        super.onDetachedFromWindow()
    }
}

/** Glass popup menu list / daftar menu kaca. */
class GlassMenu(
    context: Context,
    private val items: List<String>,
    private val selected: Int,
    private val onPick: (Int) -> Unit
) : View(context) {

    private val painter = GlassPainter(this)
    private val rect = RectF()
    private val row = RectF()
    private val hl = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; setShadowLayer(3f, 0f, 1f, 0x55000000)
    }
    private val icon = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private var pressedRow = -1

    private val rowH get() = dp(46f)
    private val vPad get() = dp(6f)

    init {
        isClickable = true
        text.textSize = sp(16f)
        icon.strokeWidth = dp(2.2f)
    }

    override fun onMeasure(w: Int, h: Int) {
        val hh = 2 * dp(GlassPainter.PAD_DP) + 2 * vPad + rowH * items.size
        setMeasuredDimension(MeasureSpec.getSize(w), hh.toInt())
    }

    override fun onDraw(c: Canvas) {
        val pad = dp(GlassPainter.PAD_DP)
        rect.set(pad, pad, width - pad, height - pad)
        painter.draw(c, rect, dp(24f), strength = 1.05f)
        val fm = text.fontMetrics
        for (i in items.indices) {
            val top = rect.top + vPad + i * rowH
            if (i == selected || i == pressedRow) {
                hl.color = Color.argb(if (i == pressedRow) 64 else 38, 255, 255, 255)
                row.set(rect.left + dp(8f), top + dp(3f), rect.right - dp(8f), top + rowH - dp(3f))
                c.drawRoundRect(row, dp(16f), dp(16f), hl)
            }
            c.drawText(items[i], rect.left + dp(22f), top + rowH / 2f - (fm.ascent + fm.descent) / 2f, text)
            if (i == selected) GlassIcons.draw(c, GlassIcons.CHECK, rect.right - dp(28f), top + rowH / 2f, dp(6f), icon)
        }
    }

    private fun rowAt(y: Float): Int {
        val i = ((y - dp(GlassPainter.PAD_DP) - vPad) / rowH).toInt()
        return if (y >= dp(GlassPainter.PAD_DP) + vPad && i in items.indices) i else -1
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> { pressedRow = rowAt(e.y); invalidate() }
            MotionEvent.ACTION_UP -> {
                val i = rowAt(e.y)
                pressedRow = -1; invalidate()
                if (i >= 0) onPick(i)
            }
            MotionEvent.ACTION_CANCEL -> { pressedRow = -1; invalidate() }
        }
        return true
    }
}

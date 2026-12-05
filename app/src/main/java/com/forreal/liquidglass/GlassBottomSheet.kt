package com.forreal.liquidglass

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import kotlin.math.abs

/**
 * 7. Bottom Sheet — 3 posisi (hidden / peek / expanded), drag + fling, scrim.
 * Add as the LAST child of the root FrameLayout. / Tambahkan sebagai child TERAKHIR root FrameLayout.
 */
class GlassBottomSheet(context: Context) : FrameLayout(context) {

    enum class State { HIDDEN, PEEK, EXPANDED }

    var state = State.HIDDEN
        private set
    val isOpen: Boolean get() = state != State.HIDDEN

    val sheet = GlassCard(context)
    val content = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    private val scrim = View(context)
    private var peekTy = 0f
    private var hiddenTy = 0f
    private var anim: ValueAnimator? = null
    private var vt: VelocityTracker? = null
    private var downY = 0f
    private var startTy = 0f
    private var dragging = false
    private var downOnSheet = false
    private val slop = ViewConfiguration.get(context).scaledTouchSlop

    private class Handle(ctx: Context) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(140, 255, 255, 255) }
        override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(resolveSize(dp(100f).toInt(), w), dp(22f).toInt())
        override fun onDraw(c: Canvas) {
            val cx = width / 2f; val cy = height / 2f
            c.drawRoundRect(cx - dp(22f), cy - dp(2.5f), cx + dp(22f), cy + dp(2.5f), dp(3f), dp(3f), p)
        }
    }

    init {
        scrim.setBackgroundColor(Color.BLACK)
        scrim.alpha = 0f
        scrim.visibility = GONE
        scrim.setOnClickListener { hide() }
        addView(scrim, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        sheet.cornerRadius = dp(34f)
        sheet.isClickable = true
        sheet.visibility = INVISIBLE
        val p = dp(GlassPainter.PAD_DP).toInt()
        sheet.setPadding(p + dp(14f).toInt(), p + dp(6f).toInt(), p + dp(14f).toInt(), p + dp(120f).toInt())
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        column.addView(Handle(context), LinearLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        column.addView(content, LinearLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        sheet.addView(column, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        addView(sheet, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(300f).toInt(), Gravity.TOP))
    }

    private fun tyFor(s: State) = when (s) {
        State.EXPANDED -> 0f
        State.PEEK -> peekTy
        State.HIDDEN -> hiddenTy
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        val top = (h * 0.14f).toInt()
        val visibleExpanded = h - top
        (sheet.layoutParams as FrameLayout.LayoutParams).apply {
            height = visibleExpanded + dp(120f).toInt()
            topMargin = top
        }
        peekTy = visibleExpanded - h * 0.42f
        hiddenTy = visibleExpanded + dp(24f)
        sheet.translationY = tyFor(state)
        updateScrim()
        sheet.requestLayout()
    }

    private fun updateScrim() {
        val a = 0.5f * clamp01(1f - sheet.translationY / hiddenTy.coerceAtLeast(1f))
        scrim.alpha = a
    }

    fun show(target: State = State.PEEK) {
        sheet.visibility = VISIBLE
        scrim.visibility = VISIBLE
        goTo(target)
    }

    fun hide() = goTo(State.HIDDEN)

    fun goTo(s: State) {
        state = s
        anim?.cancel()
        val a = animateFloat(sheet.translationY, tyFor(s), 380L, DecelerateInterpolator(1.8f)) {
            sheet.translationY = it; updateScrim()
        }
        a.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(an: Animator) {
                if (state == State.HIDDEN) { sheet.visibility = INVISIBLE; scrim.visibility = GONE }
            }
        })
        anim = a
    }

    private fun settle(vy: Float) {
        val proj = sheet.translationY + vy * 0.18f
        val best = listOf(State.EXPANDED to 0f, State.PEEK to peekTy, State.HIDDEN to hiddenTy)
            .minByOrNull { abs(it.second - proj) }!!
        goTo(best.first)
    }

    private fun setTy(raw: Float) {
        val t = if (raw < 0f) raw * 0.25f else raw.coerceAtMost(hiddenTy)
        sheet.translationY = t
        updateScrim()
    }

    override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
        if (state == State.HIDDEN) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                vt?.recycle(); vt = VelocityTracker.obtain(); vt?.addMovement(e)
                downY = e.rawY; startTy = sheet.translationY; dragging = false
                downOnSheet = e.y >= sheet.top + sheet.translationY
                anim?.cancel()
            }
            MotionEvent.ACTION_MOVE -> {
                vt?.addMovement(e)
                if (downOnSheet && !dragging && abs(e.rawY - downY) > slop) { dragging = true; return true }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                vt?.recycle(); vt = null
                if (!dragging) goTo(state)
            }
        }
        return false
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (state == State.HIDDEN) return false
        vt?.addMovement(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_MOVE -> if (dragging) setTy(startTy + (e.rawY - downY))
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging) { vt?.computeCurrentVelocity(1000); settle(vt?.yVelocity ?: 0f) }
                vt?.recycle(); vt = null; dragging = false
            }
        }
        return true
    }
}

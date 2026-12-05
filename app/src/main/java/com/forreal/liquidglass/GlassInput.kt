package com.forreal.liquidglass

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout

/** 9. Input Field — kolom input kaca dengan fokus aksen + tombol clear. */
class GlassInput @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    val editText = EditText(context)
    var leadingIcon = GlassIcons.SEARCH
        set(v) { field = v; invalidate() }

    private val painter = GlassPainter(this)
    private val rect = RectF()
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private var focusAmt = 0f
    private var anim: ValueAnimator? = null

    var hint: String
        get() = editText.hint?.toString() ?: ""
        set(v) { editText.hint = v }

    init {
        setWillNotDraw(false)
        val pad = dp(GlassPainter.PAD_DP).toInt()
        minimumHeight = 2 * pad + dp(52f).toInt()
        iconPaint.strokeWidth = dp(1.9f)
        ring.strokeWidth = dp(2f)

        editText.apply {
            background = null
            setTextColor(Color.WHITE)
            setHintTextColor(0x99FFFFFF.toInt())
            textSize = 16f
            setSingleLine(true)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 0)
            imeOptions = EditorInfo.IME_ACTION_DONE
            hint = "Search…"
            setOnFocusChangeListener { _, f -> animFocus(if (f) 1f else 0f) }
            setOnEditorActionListener { v, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    v.clearFocus()
                    (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                        .hideSoftInputFromWindow(v.windowToken, 0)
                }
                true
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { invalidate() }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        val lp = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL)
        lp.leftMargin = pad + dp(46f).toInt()
        lp.rightMargin = pad + dp(44f).toInt()
        addView(editText, lp)
    }

    private fun animFocus(to: Float) {
        anim?.cancel()
        anim = animateFloat(focusAmt, to, 220L) { focusAmt = it; invalidate() }
    }

    override fun onDraw(c: Canvas) {
        val i = dp(GlassPainter.PAD_DP)
        rect.set(i, i, width - i, height - i)
        painter.accent = Color.argb((46 * focusAmt).toInt(), 10, 132, 255)
        painter.draw(c, rect, rect.height() / 2f, strength = 0.9f, focus = focusAmt)
        if (focusAmt > 0.01f) {
            ring.color = Color.argb((220 * focusAmt).toInt(), 10, 132, 255)
            val h = dp(1f)
            c.drawRoundRect(rect.left + h, rect.top + h, rect.right - h, rect.bottom - h,
                rect.height() / 2f, rect.height() / 2f, ring)
        }
        iconPaint.color = Color.argb(205, 255, 255, 255)
        GlassIcons.draw(c, leadingIcon, rect.left + dp(26f), rect.centerY(), dp(7.5f), iconPaint)
        if (editText.text.isNotEmpty()) {
            val cx = rect.right - dp(24f)
            bg.color = Color.argb(70, 255, 255, 255)
            c.drawCircle(cx, rect.centerY(), dp(10f), bg)
            iconPaint.color = Color.WHITE
            GlassIcons.draw(c, GlassIcons.CLOSE, cx, rect.centerY(), dp(4.2f), iconPaint)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_UP) {
            if (editText.text.isNotEmpty() && e.x > width - dp(GlassPainter.PAD_DP) - dp(46f)) {
                editText.setText("")
            } else {
                editText.requestFocus()
                (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .showSoftInput(editText, 0)
            }
        }
        return true
    }
}

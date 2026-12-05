package com.forreal.liquidglass

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.min

/** 6. Dialog & Modal — Alert kaca dan Modal besar dengan konten bebas. */
class GlassDialog(context: Context) : Dialog(context, android.R.style.Theme_Translucent_NoTitleBar) {

    private val root = FrameLayout(context)
    private val card = GlassCard(context)
    private var closing = false

    init {
        root.setOnClickListener { cancel() }
        card.isClickable = true
        setContentView(root)
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.38f)
        }
    }

    private fun place(w: Int, h: Int) {
        root.addView(card, FrameLayout.LayoutParams(w, h, Gravity.CENTER))
    }

    override fun onStart() {
        super.onStart()
        card.alpha = 0f; card.scaleX = 0.86f; card.scaleY = 0.86f
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(320L)
            .setInterpolator(OvershootInterpolator(1.0f)).start()
    }

    override fun dismiss() {
        if (closing) return
        closing = true
        card.animate().alpha(0f).scaleX(0.92f).scaleY(0.92f).setDuration(140L)
            .withEndAction { super@GlassDialog.dismiss() }.start()
    }

    companion object {
        private fun tv(ctx: Context, s: String, size: Float, bold: Boolean, alpha: Int): TextView =
            TextView(ctx).apply {
                text = s; textSize = size
                setTextColor(Color.argb(alpha, 255, 255, 255))
                if (bold) typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(4f, 0f, 1f, 0x44000000)
            }

        fun alert(
            ctx: Context, title: String, message: String,
            positive: String, negative: String? = null,
            onPositive: (() -> Unit)? = null, onNegative: (() -> Unit)? = null
        ): GlassDialog {
            val d = GlassDialog(ctx)
            val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            col.addView(tv(ctx, title, 20f, true, 255).apply { gravity = Gravity.CENTER_HORIZONTAL })
            col.addView(tv(ctx, message, 15f, false, 205).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, ctx.dp(8f).toInt(), 0, ctx.dp(4f).toInt())
            })
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            if (negative != null) {
                row.addView(GlassButton(ctx).apply {
                    text = negative
                    setOnClickListener { d.dismiss(); onNegative?.invoke() }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            row.addView(GlassButton(ctx).apply {
                text = positive; accent = GlassColors.alpha(GlassColors.BLUE, 150)
                setOnClickListener { d.dismiss(); onPositive?.invoke() }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            col.addView(row)
            d.card.addView(col)
            val dm = ctx.resources.displayMetrics
            d.place(min(dm.widthPixels - ctx.dp(32f).toInt(), ctx.dp(380f).toInt()), ViewGroup.LayoutParams.WRAP_CONTENT)
            return d
        }

        fun modal(ctx: Context, title: String, content: View, closeLabel: String = "Close"): GlassDialog {
            val d = GlassDialog(ctx)
            val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            val header = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            header.addView(tv(ctx, title, 22f, true, 255).apply { setPadding(ctx.dp(8f).toInt(), 0, 0, 0) },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            header.addView(GlassButton(ctx).apply {
                text = closeLabel
                setOnClickListener { d.dismiss() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            col.addView(header)
            val sv = ScrollView(ctx).apply { isVerticalScrollBarEnabled = false; addView(content) }
            col.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            d.card.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            val dm = ctx.resources.displayMetrics
            d.place(dm.widthPixels - ctx.dp(16f).toInt(), (dm.heightPixels * 0.7f).toInt())
            return d
        }
    }
}

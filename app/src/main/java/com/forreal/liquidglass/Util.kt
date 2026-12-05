package com.forreal.liquidglass

import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import android.view.View
import android.view.animation.DecelerateInterpolator

/** Helpers: dp/sp, lerp, animator. / Helper: dp/sp, lerp, animator. */
fun Context.dp(v: Float): Float = v * resources.displayMetrics.density
fun Context.dp(v: Int): Float = v * resources.displayMetrics.density
fun View.dp(v: Float): Float = context.dp(v)
fun View.dp(v: Int): Float = context.dp(v)
fun Context.sp(v: Float): Float =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)
fun View.sp(v: Float): Float = context.sp(v)

fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
fun clamp01(v: Float): Float = if (v < 0f) 0f else if (v > 1f) 1f else v

fun animateFloat(
    from: Float,
    to: Float,
    durationMs: Long = 220L,
    interpolator: TimeInterpolator = DecelerateInterpolator(1.6f),
    onUpdate: (Float) -> Unit
): ValueAnimator {
    val a = ValueAnimator.ofFloat(from, to)
    a.duration = durationMs
    a.interpolator = interpolator
    a.addUpdateListener { onUpdate(it.animatedValue as Float) }
    a.start()
    return a
}

object GlassColors {
    val BLUE = Color.parseColor("#0A84FF")
    val GREEN = Color.parseColor("#30D158")
    val RED = Color.parseColor("#FF453A")
    val ORANGE = Color.parseColor("#FF9F0A")
    fun alpha(c: Int, a: Int): Int = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))
}

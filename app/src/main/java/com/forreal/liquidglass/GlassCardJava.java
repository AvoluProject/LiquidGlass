package com.forreal.liquidglass;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * EN: Java integration — the same Liquid Glass card written in Java, reusing the Kotlin GlassPainter.
 * ID: Integrasi Java — kartu Liquid Glass yang sama ditulis dengan Java, memakai GlassPainter Kotlin.
 */
public class GlassCardJava extends FrameLayout {

    private final GlassPainter painter;
    private final RectF rect = new RectF();
    private final float density;
    private float cornerRadius;

    public GlassCardJava(Context context) {
        this(context, null);
    }

    public GlassCardJava(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        painter = new GlassPainter(this);
        cornerRadius = 28f * density;
        setWillNotDraw(false);
        int pad = (int) ((GlassPainter.PAD_DP + 16f) * density);
        setPadding(pad, pad, pad, pad);
    }

    public GlassPainter getPainter() {
        return painter;
    }

    public void setCornerRadiusDp(float dp) {
        cornerRadius = dp * density;
        invalidate();
    }

    public void setRefraction(float v) {
        painter.setRefraction(v);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float inset = GlassPainter.PAD_DP * density;
        rect.set(inset, inset, getWidth() - inset, getHeight() - inset);
        // draw(canvas, rect, radius, strength, shadow, pressed, focus, spread)
        painter.draw(canvas, rect, cornerRadius, 1f, true, 0f, 0f, 1f);
    }

    /** Factory with a title + body / pabrik kartu dengan judul + isi. */
    public static GlassCardJava create(Context ctx, String title, String body) {
        GlassCardJava card = new GlassCardJava(ctx);
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextSize(18f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Color.WHITE);
        t.setShadowLayer(4f, 0f, 1f, 0x44000000);
        col.addView(t);

        TextView b = new TextView(ctx);
        b.setText(body);
        b.setTextSize(14f);
        b.setTextColor(Color.argb(205, 255, 255, 255));
        b.setGravity(Gravity.START);
        b.setPadding(0, (int) (6 * ctx.getResources().getDisplayMetrics().density), 0, 0);
        col.addView(b);

        card.addView(col, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        return card;
    }
}

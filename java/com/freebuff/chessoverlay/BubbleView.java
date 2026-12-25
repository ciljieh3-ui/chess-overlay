package com.freebuff.chessoverlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

/** Tombol bulat kecil yang bisa digeser. Ketuk untuk buka/tutup panel. */
public class BubbleView extends View {

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean active = false;

    public BubbleView(Context context) {
        super(context);
        fill.setColor(Color.parseColor("#E6323238"));
        ring.setColor(Color.parseColor("#FFD8D8D8"));
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(dp(2));
        glyph.setColor(Color.WHITE);
        glyph.setTextAlign(Paint.Align.CENTER);
        glyph.setTypeface(Typeface.DEFAULT_BOLD);
        glyph.setTextSize(dp(28));
        setContentDescription("Jendela mengambang Chess Overlay");
    }

    public void setActive(boolean active) {
        this.active = active;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float r = Math.min(getWidth(), getHeight()) / 2f - dp(2);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        fill.setColor(active ? Color.parseColor("#F02E7D4F") : Color.parseColor("#E6323238"));
        canvas.drawCircle(cx, cy, r, fill);
        canvas.drawCircle(cx, cy, r, ring);
        Paint.FontMetrics fm = glyph.getFontMetrics();
        float baseline = cy - (fm.ascent + fm.descent) / 2f;
        canvas.drawText("\u265E", cx, baseline, glyph);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}

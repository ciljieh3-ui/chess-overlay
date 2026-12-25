package com.freebuff.chessoverlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lapisan gambar di atas layar. Fase 3: menggambar papan contoh dari FEN,
 * panah langkah terbaik dari Stockfish, kotak sorot, dan teks evaluasi.
 * Papan ini masih papan contoh di tengah layar, belum papan chess.com.
 */
public class PreviewOverlayView extends View {

    private String fen = "";
    private String statusText = "";
    private int mode = OverlaySettings.MODE_ARROW;
    private final List<EngineClient.Line> lines = new ArrayList<>();

    private final Paint lightSq = new Paint();
    private final Paint darkSq = new Paint();
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whitePiece = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blackPiece = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barBg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint caption = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hlPaint = new Paint();

    private static final int[] ARROW_COLORS = {
            Color.parseColor("#E61FA64A"), // hijau: terbaik
            Color.parseColor("#E62F6FEB"), // biru: pilihan kedua
            Color.parseColor("#E6E08A1E")  // oranye: pilihan ketiga
    };

    public PreviewOverlayView(Context context) {
        super(context);
        lightSq.setColor(Color.parseColor("#FFF0D9B5"));
        darkSq.setColor(Color.parseColor("#FFB58863"));
        border.setColor(Color.parseColor("#FF6B4F33"));
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(dp(2));

        whitePiece.setColor(Color.WHITE);
        whitePiece.setStyle(Paint.Style.FILL_AND_STROKE);
        whitePiece.setTextAlign(Paint.Align.CENTER);
        whitePiece.setTypeface(Typeface.DEFAULT_BOLD);

        blackPiece.setColor(Color.parseColor("#FF16161A"));
        blackPiece.setStyle(Paint.Style.FILL_AND_STROKE);
        blackPiece.setTextAlign(Paint.Align.CENTER);
        blackPiece.setTypeface(Typeface.DEFAULT_BOLD);

        barBg.setColor(Color.parseColor("#D91C1C20"));
        barText.setColor(Color.WHITE);
        barText.setTextAlign(Paint.Align.CENTER);
        barText.setTypeface(Typeface.DEFAULT_BOLD);
        caption.setColor(Color.parseColor("#FFDDDDDD"));
        caption.setTextAlign(Paint.Align.CENTER);
        caption.setShadowLayer(dp(2), 0, 1, Color.parseColor("#CC000000"));
        hlPaint.setColor(Color.parseColor("#66FFD54F"));
    }

    public void setMode(int mode) {
        this.mode = mode;
        invalidate();
    }

    public void setFen(String fen) {
        this.fen = fen == null ? "" : fen;
        invalidate();
    }

    public void setStatus(String text) {
        this.statusText = text == null ? "" : text;
        invalidate();
    }

    public void setLines(List<EngineClient.Line> list) {
        lines.clear();
        if (list != null) lines.addAll(list);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float board = Math.min(w, h) * 0.62f;
        float sq = board / 8f;
        float left = (w - board) / 2f;
        float top = (h - board) / 2f;

        // Papan
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Paint p = ((r + c) % 2 == 0) ? lightSq : darkSq;
                canvas.drawRect(left + c * sq, top + r * sq, left + (c + 1) * sq, top + (r + 1) * sq, p);
            }
        }
        canvas.drawRect(left, top, left + board, top + board, border);

        // Bidak dari FEN
        if (!fen.isEmpty()) {
            float textSize = sq * 0.80f;
            whitePiece.setTextSize(textSize);
            blackPiece.setTextSize(textSize);
            whitePiece.setStrokeWidth(sq * 0.05f);
            blackPiece.setStrokeWidth(sq * 0.05f);
            blackPiece.setColor(Color.parseColor("#FF16161A"));
            String[] ranks = fen.split(" ")[0].split("/");
            for (int r = 0; r < 8 && r < ranks.length; r++) {
                int c = 0;
                for (int i = 0; i < ranks[r].length() && c < 8; i++) {
                    char ch = ranks[r].charAt(i);
                    if (ch >= '1' && ch <= '8') {
                        c += ch - '0';
                        continue;
                    }
                    boolean white = Character.isUpperCase(ch);
                    Paint p = white ? whitePiece : blackPiece;
                    whitePiece.setStrokeWidth(sq * 0.045f);
                    blackPiece.setStrokeWidth(sq * 0.03f);
                    Paint.FontMetrics fm = p.getFontMetrics();
                    float cx = left + (c + 0.5f) * sq;
                    float cy = top + (r + 0.5f) * sq - (fm.ascent + fm.descent) / 2f;
                    canvas.drawText(glyph(ch), cx, cy, p);
                    c++;
                }
            }
        }

        boolean drawSquares = mode == OverlaySettings.MODE_SQUARE || mode == OverlaySettings.MODE_BOTH;
        boolean drawArrows = mode == OverlaySettings.MODE_ARROW || mode == OverlaySettings.MODE_BOTH;

        int count = Math.min(3, lines.size());
        if (drawSquares) {
            for (int i = 0; i < count; i++) {
                String mv = lines.get(i).firstMove();
                if (mv.length() < 4) continue;
                highlight(canvas, left, top, sq, mv.substring(0, 2));
                highlight(canvas, left, top, sq, mv.substring(2, 4));
            }
        }
        if (drawArrows) {
            // Gambar dari pilihan terakhir ke terbaik agar panah hijau di atas.
            for (int i = count - 1; i >= 0; i--) {
                String mv = lines.get(i).firstMove();
                if (mv.length() < 4) continue;
                drawMoveArrow(canvas, left, top, sq, mv.substring(0, 2), mv.substring(2, 4),
                        ARROW_COLORS[Math.min(i, ARROW_COLORS.length - 1)]);
            }
        }

        // Bar status/evaluasi di atas papan
        float barH = Math.max(dp(24), board * 0.105f);
        float gap = Math.max(dp(8), board * 0.035f);
        float barTop = top - barH - gap;
        RectF bar = new RectF(left, barTop, left + board, barTop + barH);
        canvas.drawRoundRect(bar, barH / 2f, barH / 2f, barBg);
        if (!statusText.isEmpty()) {
            barText.setTextSize(Math.max(dp(11), Math.min(barH * 0.52f, board * 0.05f)));
            Paint.FontMetrics fm = barText.getFontMetrics();
            float ty = bar.centerY() - (fm.ascent + fm.descent) / 2f;
            String t = statusText;
            float maxW = board - barH * 0.6f;
            float tw = barText.measureText(t);
            if (tw > maxW) {
                // Potong teks jika terlalu panjang
                int len = t.length();
                while (len > 4 && barText.measureText(t.substring(0, len) + "...") > maxW) len--;
                t = t.substring(0, len) + "...";
            }
            canvas.drawText(t, bar.centerX(), ty, barText);
        }

        caption.setTextSize(Math.max(dp(10), board * 0.034f));
        canvas.drawText("Contoh FEN - belum membaca papan chess.com", left + board / 2f,
                top + board + Math.max(dp(16), board * 0.06f), caption);
    }

    private void highlight(Canvas canvas, float left, float top, float sq, String square) {
        int col = square.charAt(0) - 'a';
        int row = 8 - (square.charAt(1) - '0');
        if (col < 0 || col > 7 || row < 0 || row > 7) return;
        canvas.drawRect(left + col * sq, top + row * sq, left + (col + 1) * sq, top + (row + 1) * sq, hlPaint);
    }

    private void drawMoveArrow(Canvas canvas, float left, float top, float sq, String from, String to, int color) {
        int fc = from.charAt(0) - 'a';
        int fr = 8 - (from.charAt(1) - '0');
        int tc = to.charAt(0) - 'a';
        int tr = 8 - (to.charAt(1) - '0');
        if (fc < 0 || fc > 7 || fr < 0 || fr > 7 || tc < 0 || tc > 7 || tr < 0 || tr > 7) return;
        float sx = left + (fc + 0.5f) * sq;
        float sy = top + (fr + 0.5f) * sq;
        float ex = left + (tc + 0.5f) * sq;
        float ey = top + (tr + 0.5f) * sq;
        drawArrow(canvas, sx, sy, ex, ey, sq, color);
    }

    private void drawArrow(Canvas canvas, float sx, float sy, float ex, float ey, float sq, int color) {
        float dx = ex - sx;
        float dy = ey - sy;
        float len = (float) Math.hypot(dx, dy);
        if (len < 1f) return;
        float ux = dx / len;
        float uy = dy / len;

        float headLen = sq * 0.40f;
        float headHalf = sq * 0.24f;
        float shaft = sq * 0.16f;

        float bx = ex - ux * headLen;
        float by = ey - uy * headLen;

        arrowPaint.setColor(color);
        arrowPaint.setStyle(Paint.Style.STROKE);
        arrowPaint.setStrokeWidth(shaft);
        arrowPaint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(sx, sy, bx, by, arrowPaint);

        Path head = new Path();
        head.moveTo(ex, ey);
        head.lineTo(bx - uy * headHalf, by + ux * headHalf);
        head.lineTo(bx + uy * headHalf, by - ux * headHalf);
        head.close();
        arrowPaint.setStyle(Paint.Style.FILL);
        canvas.drawPath(head, arrowPaint);
    }

    private static String glyph(char ch) {
        switch (ch) {
            case 'K': case 'k': return "\u265A";
            case 'Q': case 'q': return "\u265B";
            case 'R': case 'r': return "\u265C";
            case 'B': case 'b': return "\u265D";
            case 'N': case 'n': return "\u265E";
            case 'P': case 'p': return "\u265F";
            default: return "";
        }
    }

    /** Label evaluasi untuk ditampilkan; dipakai service. */
    public static String evalLabel(EngineClient.Line line) {
        if (line == null) return "...";
        return String.format(Locale.US, "%s", line.evalText());
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}

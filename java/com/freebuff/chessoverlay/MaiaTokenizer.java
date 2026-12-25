package com.freebuff.chessoverlay;

import java.util.Arrays;

/**
 * Ubah papan menjadi tensor Maia-3 berukuran (64 x 12).
 * Salin dari CSSLab/maia3 tokenize_board: saat sisi hitam melangkah, papan
 * dicerminkan (warna dibalik, peringkat dibalik). 12 bidang = 6 bidak putih
 * lalu 6 bidak hitam, urutan P,N,B,R,Q,K.
 */
public class MaiaTokenizer {

    public static final int PLANES = 12;

    public static float[] tokenize(ChessBoard board, float[] out) {
        if (out == null || out.length != 64 * PLANES) out = new float[64 * PLANES];
        else Arrays.fill(out, 0f);

        boolean mirror = board.turn() == ChessBoard.BLACK;
        for (int s = 0; s < 64; s++) {
            int piece = board.pieceAt(s);
            if (piece == 0) continue;
            int dest;
            boolean black;
            if (mirror) {
                dest = (7 - s / 8) * 8 + (s % 8);
                black = piece > 0;
            } else {
                dest = s;
                black = piece < 0;
            }
            int col = (Math.abs(piece) - 1) + (black ? 6 : 0);
            out[dest * PLANES + col] = 1f;
        }
        return out;
    }
}

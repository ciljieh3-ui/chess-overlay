package com.freebuff.chessoverlay;

import java.util.ArrayList;
import java.util.List;

/**
 * Papan catur ringan tanpa dependensi: baca FEN, buat langkah legal, terapkan
 * langkah, perft. Dipakai untuk topeng langkah legal Maia-3.
 * Indeks kotak: a1 = 0, b1 = 1, ..., h8 = 63. file = i % 8, rank = i / 8 (0 = rank 1).
 */
public class ChessBoard {

    public static final int P = 1, N = 2, B = 3, R = 4, Q = 5, K = 6;
    public static final int WHITE = 1, BLACK = -1;

    private static final int[][] KNIGHT = {{1, 2}, {2, 1}, {2, -1}, {1, -2}, {-1, -2}, {-2, -1}, {-2, 1}, {-1, 2}};
    private static final int[][] KING8 = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
    private static final int[][] ROOK_D = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[][] BISHOP_D = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int[][] QUEEN_D = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private int[] cells = new int[64];
    private int turn = WHITE;
    private boolean wk, wq, bk, bq;
    private int ep = -1;

    public int turn() {
        return turn;
    }

    /** Isi kotak: 0 kosong, positif bidak putih, negatif bidak hitam (P=1..K=6). */
    public int pieceAt(int idx) {
        return cells[idx];
    }

    public static ChessBoard fromFen(String fen) {
        ChessBoard b = new ChessBoard();
        String[] parts = fen.trim().split("\\s+");
        String[] ranks = parts[0].split("/");
        for (int r = 0; r < 8 && r < ranks.length; r++) {
            int file = 0;
            for (int i = 0; i < ranks[r].length(); i++) {
                char c = ranks[r].charAt(i);
                if (c >= '1' && c <= '8') {
                    file += c - '0';
                } else if (c == '/') {
                    continue;
                } else {
                    int rankIdx = 7 - r;
                    if (file < 8) b.cells[rankIdx * 8 + file] = pieceFromChar(c);
                    file++;
                }
            }
        }
        b.turn = parts.length > 1 && parts[1].equals("b") ? BLACK : WHITE;
        String cast = parts.length > 2 ? parts[2] : "-";
        b.wk = cast.contains("K");
        b.wq = cast.contains("Q");
        b.bk = cast.contains("k");
        b.bq = cast.contains("q");
        b.ep = (parts.length > 3 && !parts[3].equals("-")) ? sqIdx(parts[3]) : -1;
        return b;
    }

    private ChessBoard copy() {
        ChessBoard b = new ChessBoard();
        b.cells = cells.clone();
        b.turn = turn;
        b.wk = wk;
        b.wq = wq;
        b.bk = bk;
        b.bq = bq;
        b.ep = ep;
        return b;
    }

    private static int pieceFromChar(char c) {
        int type;
        switch (Character.toLowerCase(c)) {
            case 'p': type = P; break;
            case 'n': type = N; break;
            case 'b': type = B; break;
            case 'r': type = R; break;
            case 'q': type = Q; break;
            case 'k': type = K; break;
            default: return 0;
        }
        return Character.isUpperCase(c) ? type : -type;
    }

    private static int typeFromChar(char c) {
        switch (Character.toLowerCase(c)) {
            case 'q': return Q;
            case 'r': return R;
            case 'b': return B;
            case 'n': return N;
            default: return Q;
        }
    }

    public static int sqIdx(String s) {
        int f = s.charAt(0) - 'a';
        int r = s.charAt(1) - '1';
        return r * 8 + f;
    }

    public static String sqName(int idx) {
        return "" + (char) ('a' + (idx % 8)) + (char) ('1' + (idx / 8));
    }

    private static boolean in(int v) {
        return v >= 0 && v < 8;
    }

    /** Semua langkah legal dalam notasi UCI (mis. e2e4, e7e8q). */
    public List<String> legalMoves() {
        List<String> out = new ArrayList<>();
        for (String m : pseudoMoves()) {
            ChessBoard nb = apply(m);
            if (!nb.isKingAttacked(turn)) out.add(m);
        }
        return out;
    }

    public boolean isKingAttacked(int side) {
        int kingSq = -1;
        for (int i = 0; i < 64; i++) {
            if (cells[i] == side * K) {
                kingSq = i;
                break;
            }
        }
        if (kingSq < 0) return false;
        return isAttacked(kingSq, -side);
    }

    public boolean isAttacked(int s, int by) {
        int f = s % 8;
        int r = s / 8;

        int pawnRank = by > 0 ? r - 1 : r + 1;
        for (int df : new int[]{-1, 1}) {
            int nf = f + df;
            if (in(nf) && in(pawnRank) && cells[pawnRank * 8 + nf] == by * P) return true;
        }
        for (int[] d : KNIGHT) {
            int nf = f + d[0], nr = r + d[1];
            if (in(nf) && in(nr) && cells[nr * 8 + nf] == by * N) return true;
        }
        for (int[] d : KING8) {
            int nf = f + d[0], nr = r + d[1];
            if (in(nf) && in(nr) && cells[nr * 8 + nf] == by * K) return true;
        }
        for (int[] d : ROOK_D) {
            int nf = f + d[0], nr = r + d[1];
            while (in(nf) && in(nr)) {
                int p = cells[nr * 8 + nf];
                if (p != 0) {
                    if (p == by * R || p == by * Q) return true;
                    break;
                }
                nf += d[0];
                nr += d[1];
            }
        }
        for (int[] d : BISHOP_D) {
            int nf = f + d[0], nr = r + d[1];
            while (in(nf) && in(nr)) {
                int p = cells[nr * 8 + nf];
                if (p != 0) {
                    if (p == by * B || p == by * Q) return true;
                    break;
                }
                nf += d[0];
                nr += d[1];
            }
        }
        return false;
    }

    private List<String> pseudoMoves() {
        List<String> moves = new ArrayList<>();
        for (int s = 0; s < 64; s++) {
            int piece = cells[s];
            if (piece == 0 || (piece > 0 ? WHITE : BLACK) != turn) continue;
            int f = s % 8;
            int r = s / 8;
            int ap = Math.abs(piece);

            if (ap == P) {
                int dir = turn > 0 ? 1 : -1;
                int startRank = turn > 0 ? 1 : 6;
                int promoRank = turn > 0 ? 7 : 0;
                int nr = r + dir;
                if (in(nr) && cells[nr * 8 + f] == 0) {
                    addPawnMove(moves, s, nr * 8 + f, nr == promoRank);
                    if (r == startRank && cells[(r + 2 * dir) * 8 + f] == 0) {
                        moves.add(sqName(s) + sqName((r + 2 * dir) * 8 + f));
                    }
                }
                for (int df : new int[]{-1, 1}) {
                    int nf = f + df;
                    if (!in(nf) || !in(nr)) continue;
                    int t = nr * 8 + nf;
                    int other = cells[t];
                    if (other != 0 && (other > 0 ? WHITE : BLACK) == -turn) {
                        addPawnMove(moves, s, t, nr == promoRank);
                    } else if (other == 0 && t == ep) {
                        moves.add(sqName(s) + sqName(t));
                    }
                }
            } else if (ap == N) {
                addStepMoves(moves, s, f, r, KNIGHT);
            } else if (ap == K) {
                addStepMoves(moves, s, f, r, KING8);
                addCastles(moves, s);
            } else {
                int[][] dirs = ap == B ? BISHOP_D : (ap == R ? ROOK_D : QUEEN_D);
                for (int[] d : dirs) {
                    int nf = f + d[0], nr = r + d[1];
                    while (in(nf) && in(nr)) {
                        int t = nr * 8 + nf;
                        int other = cells[t];
                        if (other == 0) {
                            moves.add(sqName(s) + sqName(t));
                        } else {
                            if ((other > 0 ? WHITE : BLACK) == -turn) moves.add(sqName(s) + sqName(t));
                            break;
                        }
                        nf += d[0];
                        nr += d[1];
                    }
                }
            }
        }
        return moves;
    }

    private void addStepMoves(List<String> moves, int s, int f, int r, int[][] deltas) {
        for (int[] d : deltas) {
            int nf = f + d[0], nr = r + d[1];
            if (!in(nf) || !in(nr)) continue;
            int t = nr * 8 + nf;
            int other = cells[t];
            if (other == 0 || (other > 0 ? WHITE : BLACK) == -turn) {
                moves.add(sqName(s) + sqName(t));
            }
        }
    }

    private void addPawnMove(List<String> moves, int from, int to, boolean promo) {
        String base = sqName(from) + sqName(to);
        if (promo) {
            moves.add(base + "q");
            moves.add(base + "r");
            moves.add(base + "b");
            moves.add(base + "n");
        } else {
            moves.add(base);
        }
    }

    private void addCastles(List<String> moves, int s) {
        if (turn > 0 && s == 4) {
            if (wk && cells[5] == 0 && cells[6] == 0 && cells[7] == R
                    && !isAttacked(4, BLACK) && !isAttacked(5, BLACK) && !isAttacked(6, BLACK)) {
                moves.add("e1g1");
            }
            if (wq && cells[3] == 0 && cells[2] == 0 && cells[1] == 0 && cells[0] == R
                    && !isAttacked(4, BLACK) && !isAttacked(3, BLACK) && !isAttacked(2, BLACK)) {
                moves.add("e1c1");
            }
        }
        if (turn < 0 && s == 60) {
            if (bk && cells[61] == 0 && cells[62] == 0 && cells[63] == -R
                    && !isAttacked(60, WHITE) && !isAttacked(61, WHITE) && !isAttacked(62, WHITE)) {
                moves.add("e8g8");
            }
            if (bq && cells[59] == 0 && cells[58] == 0 && cells[57] == 0 && cells[56] == -R
                    && !isAttacked(60, WHITE) && !isAttacked(59, WHITE) && !isAttacked(58, WHITE)) {
                moves.add("e8c8");
            }
        }
    }

    /** Terapkan langkah UCI, kembalikan papan baru. Tidak memeriksa keabsahan langkah. */
    public ChessBoard apply(String uci) {
        ChessBoard b = copy();
        int from = sqIdx(uci.substring(0, 2));
        int to = sqIdx(uci.substring(2, 4));
        char promo = uci.length() > 4 ? uci.charAt(4) : 0;
        int piece = b.cells[from];
        b.cells[from] = 0;
        int ap = Math.abs(piece);

        if (ap == P && to == b.ep && b.cells[to] == 0 && (to % 8 != from % 8)) {
            int capSq = to - (piece > 0 ? 8 : -8);
            b.cells[capSq] = 0;
        }
        int placed = piece;
        if (ap == P && promo != 0) {
            placed = piece > 0 ? typeFromChar(promo) : -typeFromChar(promo);
        }
        b.cells[to] = placed;

        if (ap == K && Math.abs((to % 8) - (from % 8)) == 2) {
            if (piece > 0) {
                if (to == 6) {
                    b.cells[5] = b.cells[7];
                    b.cells[7] = 0;
                } else if (to == 2) {
                    b.cells[3] = b.cells[0];
                    b.cells[0] = 0;
                }
            } else {
                if (to == 62) {
                    b.cells[61] = b.cells[63];
                    b.cells[63] = 0;
                } else if (to == 58) {
                    b.cells[59] = b.cells[56];
                    b.cells[56] = 0;
                }
            }
        }

        if (ap == K) {
            if (piece > 0) {
                b.wk = false;
                b.wq = false;
            } else {
                b.bk = false;
                b.bq = false;
            }
        }
        if (from == 7 || to == 7) b.wq = false;
        if (from == 0 || to == 0) b.wq = false;
        if (from == 63 || to == 63) b.bq = false;
        if (from == 56 || to == 56) b.bq = false;

        b.ep = -1;
        if (ap == P && Math.abs(to - from) == 16) {
            b.ep = (from + to) / 2;
        }
        b.turn = -b.turn;
        return b;
    }

    /** Jumlah posisi daun; untuk menguji pembuat langkah. */
    public long perft(int depth) {
        if (depth <= 0) return 1;
        long nodes = 0;
        for (String m : legalMoves()) {
            nodes += apply(m).perft(depth - 1);
        }
        return nodes;
    }
}

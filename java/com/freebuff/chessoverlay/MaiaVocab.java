package com.freebuff.chessoverlay;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Kosakata langkah Maia-3: 4096 langkah biasa + 256 promosi (4352 total).
 * Indeks sama dengan urutan get_all_possible_moves() di CSSLab/maia3.
 */
public class MaiaVocab {

    public static final int SIZE = 4352;
    private static final String[] MOVES = new String[SIZE];
    private static final Map<String, Integer> INDEX = new HashMap<>();

    static {
        int k = 0;
        for (int r = 0; r < 8; r++) {
            for (int f = 0; f < 8; f++) {
                String from = sq(f, r);
                for (int tr = 0; tr < 8; tr++) {
                    for (int tf = 0; tf < 8; tf++) {
                        put(k++, from + sq(tf, tr));
                    }
                }
            }
        }
        for (char ff = 'a'; ff <= 'h'; ff++) {
            for (char tf = 'a'; tf <= 'h'; tf++) {
                for (char p : new char[]{'q', 'r', 'b', 'n'}) {
                    put(k++, "" + ff + "7" + tf + "8" + p);
                }
            }
        }
    }

    private static void put(int idx, String move) {
        MOVES[idx] = move;
        INDEX.put(move, idx);
    }

    private static String sq(int file, int rankIdx) {
        return "" + (char) ('a' + file) + (char) ('1' + rankIdx);
    }

    public static String moveAt(int idx) {
        return MOVES[idx];
    }

    public static int indexOf(String uci) {
        Integer i = INDEX.get(uci);
        return i == null ? -1 : i;
    }

    /** Cermin vertikal langkah (untuk sisi hitam): e2e4 -> e7e5. */
    public static String mirrorMove(String uci) {
        return mirrorSq(uci.substring(0, 2)) + mirrorSq(uci.substring(2, 4))
                + (uci.length() > 4 ? uci.substring(4) : "");
    }

    private static String mirrorSq(String s) {
        return "" + s.charAt(0) + (char) ('0' + (9 - (s.charAt(1) - '0')));
    }

    public static List<String> all() {
        List<String> l = new ArrayList<>(SIZE);
        for (String m : MOVES) l.add(m);
        return l;
    }
}

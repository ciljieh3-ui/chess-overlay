package com.freebuff.chessoverlay;

import android.content.Context;
import android.content.SharedPreferences;

/** Pengaturan panel: tampilan langkah, gaya main, jumlah langkah, kedalaman engine. */
public class OverlaySettings {

    public static final int MODE_ARROW = 0;
    public static final int MODE_SQUARE = 1;
    public static final int MODE_BOTH = 2;

    private final SharedPreferences sp;

    public OverlaySettings(Context context) {
        sp = context.getApplicationContext().getSharedPreferences("overlay_settings", Context.MODE_PRIVATE);
    }

    public int getMode() {
        return sp.getInt("mode", MODE_ARROW);
    }

    public void setMode(int mode) {
        sp.edit().putInt("mode", mode).apply();
    }

    public int getPlayer() {
        return sp.getInt("player", 1);
    }

    public void setPlayer(int index) {
        sp.edit().putInt("player", index).apply();
    }

    public int getType() {
        return sp.getInt("type", 0);
    }

    public void setType(int index) {
        sp.edit().putInt("type", index).apply();
    }

    public int getLines() {
        return sp.getInt("lines", 1);
    }

    public void setLines(int lines) {
        sp.edit().putInt("lines", Math.max(1, Math.min(3, lines))).apply();
    }

    public int getDepth() {
        return Math.max(1, Math.min(20, sp.getInt("depth", 12)));
    }

    public void setDepth(int depth) {
        sp.edit().putInt("depth", Math.max(1, Math.min(20, depth))).apply();
    }

    /** 0 = Stockfish 19, 1 = Maia-3 5M. */
    public int getEngine() {
        return sp.getInt("engine", 0);
    }

    public void setEngine(int engine) {
        sp.edit().putInt("engine", engine == 1 ? 1 : 0).apply();
    }

    public int getMaiaElo() {
        return Math.max(600, Math.min(2600, sp.getInt("maia_elo", 1500)));
    }

    public void setMaiaElo(int elo) {
        sp.edit().putInt("maia_elo", Math.max(600, Math.min(2600, elo))).apply();
    }
}

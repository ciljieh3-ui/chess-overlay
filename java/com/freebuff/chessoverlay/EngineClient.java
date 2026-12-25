package com.freebuff.chessoverlay;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Klien protokol UCI untuk Stockfish. Kelas ini tidak memakai API Android,
 * jadi bisa diuji di komputer memakai binary Stockfish Linux.
 */
public class EngineClient {

    /** Satu baris evaluasi (satu multipv). */
    public static class Line {
        public int multipv = 1;
        public int depth;
        public int scoreCp;
        public boolean mate;
        public int mateIn;
        public long nodes;
        public int nps;
        public String pv = "";
        /** Peluang langkah ini menurut Maia (0..1); -1 untuk Stockfish. */
        public double prob = -1;

        public String firstMove() {
            String[] p = pv.trim().split("\\s+");
            return p.length > 0 ? p[0] : "";
        }

        /** Contoh: "+0.35" atau "M3" (mate dalam 3 langkah). */
        public String evalText() {
            if (mate) return "M" + Math.abs(mateIn);
            return String.format(Locale.US, "%+.2f", scoreCp / 100.0);
        }
    }

    /** Hasil satu pencarian. */
    public static class Result {
        public String bestMove = "";
        public int depth;
        public List<Line> lines = new ArrayList<>();

        public Line best() {
            return lines.isEmpty() ? null : lines.get(0);
        }
    }

    public interface Listener {
        void onInfo(int depth, List<Line> lines);

        void onResult(Result result);

        void onError(String message);
    }

    private static class Pending {
        final String fen;
        final int depth;
        final int multiPv;
        final Listener listener;

        Pending(String fen, int depth, int multiPv, Listener listener) {
            this.fen = fen;
            this.depth = depth;
            this.multiPv = multiPv;
            this.listener = listener;
        }
    }

    private final File binary;
    private Process process;
    private Writer writer;
    private Thread readerThread;

    private volatile CountDownLatch uciLatch = new CountDownLatch(1);
    private volatile CountDownLatch readyLatch = new CountDownLatch(1);
    private volatile boolean alive = false;

    private final Object linesLock = new Object();
    private final Map<Integer, Line> lastLines = new TreeMap<>();

    private volatile Listener listener;
    private volatile boolean searching = false;
    private Pending pending;
    private int currentDepth = 0;
    private int currentMultiPv = 1;

    public EngineClient(File binary) {
        this.binary = binary;
    }

    public String getEngineName() {
        return engineName;
    }

    private volatile String engineName = "Stockfish";

    public boolean isAlive() {
        return alive;
    }

    /** Jalankan biner dan lakukan jabat tangan UCI. */
    public void start() throws IOException {
        ProcessBuilder pb = new ProcessBuilder(binary.getAbsolutePath());
        pb.redirectErrorStream(true);
        process = pb.start();
        writer = new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8);
        alive = true;

        readerThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        try {
                            handleLine(line);
                        } catch (Exception ignored) {
                        }
                    }
                } catch (IOException ignored) {
                } finally {
                    alive = false;
                    listener = null;
                    searching = false;
                }
            }
        }, "stockfish-reader");
        readerThread.setDaemon(true);
        readerThread.start();

        uciLatch = new CountDownLatch(1);
        readyLatch = new CountDownLatch(1);
        send("uci");
        try {
            if (!uciLatch.await(15, TimeUnit.SECONDS)) {
                throw new IOException("Stockfish tidak menjawab perintah uci.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Jabat tangan UCI terputus.");
        }
        send("isready");
        try {
            if (!readyLatch.await(15, TimeUnit.SECONDS)) {
                throw new IOException("Stockfish tidak menjawab perintah isready.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Jabat tangan UCI terputus.");
        }
    }

    /**
     * Minta analisis posisi. Jika masih ada pencarian lama, ia dihentikan dulu
     * dan hasil lamanya dibuang.
     */
    public synchronized void analyze(String fen, int depth, int multiPv, Listener l) {
        if (!alive) {
            if (l != null) l.onError("Engine tidak berjalan.");
            return;
        }
        if (searching) {
            listener = null;
            pending = new Pending(fen, depth, multiPv, l);
            send("stop");
        } else {
            startSearch(fen, depth, multiPv, l);
        }
    }

    /** Hentikan pencarian yang sedang berjalan tanpa memulai yang baru. */
    public synchronized void stopSearch() {
        listener = null;
        pending = null;
        if (searching) {
            send("stop");
        }
    }

    /** Tutup proses engine. */
    public void close() {
        synchronized (this) {
            listener = null;
            pending = null;
        }
        send("stop");
        send("quit");
        alive = false;
        try {
            if (process != null && !process.waitFor(2, TimeUnit.SECONDS)) {
                process.destroy();
                if (!process.waitFor(2, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (process != null) process.destroyForcibly();
        }
    }

    private void startSearch(String fen, int depth, int multiPv, Listener l) {
        synchronized (linesLock) {
            lastLines.clear();
        }
        currentDepth = depth;
        currentMultiPv = Math.max(1, multiPv);
        listener = l;
        searching = true;
        send("setoption name MultiPV value " + currentMultiPv);
        send("position fen " + fen);
        send("go depth " + Math.max(1, depth));
    }

    private void send(String cmd) {
        synchronized (this) {
            if (writer == null) return;
            try {
                writer.write(cmd);
                writer.write('\n');
                writer.flush();
            } catch (IOException ignored) {
            }
        }
    }

    private void handleLine(String line) {
        if (line.startsWith("id name ")) {
            engineName = line.substring("id name ".length()).trim();
            return;
        }
        if (line.equals("uciok")) {
            uciLatch.countDown();
            return;
        }
        if (line.equals("readyok")) {
            readyLatch.countDown();
            return;
        }
        if (line.startsWith("info ")) {
            if (line.contains(" score ") && line.contains(" pv ")) {
                if (line.contains("lowerbound") || line.contains("upperbound")) return;
                Line ln = parseInfo(line);
                if (ln == null) return;
                List<Line> snapshot;
                synchronized (linesLock) {
                    lastLines.put(ln.multipv, ln);
                    snapshot = new ArrayList<>(lastLines.values());
                }
                Listener l = listener;
                if (l != null) l.onInfo(ln.depth, snapshot);
            }
            return;
        }
        if (line.startsWith("bestmove")) {
            String[] t = line.trim().split("\\s+");
            String bm = t.length >= 2 ? t[1] : "";
            if (bm.equals("(none)")) bm = "";

            Result r = new Result();
            r.bestMove = bm;
            synchronized (linesLock) {
                r.lines.addAll(lastLines.values());
                lastLines.clear();
            }
            for (Line ln : r.lines) {
                r.depth = Math.max(r.depth, ln.depth);
            }
            if (r.lines.isEmpty() && !bm.isEmpty()) {
                Line ln = new Line();
                ln.multipv = 1;
                ln.depth = currentDepth;
                ln.pv = bm;
                r.lines.add(ln);
                r.depth = currentDepth;
            }

            Listener l;
            Pending p;
            synchronized (this) {
                searching = false;
                l = listener;
                listener = null;
                p = pending;
                pending = null;
            }
            if (p != null) {
                startSearch(p.fen, p.depth, p.multiPv, p.listener);
            }
            if (l != null) l.onResult(r);
        }
    }

    private Line parseInfo(String line) {
        String[] t = line.split("\\s+");
        Line ln = new Line();
        boolean hasPv = false;
        for (int i = 0; i < t.length; i++) {
            switch (t[i]) {
                case "depth":
                    if (i + 1 < t.length) ln.depth = parseInt(t[++i]);
                    break;
                case "multipv":
                    if (i + 1 < t.length) ln.multipv = Math.max(1, parseInt(t[++i]));
                    break;
                case "nodes":
                    if (i + 1 < t.length) ln.nodes = parseLong(t[++i]);
                    break;
                case "nps":
                    if (i + 1 < t.length) ln.nps = parseInt(t[++i]);
                    break;
                case "score":
                    if (i + 1 < t.length) {
                        String kind = t[++i];
                        if (kind.equals("cp") && i + 1 < t.length) {
                            ln.scoreCp = parseInt(t[++i]);
                        } else if (kind.equals("mate") && i + 1 < t.length) {
                            ln.mate = true;
                            ln.mateIn = parseInt(t[++i]);
                        }
                    }
                    break;
                case "pv": {
                    StringBuilder sb = new StringBuilder();
                    for (int j = i + 1; j < t.length; j++) {
                        if (sb.length() > 0) sb.append(' ');
                        sb.append(t[j]);
                    }
                    ln.pv = sb.toString();
                    hasPv = true;
                    i = t.length;
                    break;
                }
                default:
                    break;
            }
        }
        return hasPv ? ln : null;
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private static long parseLong(String s) {
        try {
            return Long.parseLong(s.trim());
        } catch (Exception e) {
            return 0L;
        }
    }
}

package com.freebuff.chessoverlay;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Menjalankan engine di perangkat dan mengirim hasilnya ke main thread.
 * - Stockfish 19: proses lokal (lib/arm64-v8a/libstockfish.so), protokol UCI.
 * - Maia-3 5M: model ONNX di folder assets lewat ONNX Runtime.
 * Permintaan baru selalu membatalkan hasil permintaan lama.
 */
public class EngineManager {

    public static final int ENGINE_STOCKFISH = 0;
    public static final int ENGINE_MAIA = 1;
    private static final String MAIA_ASSET = "maia3-5m.fp32.onnx";

    public interface Callback {
        void onStatus(String status);

        void onInfo(int depth, List<EngineClient.Line> lines);

        void onResult(EngineClient.Result result);

        void onError(String message);
    }

    private static final String TAG = "ChessOverlay";
    private final Context ctx;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final AtomicInteger seq = new AtomicInteger();
    private volatile int activeSeq = 0;
    private EngineClient client;
    private MaiaEngine maia;
    private boolean shutDown = false;

    public EngineManager(Context context) {
        ctx = context.getApplicationContext();
    }

    private File binaryFile() {
        return new File(ctx.getApplicationInfo().nativeLibraryDir, "libstockfish.so");
    }

    public String getEngineName() {
        EngineClient c = client;
        return c == null ? "Stockfish" : c.getEngineName();
    }

    /** Siapkan Stockfish tanpa analisis. */
    public void prepare(final Callback cb) {
        final int id = seq.incrementAndGet();
        activeSeq = id;
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    ensureStarted();
                    if (id == activeSeq) postStatus(cb, "Stockfish siap");
                } catch (Exception e) {
                    if (id == activeSeq) postError(cb, message(e));
                }
            }
        });
    }

    /**
     * Analisis FEN. engineSel: ENGINE_STOCKFISH atau ENGINE_MAIA.
     * param: kedalaman (Stockfish, 1-20) atau Elo (Maia, 600-2600).
     */
    public void analyze(final String fen, final int engineSel, final int param, final int multiPv, final Callback cb) {
        final int id = seq.incrementAndGet();
        activeSeq = id;
        worker.execute(new Runnable() {
            @Override
            public void run() {
                if (id != activeSeq) return;
                try {
                    if (engineSel == ENGINE_MAIA) {
                        analyzeMaia(id, fen, param, multiPv, cb);
                    } else {
                        analyzeStockfish(id, fen, param, multiPv, cb);
                    }
                } catch (Exception e) {
                    if (id == activeSeq) postError(cb, message(e));
                }
            }
        });
    }

    private void analyzeStockfish(final int id, String fen, int depth, int multiPv, final Callback cb) throws Exception {
        ensureStarted();
        if (id != activeSeq) return;
        EngineClient c = client;
        if (c == null) {
            postError(cb, "Engine tidak tersedia.");
            return;
        }
        postStatus(cb, "Menghitung...");
        c.analyze(fen, depth, multiPv, new EngineClient.Listener() {
            @Override
            public void onInfo(int d, List<EngineClient.Line> lines) {
                if (id == activeSeq) postInfo(cb, d, lines);
            }

            @Override
            public void onResult(EngineClient.Result result) {
                if (id == activeSeq) postResult(cb, result);
            }

            @Override
            public void onError(String msg) {
                if (id == activeSeq) postError(cb, msg);
            }
        });
    }

    private void analyzeMaia(final int id, String fen, int elo, int multiPv, final Callback cb) throws Exception {
        if (maia == null) {
            postStatus(cb, "Memuat Maia-3 5M...");
            byte[] model = readAsset(MAIA_ASSET);
            if (id != activeSeq) return;
            MaiaEngine m = new MaiaEngine(model);
            m.start();
            maia = m;
            Log.i(TAG, "Maia siap");
        }
        if (id != activeSeq) return;
        postStatus(cb, "Maia menghitung...");
        EngineClient.Result r = maia.analyze(fen, elo, multiPv);
        if (id == activeSeq) postResult(cb, r);
    }

    private byte[] readAsset(String name) throws Exception {
        try (InputStream in = ctx.getAssets().open(name)) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream(22 * 1024 * 1024);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toByteArray();
        }
    }

    public void stop() {
        activeSeq = seq.incrementAndGet();
        worker.execute(new Runnable() {
            @Override
            public void run() {
                if (client != null) client.stopSearch();
            }
        });
    }

    public void shutdown() {
        shutDown = true;
        activeSeq = seq.incrementAndGet();
        worker.execute(new Runnable() {
            @Override
            public void run() {
                if (client != null) {
                    client.close();
                    client = null;
                }
                if (maia != null) {
                    maia.close();
                    maia = null;
                }
            }
        });
        worker.shutdown();
    }

    private void ensureStarted() throws Exception {
        if (shutDown) throw new IllegalStateException("Engine sudah ditutup.");
        if (client != null && client.isAlive()) return;
        File f = binaryFile();
        if (!f.exists()) {
            throw new IllegalStateException("Biner Stockfish tidak ada: " + f.getAbsolutePath());
        }
        EngineClient c = new EngineClient(f);
        c.start();
        client = c;
        Log.i(TAG, "Engine siap: " + c.getEngineName());
    }

    private String message(Exception e) {
        String m = e.getMessage();
        return (m == null || m.isEmpty()) ? e.getClass().getSimpleName() : m;
    }

    private void postStatus(final Callback cb, final String s) {
        main.post(new Runnable() {
            @Override
            public void run() {
                if (cb != null) cb.onStatus(s);
            }
        });
    }

    private void postInfo(final Callback cb, final int depth, final List<EngineClient.Line> lines) {
        main.post(new Runnable() {
            @Override
            public void run() {
                if (cb != null) cb.onInfo(depth, lines);
            }
        });
    }

    private void postResult(final Callback cb, final EngineClient.Result result) {
        main.post(new Runnable() {
            @Override
            public void run() {
                if (cb != null) cb.onResult(result);
            }
        });
    }

    private void postError(final Callback cb, final String msg) {
        main.post(new Runnable() {
            @Override
            public void run() {
                if (cb != null) cb.onError(msg);
            }
        });
    }
}

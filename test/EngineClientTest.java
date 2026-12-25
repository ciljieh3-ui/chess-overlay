import com.freebuff.chessoverlay.EngineClient;

import java.io.File;

/** Uji EngineClient di komputer memakai binary Stockfish Linux. */
public class EngineClientTest {

    public static void main(String[] args) throws Exception {
        File bin = new File(args[0]);
        String fen = "r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4";

        EngineClient c = new EngineClient(bin);
        c.start();
        System.out.println("engine=" + c.getEngineName() + " alive=" + c.isAlive());

        final EngineClient.Result[] out = new EngineClient.Result[1];
        final Object lock = new Object();
        final int[] infoCount = new int[1];

        c.analyze(fen, 12, 3, new EngineClient.Listener() {
            @Override
            public void onInfo(int depth, java.util.List<EngineClient.Line> lines) {
                infoCount[0]++;
            }

            @Override
            public void onResult(EngineClient.Result r) {
                synchronized (lock) {
                    out[0] = r;
                    lock.notifyAll();
                }
            }

            @Override
            public void onError(String message) {
                System.out.println("ERR " + message);
            }
        });
        synchronized (lock) {
            long end = System.currentTimeMillis() + 30000;
            while (out[0] == null && System.currentTimeMillis() < end) lock.wait(200);
        }
        if (out[0] == null) throw new IllegalStateException("Tidak ada hasil dalam 30 detik");
        System.out.println("info events=" + infoCount[0]);
        System.out.println("bestmove=" + out[0].bestMove + " depth=" + out[0].depth + " lines=" + out[0].lines.size());
        for (EngineClient.Line ln : out[0].lines) {
            System.out.println("  multipv=" + ln.multipv + " depth=" + ln.depth + " eval=" + ln.evalText()
                    + " move=" + ln.firstMove() + " pv=" + ln.pv);
        }
        if (out[0].bestMove.isEmpty()) throw new IllegalStateException("bestmove kosong");

        // Uji batal: mulai analisis dalam, lalu segera minta analisis dangkal.
        out[0] = null;
        EngineClient.Listener sink = new EngineClient.Listener() {
            @Override public void onInfo(int depth, java.util.List<EngineClient.Line> lines) { }
            @Override public void onResult(EngineClient.Result r) { }
            @Override public void onError(String message) { }
        };
        c.analyze(fen, 30, 1, sink);
        Thread.sleep(300);
        c.analyze("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", 8, 1, new EngineClient.Listener() {
            @Override public void onInfo(int depth, java.util.List<EngineClient.Line> lines) { }
            @Override public void onResult(EngineClient.Result r) {
                synchronized (lock) {
                    out[0] = r;
                    lock.notifyAll();
                }
            }
            @Override public void onError(String message) { }
        });
        synchronized (lock) {
            long end = System.currentTimeMillis() + 30000;
            while (out[0] == null && System.currentTimeMillis() < end) lock.wait(200);
        }
        if (out[0] == null) throw new IllegalStateException("Hasil kedua tidak datang");
        System.out.println("second bestmove=" + out[0].bestMove + " eval=" + out[0].best().evalText()
                + " pv=" + out[0].best().pv);
        c.close();
        Thread.sleep(300);
        System.out.println("alive after close=" + c.isAlive());
        System.out.println("OK");
    }
}

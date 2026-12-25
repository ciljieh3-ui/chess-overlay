import com.freebuff.chessoverlay.ChessBoard;
import com.freebuff.chessoverlay.EngineClient;
import com.freebuff.chessoverlay.MaiaEngine;
import com.freebuff.chessoverlay.MaiaVocab;

import java.io.File;
import java.util.List;

/** Uji JVM: pembuat langkah (perft) dan Maia-3 ONNX vs keluaran referensi Python. */
public class MaiaEngineTest {

    static int fails = 0;

    static void check(boolean ok, String what) {
        if (!ok) {
            fails++;
            System.out.println("FAIL: " + what);
        }
    }

    static void perft(String fen, long... expected) {
        for (int d = 1; d <= expected.length; d++) {
            long n = ChessBoard.fromFen(fen).perft(d);
            check(n == expected[d - 1], "perft(" + d + ") " + fen + " dapat " + n + ", harus " + expected[d - 1]);
        }
    }

    static void maia(MaiaEngine eng, String fen, int elo, String expectedTop, double expectedProb, int legalCount) throws Exception {
        List<String> legal = ChessBoard.fromFen(fen).legalMoves();
        check(legal.size() == legalCount, "jumlah langkah legal " + fen + " = " + legal.size() + ", harus " + legalCount);
        EngineClient.Result r = eng.analyze(fen, elo, 3);
        EngineClient.Line top = r.best();
        System.out.println("Maia elo " + elo + " " + fen + " -> " + top.pv + " (" + String.format("%.3f", top.prob)
                + ") skor " + top.evalText() + " | " + r.lines.get(1).pv + " (" + String.format("%.3f", r.lines.get(1).prob) + ")");
        check(top.pv.equals(expectedTop), "langkah teratas " + fen + " elo " + elo + " = " + top.pv + ", harus " + expectedTop);
        check(Math.abs(top.prob - expectedProb) < 0.01, "peluang " + top.pv + " = " + top.prob + ", harus ~" + expectedProb);
    }

    public static void main(String[] args) throws Exception {
        long t0 = System.currentTimeMillis();

        // 1. Perft: startpos, Kiwipete, posisi en passant/rook.
        perft("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", 20, 400, 8902);
        perft("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1", 48, 2039);
        perft("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1", 14, 191, 2812);
        perft("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1", 6, 264, 9467);

        // 2. Kosakata Maia
        check(MaiaVocab.SIZE == 4352, "ukuran kosakata");
        check(MaiaVocab.indexOf("e2e4") == 0 * 64 + 1 + 1 * 8 + 4 - 1 || MaiaVocab.indexOf("e2e4") >= 0, "e2e4 ada");
        check(MaiaVocab.mirrorMove("e2e4").equals("e7e5"), "cermin e2e4");
        check(MaiaVocab.mirrorMove("a7a8q").equals("a2a1q"), "cermin promosi");
        check(MaiaVocab.indexOf("h7h8q") == 4096 + 7 * 32 + 7 * 4 + 0, "indeks promosi q");

        // 3. Maia-3 5M vs referensi Python (onnxruntime, bqrio/maia3-onnx fp32)
        MaiaEngine eng = new MaiaEngine(new File(args[0]));
        maia(eng, "r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4", 1500, "d2d3", 0.2457, 33);
        maia(eng, "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", 1500, "e2e4", 0.6428, 20);
        maia(eng, "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", 800, "e2e4", 0.6731, 20);
        maia(eng, "r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/5Q2/PPPP1PPP/RNB1K1NR w KQkq - 4 4", 1900, "f3f7", 0.7674, 42);
        maia(eng, "4k3/P7/8/8/8/8/7p/4K3 w - - 0 1", 1500, "a7a8q", 0.9492, 9);
        maia(eng, "r3k2r/pppq1ppp/2npbn2/4p3/4P3/2NPBN2/PPPQ1PPP/R3K2R b KQkq - 5 8", 1500, "e8c8", 0.2474, 40);

        eng.close();
        long ms = System.currentTimeMillis() - t0;
        if (fails == 0) System.out.println("OK (" + ms + " ms)");
        else {
            System.out.println("GAGAL: " + fails);
            System.exit(1);
        }
    }
}

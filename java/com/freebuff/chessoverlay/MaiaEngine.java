package com.freebuff.chessoverlay;

import java.io.File;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

/**
 * Engine Maia-3 (5M) dari CSSLab, model ONNX, jalan sepenuhnya di perangkat
 * lewat ONNX Runtime. Maia bukan mesin pencari: ia memilih langkah yang paling
 * mirip langkah manusia pada Elo tertentu. Satu panggilan = satu langkah
 * (depth 1), skor diambil dari peluang menang-kalah (WDL).
 */
public class MaiaEngine {

    public static final String NAME = "Maia-3 5M";
    public static final int MIN_ELO = 600;
    public static final int MAX_ELO = 2600;

    private final byte[] modelBytes;
    private final File modelFile;
    private OrtEnvironment env;
    private OrtSession session;

    public MaiaEngine(File modelFile) {
        this.modelBytes = null;
        this.modelFile = modelFile;
    }

    public MaiaEngine(byte[] modelBytes) {
        this.modelBytes = modelBytes;
        this.modelFile = null;
    }

    public boolean isReady() {
        return session != null;
    }

    public void start() throws Exception {
        if (session != null) return;
        env = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
        try {
            opts.setIntraOpNumThreads(2);
        } catch (Throwable ignored) {
        }
        try {
            opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
        } catch (Throwable ignored) {
        }
        if (modelBytes != null) {
            session = env.createSession(modelBytes, opts);
        } else {
            session = env.createSession(modelFile.getAbsolutePath(), opts);
        }
    }

    public void close() {
        try {
            if (session != null) session.close();
        } catch (Exception ignored) {
        }
        session = null;
    }

    /** Hitung multiPv langkah teratas untuk FEN pada Elo tertentu. */
    public EngineClient.Result analyze(String fen, int elo, int multiPv) throws Exception {
        start();
        ChessBoard board = ChessBoard.fromFen(fen);
        List<String> legal = board.legalMoves();
        EngineClient.Result res = new EngineClient.Result();
        res.depth = 1;
        if (legal.isEmpty()) {
            res.bestMove = "";
            return res;
        }

        float[] tokens = MaiaTokenizer.tokenize(board, null);
        float[] eloArr = {(float) Math.max(0, Math.min(5000, elo))};
        long[] tokShape = {1, 64, MaiaTokenizer.PLANES};
        long[] eloShape = {1};

        float[] logits;
        float[] value;
        try (OnnxTensor tTok = OnnxTensor.createTensor(env, FloatBuffer.wrap(tokens), tokShape);
             OnnxTensor tSelf = OnnxTensor.createTensor(env, FloatBuffer.wrap(new float[]{eloArr[0]}), eloShape);
             OnnxTensor tOppo = OnnxTensor.createTensor(env, FloatBuffer.wrap(new float[]{eloArr[0]}), eloShape)) {
            Map<String, OnnxTensor> inputs = new LinkedHashMap<>();
            inputs.put("tokens", tTok);
            inputs.put("elo_self", tSelf);
            inputs.put("elo_oppo", tOppo);
            try (OrtSession.Result out = session.run(inputs)) {
                logits = ((float[][]) out.get(0).getValue())[0];
                value = ((float[][]) out.get(1).getValue())[0];
            }
        }

        boolean white = board.turn() == ChessBoard.WHITE;
        int n = legal.size();
        int[] idx = new int[n];
        String[] moves = new String[n];
        float[] ls = new float[n];
        int cnt = 0;
        float maxLogit = -Float.MAX_VALUE;
        for (String m : legal) {
            String key = white ? m : MaiaVocab.mirrorMove(m);
            int i = MaiaVocab.indexOf(key);
            if (i < 0) continue;
            idx[cnt] = i;
            moves[cnt] = m;
            ls[cnt] = logits[i];
            if (ls[cnt] > maxLogit) maxLogit = ls[cnt];
            cnt++;
        }
        if (cnt == 0) {
            res.bestMove = "";
            return res;
        }

        double sum = 0;
        double[] probs = new double[cnt];
        for (int i = 0; i < cnt; i++) {
            probs[i] = Math.exp(ls[i] - maxLogit);
            sum += probs[i];
        }

        // Nilai [kalah, seri, menang] dari sudut pandang sisi yang melangkah.
        float vmax = Math.max(value[0], Math.max(value[1], value[2]));
        double l = Math.exp(value[0] - vmax);
        double d = Math.exp(value[1] - vmax);
        double w = Math.exp(value[2] - vmax);
        double tot = l + d + w;
        int scoreCp = (int) Math.round(((w - l) / tot) * 1000.0);

        Integer[] order = new Integer[cnt];
        for (int i = 0; i < cnt; i++) order[i] = i;
        Arrays.sort(order, (a, b) -> {
            int c = Float.compare(ls[b], ls[a]);
            return c != 0 ? c : moves[a].compareTo(moves[b]);
        });

        int k = Math.min(Math.max(1, multiPv), cnt);
        for (int rank = 0; rank < k; rank++) {
            int i = order[rank];
            EngineClient.Line ln = new EngineClient.Line();
            ln.multipv = rank + 1;
            ln.depth = 1;
            ln.scoreCp = scoreCp;
            ln.pv = moves[i];
            ln.prob = probs[i] / sum;
            res.lines.add(ln);
        }
        res.bestMove = moves[order[0]];
        return res;
    }
}

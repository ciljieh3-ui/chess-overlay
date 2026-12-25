package com.freebuff.chessoverlay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import java.util.List;

/**
 * Layanan jendela mengambang: tombol bulat yang bisa digeser, panel pilihan,
 * lapisan gambar panah/kotak, dan Stockfish lewat protokol UCI.
 * Fase ini masih menganalisis satu FEN contoh di papan contoh, belum membaca
 * papan chess.com.
 */
public class OverlayService extends Service {

    public static final String CHANNEL_ID = "chess_overlay";
    private static final int NOTIFICATION_ID = 1;
    private static final int FG_TYPE_SPECIAL_USE = 1073741824; // FOREGROUND_SERVICE_TYPE_SPECIAL_USE (API 34)

    /** Posisi contoh: Italia, putih akan langkah. */
    public static final String DEMO_FEN = "r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4";

    private WindowManager wm;
    private OverlaySettings settings;
    private EngineManager engine;

    private BubbleView bubble;
    private PanelView panel;
    private PreviewOverlayView previewView;

    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams panelParams;
    private WindowManager.LayoutParams previewParams;

    private boolean bubbleAdded = false;
    private boolean panelAdded = false;
    private boolean previewAdded = false;
    private boolean demoOn = false;

    private int analyzedDepth = -1;
    private int analyzedLines = -1;
    private int analyzedEngine = -1;
    private int analyzedElo = -1;

    private int screenW;
    private int screenH;
    private int bubbleSize;
    private int panelW;

    @Override
    public void onCreate() {
        super.onCreate();
        settings = new OverlaySettings(this);
        engine = new EngineManager(this);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        refreshScreenSize();
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Izin tampil di atas aplikasi lain belum aktif.", Toast.LENGTH_LONG).show();
            stopSelf();
            return START_NOT_STICKY;
        }
        Notification n = buildNotification();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, n, FG_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, n);
        }
        if (!bubbleAdded) {
            addPreviewLayer();
            addBubble();
        }
        return START_STICKY;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        refreshScreenSize();
        if (bubbleAdded && bubbleParams != null) {
            bubbleParams.x = clamp(bubbleParams.x, 0, Math.max(0, screenW - bubbleSize));
            bubbleParams.y = clamp(bubbleParams.y, 0, Math.max(0, screenH - bubbleSize));
            try {
                wm.updateViewLayout(bubble, bubbleParams);
            } catch (Exception ignored) {
            }
        }
        if (panelAdded) {
            hidePanel();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (engine != null) engine.shutdown();
        if (panelAdded) {
            try {
                wm.removeView(panel);
            } catch (Exception ignored) {
            }
            panelAdded = false;
        }
        if (bubbleAdded) {
            try {
                wm.removeView(bubble);
            } catch (Exception ignored) {
            }
            bubbleAdded = false;
        }
        if (previewAdded) {
            try {
                wm.removeView(previewView);
            } catch (Exception ignored) {
            }
            previewAdded = false;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    // ---------- Lapisan gambar ----------

    private void addPreviewLayer() {
        previewView = new PreviewOverlayView(this);
        previewView.setMode(settings.getMode());
        previewView.setVisibility(View.INVISIBLE);
        previewParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        previewParams.gravity = Gravity.TOP | Gravity.START;
        wm.addView(previewView, previewParams);
        previewAdded = true;
    }

    // ---------- Tombol bulat ----------

    private void addBubble() {
        bubble = new BubbleView(this);
        bubbleParams = new WindowManager.LayoutParams(
                bubbleSize, bubbleSize,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = dp(6);
        bubbleParams.y = Math.max(dp(60), screenH / 3);

        final float slop = dp(8);
        final float[] down = new float[2];
        final int[] start = new int[2];
        final boolean[] moved = new boolean[1];

        bubble.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        down[0] = e.getRawX();
                        down[1] = e.getRawY();
                        start[0] = bubbleParams.x;
                        start[1] = bubbleParams.y;
                        moved[0] = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - down[0];
                        float dy = e.getRawY() - down[1];
                        if (!moved[0] && (Math.abs(dx) > slop || Math.abs(dy) > slop)) {
                            moved[0] = true;
                            hidePanel();
                        }
                        if (moved[0]) {
                            bubbleParams.x = clamp(start[0] + (int) dx, 0, Math.max(0, screenW - bubbleSize));
                            bubbleParams.y = clamp(start[1] + (int) dy, 0, Math.max(0, screenH - bubbleSize));
                            try {
                                wm.updateViewLayout(bubble, bubbleParams);
                            } catch (Exception ignored) {
                            }
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (!moved[0]) togglePanel();
                        return true;
                }
                return false;
            }
        });

        wm.addView(bubble, bubbleParams);
        bubbleAdded = true;
    }

    // ---------- Panel ----------

    private void togglePanel() {
        if (panelAdded) {
            hidePanel();
        } else {
            showPanel();
        }
    }

    private void showPanel() {
        if (panel == null) {
            panel = PanelView.create(this, settings, new PanelView.Listener() {
                @Override
                public void onSettingsChanged() {
                    if (previewView != null) previewView.setMode(settings.getMode());
                    if (!demoOn) return;
                    int eng = settings.getEngine();
                    boolean engineChanged = analyzedEngine != eng;
                    boolean paramChanged = eng == EngineManager.ENGINE_MAIA
                            ? analyzedElo != settings.getMaiaElo()
                            : analyzedDepth != settings.getDepth();
                    if (engineChanged || paramChanged || analyzedLines != settings.getLines()) {
                        analyzeDemo();
                    }
                }

                @Override
                public void onClose() {
                    hidePanel();
                }

                @Override
                public void onPreviewToggled(boolean show) {
                    setDemo(show);
                }
            });
        }
        refreshScreenSize();
        if (bubbleParams == null) return;

        panelParams = new WindowManager.LayoutParams(
                panelW, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.TOP | Gravity.START;

        // Ukur tinggi isi panel; batasi agar muat di layar pendek (isi bisa digulir).
        try {
            panel.measure(View.MeasureSpec.makeMeasureSpec(panelW, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int desiredH = panel.getMeasuredHeight();
            panelParams.height = Math.min(desiredH > 0 ? desiredH : dialogMaxHeight(), dialogMaxHeight());
        } catch (Exception e) {
            panelParams.height = WindowManager.LayoutParams.WRAP_CONTENT;
        }

        int x = bubbleParams.x + bubbleSize + dp(8);
        if (x + panelW > screenW - dp(4)) {
            x = bubbleParams.x - panelW - dp(8);
        }
        panelParams.x = clamp(x, dp(4), Math.max(dp(4), screenW - panelW - dp(4)));
        int panelH = panelParams.height > 0 ? panelParams.height : dp(460);
        panelParams.y = clamp(bubbleParams.y, dp(4), Math.max(dp(4), screenH - panelH - dp(8)));

        try {
            wm.addView(panel, panelParams);
            panelAdded = true;
            bubble.setActive(true);
        } catch (Exception e) {
            panelAdded = false;
        }
    }

    private void hidePanel() {
        if (panelAdded) {
            try {
                wm.removeView(panel);
            } catch (Exception ignored) {
            }
            panelAdded = false;
        }
        if (bubble != null) bubble.setActive(demoOn);
    }

    // ---------- Analisis contoh ----------

    private void setDemo(boolean show) {
        demoOn = show;
        if (previewView == null) return;
        if (show) {
            previewView.setVisibility(View.VISIBLE);
            analyzeDemo();
        } else {
            engine.stop();
            previewView.setVisibility(View.INVISIBLE);
            if (panel != null) panel.setEngineStatus("Engine: dijeda");
        }
    }

    private int dialogMaxHeight() {
        return Math.max(dp(200), screenH - dp(16));
    }

    private void analyzeDemo() {
        if (!demoOn || previewView == null) return;
        int engineSel = settings.getEngine();
        int elo = settings.getMaiaElo();
        int depth = settings.getDepth();
        analyzedEngine = engineSel;
        analyzedElo = elo;
        analyzedDepth = depth;
        analyzedLines = settings.getLines();
        final boolean maiaSel = engineSel == EngineManager.ENGINE_MAIA;
        final int usedElo = elo;
        final String engineName = maiaSel ? MaiaEngine.NAME : "Stockfish";

        previewView.setMode(settings.getMode());
        previewView.setFen(DEMO_FEN);
        previewView.setLines(null);
        previewView.setStatus("Menyiapkan " + engineName + "...");
        if (panel != null) panel.setEngineStatus("Engine: menyiapkan " + engineName + "...");

        engine.analyze(DEMO_FEN, engineSel, maiaSel ? elo : depth, analyzedLines, new EngineManager.Callback() {
            @Override
            public void onStatus(String status) {
                if (!demoOn) return;
                if (!maiaSel) previewView.setStatus(status);
                if (panel != null) panel.setEngineStatus("Engine: " + status);
            }

            @Override
            public void onInfo(int depth, List<EngineClient.Line> lines) {
                if (!demoOn || maiaSel) return;
                String s = "Menghitung... depth " + depth;
                previewView.setLines(lines);
                previewView.setStatus(s);
                if (panel != null) panel.setEngineStatus(s);
            }

            @Override
            public void onResult(EngineClient.Result result) {
                if (!demoOn) return;
                if (result.lines.isEmpty()) {
                    previewView.setStatus("Tidak ada langkah dari engine.");
                    if (panel != null) panel.setEngineStatus("Engine: tidak ada langkah");
                    return;
                }
                EngineClient.Line best = result.best();
                String txt;
                if (maiaSel) {
                    String pct = Math.round(best.prob * 100) + "%";
                    txt = MaiaEngine.NAME + " \u00B7 Elo " + usedElo + " \u00B7 skor " + best.evalText()
                            + " \u00B7 " + result.bestMove + " (" + pct + ")";
                    if (panel != null) {
                        panel.setEngineStatus("Hasil: " + result.bestMove + " (" + pct + "), skor "
                                + best.evalText() + ", Maia Elo " + usedElo);
                    }
                } else {
                    txt = engine.getEngineName() + " \u00B7 depth " + result.depth
                            + " \u00B7 " + best.evalText() + " \u00B7 " + result.bestMove;
                    if (panel != null) {
                        panel.setEngineStatus("Hasil: " + best.evalText() + ", langkah " + result.bestMove
                                + " (depth " + result.depth + ")");
                    }
                }
                previewView.setLines(result.lines);
                previewView.setStatus(txt);
            }

            @Override
            public void onError(String message) {
                if (!demoOn) return;
                previewView.setStatus("Error: " + message);
                if (panel != null) panel.setEngineStatus("Error: " + message);
            }
        });
    }

    // ---------- Notifikasi ----------

    private void createChannel() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Jendela mengambang", NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("Menjaga jendela Chess Overlay tetap aktif.");
        nm.createNotificationChannel(ch);
    }

    private Notification buildNotification() {
        Intent i = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_search)
                .setContentTitle("Chess Overlay aktif")
                .setContentText("Ketuk untuk membuka pengaturan.")
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    private void refreshScreenSize() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        screenW = dm.widthPixels;
        screenH = dm.heightPixels;
        bubbleSize = dp(56);
        panelW = Math.min(dp(300), screenW - dp(24));
    }

    private int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}

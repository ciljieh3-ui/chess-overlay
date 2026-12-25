package com.freebuff.chessoverlay;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Pengaturan awal: izin overlay, lalu mulai/hentikan jendela mengambang. */
public class MainActivity extends Activity {

    private TextView status;
    private Button startButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildUi());
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        box.setPadding(pad, pad, pad, pad);
        scroll.addView(box);

        TextView title = new TextView(this);
        title.setText("Chess Overlay - Fase 4");
        title.setTextSize(22);
        title.setPadding(0, 0, 0, dp(10));
        box.addView(title);

        TextView intro = new TextView(this);
        intro.setText("Jendela mengambang dengan engine Stockfish 19 dan Maia-3 5M (model gaya manusia, Elo 600-2600), keduanya jalan offline di HP. Panel bisa menganalisis satu posisi FEN contoh dan menggambar panah langkah terbaik. Belum membaca papan chess.com.");
        intro.setTextSize(15);
        intro.setPadding(0, 0, 0, dp(16));
        box.addView(intro);

        Button permButton = new Button(this);
        permButton.setText("1. Izinkan Tampil di Atas Aplikasi Lain");
        permButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
                try {
                    startActivity(i);
                } catch (Exception e) {
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
                }
            }
        });
        box.addView(permButton);

        startButton = new Button(this);
        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Settings.canDrawOverlays(MainActivity.this)) {
                    refresh();
                    return;
                }
                Intent svc = new Intent(MainActivity.this, OverlayService.class);
                startForegroundService(svc);
                status.setText("Jendela mengambang dimulai. Tombol bulat ada di tepi kiri layar.");
            }
        });
        box.addView(startButton);

        Button stopButton = new Button(this);
        stopButton.setText("Hentikan Jendela Mengambang");
        stopButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopService(new Intent(MainActivity.this, OverlayService.class));
                refresh();
            }
        });
        box.addView(stopButton);

        TextView statusTitle = new TextView(this);
        statusTitle.setText("Status");
        statusTitle.setTextSize(18);
        statusTitle.setPadding(0, dp(20), 0, dp(6));
        box.addView(statusTitle);

        status = new TextView(this);
        status.setTextSize(14);
        box.addView(status);

        TextView help = new TextView(this);
        help.setText("\nCara pakai:\n"
                + "1. Tekan tombol izin, lalu aktifkan \"Chess Overlay\" di daftar aplikasi.\n"
                + "2. Kembali ke sini, tekan mulai. Tombol bulat dengan lambang kuda muncul di layar.\n"
                + "3. Buka aplikasi lain (mis. chess.com). Geser tombol bulat ke posisi yang nyaman.\n"
                + "4. Ketuk tombol bulat untuk membuka panel. Pilih tampilan, engine (Stockfish 19 atau Maia-3 5M), Elo Maia, gaya pemain, jumlah langkah, dan kedalaman Stockfish. Tekan \"Analisis FEN contoh\" untuk melihat papan contoh dengan panah hijau langkah terbaik.\n"
                + "5. Ketuk tombol bulat lagi atau \"Tutup\" untuk menutup panel.\n\n"
                + "Peringatan: alat ini untuk latihan dan analisis. Jangan dipakai saat game live di chess.com.\n");
        help.setTextSize(14);
        box.addView(help);

        TextView safetyTitle = new TextView(this);
        safetyTitle.setText("\nTanda keamanan fitur (perkiraan)");
        safetyTitle.setTextSize(18);
        safetyTitle.setPadding(0, dp(10), 0, dp(6));
        box.addView(safetyTitle);

        for (int i = 0; i < Safety.FEATURE.length; i++) {
            TextView row = new TextView(this);
            boolean ok = Safety.LEVEL[i].startsWith("100") || Safety.LEVEL[i].startsWith("95");
            row.setText("\u2022 " + Safety.FEATURE[i] + "\n   " + Safety.LEVEL[i] + " - " + Safety.REASON[i]);
            row.setTextSize(13);
            row.setTextColor(Color.parseColor(ok ? "#FF1B5E20" : "#FF9A3412"));
            row.setPadding(0, dp(4), 0, dp(4));
            box.addView(row);
        }
        TextView safetyNote = new TextView(this);
        safetyNote.setText("\n" + Safety.NOTE);
        safetyNote.setTextSize(12);
        safetyNote.setTextColor(Color.parseColor("#FF666666"));
        box.addView(safetyNote);

        return scroll;
    }

    private void refresh() {
        boolean canOverlay = Settings.canDrawOverlays(this);
        startButton.setText("2. Mulai Jendela Mengambang");
        status.setText("Izin tampil di atas aplikasi lain: " + (canOverlay ? "AKTIF" : "BELUM AKTIF"));
        status.setTextColor(canOverlay ? Color.parseColor("#FF1B7F3B") : Color.parseColor("#FFB3261E"));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}

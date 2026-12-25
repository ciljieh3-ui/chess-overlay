package com.freebuff.chessoverlay;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

/**
 * Panel pilihan di jendela mengambang. Isinya ada di dalam ScrollView supaya
 * tetap bisa digulir di layar pendek.
 */
public class PanelView extends ScrollView {

    public interface Listener {
        void onSettingsChanged();

        void onClose();

        void onPreviewToggled(boolean show);
    }

    public static final String[] ENGINES = {"Stockfish 19 (terkuat)", "Maia-3 5M (gaya manusia)"};
    public static final String[] ELO_LABELS = {"600", "800", "1000", "1200", "1400", "1500", "1600", "1800", "2000", "2200", "2400", "2600"};
    private static final int[] ELO_VALUES = {600, 800, 1000, 1200, 1400, 1500, 1600, 1800, 2000, 2200, 2400, 2600};

    private final OverlaySettings settings;
    private final Listener listener;
    private final LinearLayout content;
    private final int[] modeIds = new int[3];
    private final TextView playerDesc;
    private final TextView typeDesc;
    private final TextView engineStatus;
    private final Button previewButton;
    private boolean previewOn = false;

    public static PanelView create(Context context, OverlaySettings settings, Listener listener) {
        return new PanelView(context, settings, listener);
    }

    private PanelView(Context context, OverlaySettings settings, Listener listener) {
        super(context);
        this.settings = settings;
        this.listener = listener;

        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(14);
        content.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#F7F7F2"));
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), Color.parseColor("#FFBDBDBD"));
        content.setBackground(bg);
        addView(content, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        // Judul + tombol tutup
        LinearLayout titleRow = new LinearLayout(context);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(context);
        title.setText("Bantuan Latihan");
        title.setTextSize(17);
        title.setTextColor(Color.parseColor("#FF111111"));
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleRow.addView(title, tp);
        Button close = new Button(context);
        close.setText("Tutup");
        close.setAllCaps(false);
        close.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onClose();
            }
        });
        titleRow.addView(close, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        content.addView(titleRow);

        addLabel("Tampilan langkah");
        RadioGroup group = new RadioGroup(context);
        group.setOrientation(LinearLayout.HORIZONTAL);
        String[] modes = {"Panah", "Kotak", "Keduanya"};
        for (int i = 0; i < 3; i++) {
            RadioButton rb = new RadioButton(context);
            rb.setText(modes[i]);
            rb.setTextColor(Color.parseColor("#FF111111"));
            rb.setTextSize(14);
            rb.setId(View.generateViewId());
            modeIds[i] = rb.getId();
            group.addView(rb);
        }
        group.check(modeIds[settings.getMode()]);
        group.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup g, int checkedId) {
                for (int i = 0; i < 3; i++) {
                    if (modeIds[i] == checkedId) {
                        settings.setMode(i);
                        listener.onSettingsChanged();
                        return;
                    }
                }
            }
        });
        content.addView(group);

        addLabel("Engine");
        Spinner engineSpinner = makeSpinner(ENGINES, clamp(settings.getEngine(), 0, ENGINES.length - 1));
        content.addView(engineSpinner);
        engineSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                settings.setEngine(position);
                listener.onSettingsChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        addLabel("Kekuatan Maia (Elo) - hanya untuk Maia");
        Spinner eloSpinner = makeSpinner(ELO_LABELS, eloIndex(settings.getMaiaElo()));
        content.addView(eloSpinner);
        eloSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                settings.setMaiaElo(ELO_VALUES[position]);
                listener.onSettingsChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        addLabel("Gaya pemain top dunia");
        Spinner playerSpinner = makeSpinner(Styles.PLAYERS, clamp(settings.getPlayer(), 0, Styles.PLAYERS.length - 1));
        playerDesc = new TextView(context);
        playerDesc.setTextSize(12);
        playerDesc.setTextColor(Color.parseColor("#FF555555"));
        playerDesc.setText(Styles.PLAYER_DESC[clamp(settings.getPlayer(), 0, Styles.PLAYER_DESC.length - 1)]);
        playerDesc.setPadding(0, 0, 0, dp(4));
        content.addView(playerSpinner);
        content.addView(playerDesc);
        playerSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                settings.setPlayer(position);
                playerDesc.setText(Styles.PLAYER_DESC[clamp(position, 0, Styles.PLAYER_DESC.length - 1)]);
                listener.onSettingsChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        addLabel("Jenis gaya main");
        Spinner typeSpinner = makeSpinner(Styles.TYPES, clamp(settings.getType(), 0, Styles.TYPES.length - 1));
        typeDesc = new TextView(context);
        typeDesc.setTextSize(12);
        typeDesc.setTextColor(Color.parseColor("#FF555555"));
        typeDesc.setText(Styles.TYPE_DESC[clamp(settings.getType(), 0, Styles.TYPE_DESC.length - 1)]);
        typeDesc.setPadding(0, 0, 0, dp(4));
        content.addView(typeSpinner);
        content.addView(typeDesc);
        typeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                settings.setType(position);
                typeDesc.setText(Styles.TYPE_DESC[clamp(position, 0, Styles.TYPE_DESC.length - 1)]);
                listener.onSettingsChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        addLabel("Jumlah pilihan langkah");
        String[] lines = {"1 langkah", "2 langkah", "3 langkah"};
        Spinner lineSpinner = makeSpinner(lines, clamp(settings.getLines() - 1, 0, 2));
        content.addView(lineSpinner);
        lineSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                settings.setLines(position + 1);
                listener.onSettingsChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        addLabel("Kedalaman Stockfish (1-20)");
        String[] depths = new String[20];
        for (int i = 0; i < 20; i++) depths[i] = String.valueOf(i + 1);
        Spinner depthSpinner = makeSpinner(depths, clamp(settings.getDepth() - 1, 0, 19));
        content.addView(depthSpinner);
        depthSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                settings.setDepth(position + 1);
                listener.onSettingsChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Tombol analisis contoh
        previewButton = new Button(context);
        previewButton.setAllCaps(false);
        previewButton.setText("Analisis FEN contoh: mati");
        previewButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                previewOn = !previewOn;
                previewButton.setText(previewOn ? "Analisis FEN contoh: aktif" : "Analisis FEN contoh: mati");
                listener.onPreviewToggled(previewOn);
            }
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(10);
        content.addView(previewButton, bp);

        engineStatus = new TextView(context);
        engineStatus.setTextSize(12);
        engineStatus.setTextColor(Color.parseColor("#FF1B5E20"));
        engineStatus.setText("Engine: belum dipakai");
        engineStatus.setPadding(0, dp(6), 0, 0);
        content.addView(engineStatus);

        // Tanda keamanan fitur yang sedang dipakai
        TextView badge = new TextView(context);
        badge.setText("Keamanan fitur ini: 100% aman\nHanya papan contoh offline. Tidak menyentuh chess.com.");
        badge.setTextSize(12);
        badge.setTextColor(Color.parseColor("#FF1B5E20"));
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setPadding(dp(8), dp(6), dp(8), dp(6));
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setColor(Color.parseColor("#FFE3F3E6"));
        badgeBg.setCornerRadius(dp(8));
        badgeBg.setStroke(dp(1), Color.parseColor("#FF9CCC9F"));
        badge.setBackground(badgeBg);
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        badgeLp.topMargin = dp(10);
        content.addView(badge, badgeLp);

        TextView hint = new TextView(context);
        hint.setText("Papan contoh di tengah layar memakai FEN tetap. Belum membaca papan chess.com. Hanya untuk latihan, jangan dipakai di game live. Angka keamanan adalah perkiraan, bukan jaminan.");
        hint.setTextSize(11);
        hint.setTextColor(Color.parseColor("#FF666666"));
        hint.setPadding(0, dp(6), 0, 0);
        content.addView(hint);
    }

    /** Status engine untuk ditampilkan di panel. */
    public void setEngineStatus(String text) {
        engineStatus.setText(text);
    }

    private static int eloIndex(int elo) {
        int best = 0;
        int diff = Integer.MAX_VALUE;
        for (int i = 0; i < ELO_VALUES.length; i++) {
            int d = Math.abs(ELO_VALUES[i] - elo);
            if (d < diff) {
                diff = d;
                best = i;
            }
        }
        return best;
    }

    private Spinner makeSpinner(String[] items, int selected) {
        Spinner spinner = new Spinner(getContext());
        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(selected, false);
        return spinner;
    }

    private void addLabel(String text) {
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTextColor(Color.parseColor("#FF333333"));
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, dp(8), 0, dp(2));
        content.addView(tv);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}

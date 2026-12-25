package com.freebuff.chessoverlay;

/** Daftar tingkat keamanan fitur (perkiraan, bukan jaminan). */
public class Safety {

    public static final String NOTE = "Angka persen adalah perkiraan. Bukan jaminan. Keputusan akhir ada di pihak chess.com.";

    /** Nama fitur. */
    public static final String[] FEATURE = {
            "Analisis posisi contoh (offline, sekarang)",
            "Baca papan chess.com untuk puzzle / review setelah game (rencana)",
            "Gaya main pemain top di latihan offline (rencana)",
            "Overlay pasif saat game live, tanpa saran langkah",
            "Overlay + panah saran langkah saat game live (komputer)"
    };

    /** Perkiraan persen aman. */
    public static final String[] LEVEL = {
            "100% aman",
            "95% aman",
            "100% aman",
            "70% aman",
            "0% aman"
    };

    /** Alasan singkat. */
    public static final String[] REASON = {
            "Tidak membaca atau menulis apa pun ke chess.com.",
            "Hanya membaca tampilan di luar permainan. Masih bisa melanggar aturan bila dipakai saat game live.",
            "Engine lokal, tidak ada hubungan dengan akun chess.com.",
            "Tidak memberi langkah, tetapi overlay dan izin aksesibilitas tetap bisa dicurigai.",
            "Chess.com melarang bantuan mesin saat game live. Risiko banned sangat tinggi."
    };
}

package com.freebuff.chessoverlay;

/** Daftar gaya main yang bisa dipilih di panel. */
public class Styles {

    public static final String[] PLAYERS = {
            "Tanpa gaya pemain",
            "Magnus Carlsen",
            "Garry Kasparov",
            "Bobby Fischer",
            "Mikhail Tal",
            "José Raúl Capablanca",
            "Tigran Petrosian",
            "Judit Polgár",
            "Hikaru Nakamura"
    };

    public static final String[] PLAYER_DESC = {
            "Pilih untuk mematikan gaya pemain.",
            "Posisional, endgame sangat kuat, jarang blunder.",
            "Agresif, serangan raja, inisiatif.",
            "Presisi, akurat, sederhana.",
            "Pengorbanan, serangan, taktis.",
            "Bersih, sederhana, endgame halus.",
            "Bertahan, pencegahan, sabar.",
            "Taktis, agresif, menyerang.",
            "Cepat, taktis, kreatif."
    };

    public static final String[] TYPES = {
            "Tidak ada",
            "Agresif",
            "Posisional",
            "Bertahan",
            "Taktis",
            "Endgame"
    };

    public static final String[] TYPE_DESC = {
            "Tanpa jenis gaya tambahan.",
            "Mencari serangan dan langkah tajam.",
            "Mengutamakan struktur bidak dan petak lemah.",
            "Mengutamakan keamanan dan pertahanan.",
            "Mencari kombinasi dan taktik.",
            "Mengutamakan permainan akhir."
    };
}

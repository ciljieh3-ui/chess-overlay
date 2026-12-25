# Daftar Cek Singkat - Uji Engine di HP (APK versi 4.0)

APK: `fase1-overlay/dist/chess-overlay.apk`

FEN contoh: `r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4`
(Italia, putih melangkah). Hasil yang diharapkan sama seperti uji di komputer.

## A. Persiapan

1. Pasang APK, izinkan "Tampil di Atas Aplikasi Lain", lalu tekan mulai.
2. Buka panel dengan mengetuk tombol bulat.
3. Catat model HP, versi Android, dan ukuran RAM (contoh: Redmi Note 12, Android 13, 6 GB).

## B. Uji Stockfish 19

1. Pilih Engine: `Stockfish 19 (terkuat)`. Kedalaman: `12`. Jumlah langkah: `1`.
2. Tekan "Analisis FEN contoh: aktif".
3. Cek: papan muncul di tengah, panah hijau `d2d3`, status `Stockfish ... depth 12 ... +0.2x`.
4. Ubah jumlah langkah ke `3`: harus muncul 3 panah (hijau, biru, oranye) dan status tetap benar.
5. Ubah tampilan ke `Kotak` lalu `Keduanya`: kotak sorotan ikut tampil.
6. Matikan lalu nyalakan lagi: Stockfish tidak error.

## C. Uji Maia-3 5M

1. Pilih Engine: `Maia-3 5M (gaya manusia)`. Elo: `1500`. Jumlah langkah: `1`.
2. Tekan tombol analisis (jika masih aktif, matikan lalu nyalakan supaya dihitung ulang).
3. Cek status: `Memuat Maia-3 5M...` lalu `Maia menghitung...`.
4. Hasil yang diharapkan: panah hijau `d2d3`, status `Maia-3 5M · Elo 1500 · skor +0.53 · d2d3 (25%)`.
5. Ukur waktu: hitung detik dari menekan tombol sampai panah muncul. Catat: pemuatan pertama (kali pertama) dan analisis kedua (kali berikutnya).
6. Ubah jumlah langkah ke `3`: harus muncul 3 panah (`d2d3`, `f3g5`, `b1c3` untuk Elo 1500).
7. Ubah Elo ke `800` lalu `2600`: langkah dan skor boleh berubah. Catat bila tidak ada perubahan.
8. Ganti balik ke Stockfish lalu ke Maia lagi: tidak error, tidak keluar aplikasi.

## D. Uji panel dan ketahanan

1. Putar layar ke lanskap saat panel terbuka: panel tertutup, tombol bulat tetap ada.
2. Buka panel di layar pendek/lanskap: isi panel bisa digulir sampai tombol "Analisis FEN contoh".
3. Geser tombol bulat ke tepi kanan: panel muncul di kiri tombol, tidak keluar layar.
4. Tekan "Tutup": panel hilang, gambar panah tetap sesuai mode (nyala/mati).
5. Hentikan jendela mengambang dari halaman utama, lalu mulai lagi: engine jalan normal.

## E. Tanda keamanan

1. Panel menampilkan badge hijau: `Keamanan fitur ini: 100% aman`.
2. Halaman utama menampilkan daftar 5 fitur dengan persen dan catatan "perkiraan, bukan jaminan".

## F. Yang harus dilaporkan bila Maia gagal dimuat

Tulis jawaban untuk tiap poin:

1. Teks persis di panel (contoh: `Error: ...`) dan teks di papan contoh.
2. Seberapa jauh prosesnya: berhenti di `Memuat Maia-3 5M...`, di `Maia menghitung...`, atau setelah panah muncul.
3. Aplikasi tertutup sendiri, layar beku, atau tetap jalan.
4. Apakah Stockfish di HP yang sama tetap jalan normal (ya/tidak).
5. Model HP, versi Android, dan chip (contoh: Snapdragon 685, MediaTek Helio G85). Cek di Setelan > Tentang ponsel.
6. Sisa RAM dan ruang penyimpanan kosong.
7. Apakah APK dipasang ulang dari versi lama atau bersih (hapus dulu).
8. Tangkapan layar panel saat error (jika bisa).

## G. Yang harus dilaporkan bila Maia lambat

1. Waktu pemuatan pertama (detik) dan waktu per langkah setelah itu (detik).
2. Apakah 3 langkah jauh lebih lambat dari 1 langkah.
3. Apakah Elo berbeda (800 vs 2600) mengubah kecepatan.
4. Apakah HP terasa panas atau baterai turun cepat.
5. Apakah Stockfish di HP yang sama terasa lebih cepat.

Opsional (kalau ada komputer dengan adb): sambungkan HP, jalankan
`adb logcat -s ChessOverlay` lalu ulangi langkah Maia, dan kirim baris yang muncul.

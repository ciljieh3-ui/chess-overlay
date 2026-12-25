# Fase 4 - Engine Maia-3 + Tanda Keamanan Fitur

## 1. Engine Maia-3 (terbaru)

- Sumber: CSSLab/maia3 (paper "Chessformer", ICLR 2026). Ini Maia terbaru; Maia-2 sudah tidak disarankan untuk proyek baru.
- Model: `maia3-5m.fp32.onnx` (20,9 MB) dari `bqrio/maia3-onnx` (konversi resmi dari checkpoint `UofTCSSLab/Maia3-5M`). Varian 5M dipilih supaya ringan di HP; 23M/79M jauh lebih besar (45-156 MB).
- Jalan offline lewat ONNX Runtime Android 1.32.0 (`libonnxruntime.so`, `libonnxruntime4j_jni.so`, `classes.jar` di `libs/ort-classes.jar`).
- Kelas baru:
  - `ChessBoard.java` - baca FEN, pembuat langkah legal (promosi, en passant, castling), perft.
  - `MaiaVocab.java` - 4352 langkah (4096 + 256 promosi), sama dengan `get_all_possible_moves()`.
  - `MaiaTokenizer.java` - tensor 64x12, papan dicerminkan saat hitam melangkah.
  - `MaiaEngine.java` - jalankan model, topeng langkah legal, softmax, ambil top-N, skor dari WDL (`skor = (menang - kalah) x 1000`).
- Panel: pilihan "Engine" (Stockfish 19 / Maia-3 5M) dan "Kekuatan Maia (Elo)" 600-2600. Kedalaman Stockfish tetap ada dan hanya berlaku untuk Stockfish.
- Maia tidak mencari (depth 1). Setiap panggilan = satu langkah, jadi hasil muncul cepat. Teks hasil: `Maia-3 5M · Elo 1500 · skor +0.53 · d2d3 (25%)`.

### Verifikasi (JVM, x86-64)

`test/MaiaEngineTest.java` lulus (`OK`, 1779 ms):
- Perft: startpos 20/400/8902; Kiwipete 48/2039; posisi rook+ep 14/191/2812; posisi promosi 6/264/9467.
- 6 posisi (Elo 800-1900, putih & hitam, promosi, castling) cocok dengan referensi Python `onnxruntime` + `python-chess`: langkah teratas sama, peluang selisih < 0,01.
- Contoh: FEN demo Elo 1500 -> `d2d3` 24,6%, `f3g5` 20,1%; startpos -> `e2e4` 64,3%; Qxf7# Elo 1900 -> `f3f7` 76,7%.

Belum diuji di HP: pemuatan model ONNX di arm64 dan waktu per langkah. Perkiraan 0,3-1,5 detik per langkah di CPU HP.

## 2. Perbaikan panel

- `PanelView` sekarang `ScrollView`; tinggi panel diukur lalu dibatasi `screenH - 16dp`, jadi isi bisa digulir di layar pendek (masalah yang dicatat di Fase 3).
- Permintaan engine memakai nomor urut (`activeSeq`); hasil lama dibuang saat engine/Elo/langkah diganti.

## 3. Tanda keamanan fitur (perkiraan, bukan jaminan)

Tampil di panel (badge hijau untuk fitur yang sedang aktif), di halaman utama, dan di kelas `Safety.java`:

| Fitur | Keamanan | Alasan |
| --- | --- | --- |
| Analisis posisi contoh (offline, sekarang) | 100% aman | Tidak membaca/menulis ke chess.com |
| Baca papan chess.com untuk puzzle / review setelah game (rencana) | 95% aman | Hanya membaca tampilan di luar permainan; masih bisa melanggar aturan bila dipakai saat live |
| Gaya main pemain top di latihan offline (rencana) | 100% aman | Engine lokal, tidak terkait akun chess.com |
| Overlay pasif saat game live, tanpa saran langkah | 70% aman | Tidak memberi langkah, tetapi overlay dan izin aksesibilitas bisa dicurigai |
| Overlay + panah saran langkah saat game live | 0% aman | Dilarang chess.com, risiko banned sangat tinggi |

Catatan: persentase adalah perkiraan. Jangan dipakai untuk game live.

## 4. APK

`fase1-overlay/dist/chess-overlay.apk` - versionCode 4, versionName 4.0, 114,8 MB (arm64-v8a), signed v3.
Isi: `classes.dex`, `assets/maia3-5m.fp32.onnx`, `lib/arm64-v8a/{libstockfish.so, libonnxruntime.so, libonnxruntime4j_jni.so}`.

Ukuran naik dari ~80 MB ke ~115 MB karena ONNX Runtime (36 MB) + model Maia (21 MB).

## 5. Langkah berikut

1. Uji APK di HP: pilih Maia-3 5M, tekan "Analisis FEN contoh", lihat panah dan teks peluang.
2. Fase 2: baca papan chess.com (butuh file Board Probe).
3. Fase 7: gaya main (memengaruhi pilihan langkah) dan klasifikasi langkah.

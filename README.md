# Chess Overlay (Fase 4)

Aplikasi Android overlay (jendela mengambang) untuk latihan dan analisis catur.
Di dalamnya ada dua engine offline: **Stockfish 19** dan **Maia-3 5M** (model gaya manusia, Elo 600-2600).
Panel mengambang bisa memilih tampilan langkah (panah / kotak / keduanya), engine, Elo Maia, gaya pemain, jumlah langkah, dan kedalaman Stockfish.

## Status

- **Sudah jalan:** jendela mengambang (tombol bulat bisa digeser + panel), analisis papan contoh dari FEN tetap, panah/kotak langkah terbaik, engine Stockfish 19 dan Maia-3 5M, badge keamanan fitur.
- **Belum dibuat:** membaca papan chess.com (Fase 2), klasifikasi langkah, gaya main yang memengaruhi pilihan langkah, review game/PGN.

## Peringatan

Alat ini untuk latihan dan analisis. Chess.com melarang bantuan mesin saat game live. Menampilkan panah saran langkah saat game live berisiko akun di-banned (ditandai 0% aman di aplikasi). Angka persen di aplikasi adalah perkiraan, bukan jaminan.

## Struktur

- `AndroidManifest.xml` - manifest (izin overlay, foreground service specialUse).
- `build.sh` - build APK tanpa Gradle (aapt2, javac, d8, zipalign, apksigner).
- `java/com/freebuff/chessoverlay/` - kode sumber.
  - `MainActivity.java` - izin overlay, mulai/hentikan, daftar keamanan.
  - `OverlayService.java` - layanan jendela mengambang, tombol bulat, panel, analisis papan contoh.
  - `BubbleView.java`, `PanelView.java`, `PreviewOverlayView.java` - tampilan.
  - `OverlaySettings.java`, `Styles.java`, `Safety.java` - pengaturan, gaya, tanda keamanan.
  - `EngineManager.java`, `EngineClient.java` - pengelola engine dan klien UCI Stockfish.
  - `ChessBoard.java`, `MaiaVocab.java`, `MaiaTokenizer.java`, `MaiaEngine.java` - Maia-3 lewat ONNX Runtime.
- `test/` - uji JVM: `EngineClientTest.java` (Stockfish Linux) dan `MaiaEngineTest.java` (perft + Maia vs referensi).
- `FASE4-MAIA.md`, `TEST-FASE4.md` - dokumen Fase 4 dan daftar cek uji di HP.

## Berkas yang tidak ikut di repo

Berkas besar tidak di-commit karena batas ukuran GitHub:

- `dist/chess-overlay.apk` (115 MB, > batas 100 MB).
- `libs/arm64-v8a/libstockfish.so` (100 MB) - biner resmi Stockfish 19 untuk Android arm64.
- `libs/arm64-v8a/libonnxruntime.so`, `libonnxruntime4j_jni.so`, `libs/ort-classes.jar` - ONNX Runtime Android 1.32.0 (Maven `com.microsoft.onnxruntime:onnxruntime-android:1.32.0`).
- `assets/maia3-5m.fp32.onnx` (20,9 MB) - model Maia-3 5M dari https://huggingface.co/bqrio/maia3-onnx.
- `build/` dan `dist/` (hasil build).

Letakkan berkas di atas di folder yang sama sebelum menjalankan `build.sh`.

## Build

Butuh JDK 17, Android SDK (build-tools 34.0.0, platform android-34), Python 3.

```
./build.sh
```

Hasil: `dist/chess-overlay.apk` (versionCode 4, versionName 4.0).

## Uji JVM

```
javac -nowarn -cp libs/ort-classes.jar -d build/jvmtest java/com/freebuff/chessoverlay/{ChessBoard,MaiaVocab,MaiaTokenizer,EngineClient,MaiaEngine}.java test/MaiaEngineTest.java
java -cp build/jvmtest:libs/ort-classes.jar MaiaEngineTest assets/maia3-5m.fp32.onnx
```

Daftar cek uji di HP ada di `TEST-FASE4.md`.

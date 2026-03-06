# Android Macro Starter (Kotlin)

Android app macro baseline dengan 3-tab UI, mode `Setup/Jalankan`, per-macro runtime wiring, dan visual ROI selector.

## Fitur
- Main UI 3 tab:
  - `Home`: daftar macro + tombol `Tambah Macro`.
  - `Tutorial`: panduan singkat pemakaian.
  - `Profile`: akses ke advanced rule settings.
- Form `Tambah/Edit Macro`:
  - nama macro,
  - orientasi portrait/landscape,
  - preview ukuran layar berdasarkan orientasi,
  - ikon opsional,
  - nama aplikasi target opsional.
- Tiap macro di Home punya 2 mode:
  - `Setup`: edit metadata, buka rule editor, test run start/stop.
  - `Jalankan`: start/stop cepat.
- Service runtime membaca `active macro` per-ID, jadi macro yang dijalankan di Home benar-benar jadi sumber rule aktif.
- Home memiliki `Permission Dashboard`: Accessibility, Overlay, Battery Optimization.
- Advanced rule settings tetap tersedia di menu Profile.
- Di Rule Settings ada tombol `Pilih ROI Visual` per rule (request screen capture + drag area visual, hasil otomatis ke field ROI).

## Batasan Saat Ini
- `DetectionType = IMAGE` belum mengimplementasi image matching pixel.
- Pada beberapa perangkat/ROM, proses capture bisa gagal; selector akan fallback ke representasi layar tanpa preview screenshot.
- Deteksi aktif saat ini memakai mode `TEXT` dari Accessibility node.
- Default rule tidak auto-aktif; user harus konfigurasi sendiri.

## Build APK
```bash
./gradlew assembleRelease
```

APK output:
`app/build/outputs/apk/release/app-release.apk`

## Catatan Penting
Gunakan dengan risiko sendiri. Otomasi game bisa melanggar ToS game tertentu.

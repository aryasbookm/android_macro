> **Tentang:** Konteks teknis dan status terkini proyek android_macro_starter.
> **Audiens:** AI agent, developer.
> **Konteks:** Dibaca di awal sesi sebelum implementasi.

# AI_CONTEXT.md

Last updated: 2026-03-07
Project: **android_macro_starter**

## 1) Purpose
- Membangun aplikasi macro Android dengan UX produk (bukan sekadar script).
- User membuat macro profile, mengatur rule di mode Setup, dan menjalankan di mode Jalankan.

## 2) Technical Context
- Platform: Android native
- Language: Kotlin
- Build: Gradle (KTS), AGP 8.7.3, Kotlin 2.0.21
- Storage: SharedPreferences JSON (belum Room)

## 3) Current Architecture
- UI 3 tab: Home, Tutorial, Profile.
- Home: daftar macro + permission dashboard.
- Setup/Jalankan: kontrol lifecycle macro profile.
- Rule settings: per-macro advanced config.
- Service: AccessibilityService + floating indicator + rule engine text mode.
- ROI visual selector: screen capture request + drag ROI.

## 4) Constraints
- Detection IMAGE belum implementasi template matching production.
- Banyak game tidak expose Accessibility node, jadi text-only mode terbatas.
- Play Protect dapat memberi warning karena pola permission sensitif.

## 5) Definition of Done (Current)
- [x] 3-tab navigation dan flow tambah macro.
- [x] Per-macro active runtime wiring.
- [x] Permission dashboard.
- [x] Visual ROI selector baseline.
- [ ] MediaProjection pipeline production-grade untuk deteksi game real-time.
- [ ] Migrasi Room database.

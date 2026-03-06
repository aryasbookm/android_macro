> **Tentang:** Spesifikasi fitur utama dan perilaku aplikasi.
> **Audiens:** Developer, reviewer.
> **Konteks:** Referensi saat implementasi dan validasi fitur.

# spec.md

## 1. Navigation
- Bottom tab: Home, Tutorial, Profile.

## 2. Macro Profile
- User dapat membuat macro profile dengan field:
  - name (required)
  - orientation (portrait/landscape)
  - screen resolution snapshot
  - icon text (optional)
  - app name (optional)

## 3. Modes
- Setup mode:
  - edit macro metadata
  - open advanced rule settings
  - start/stop test
- Jalankan mode:
  - start/stop only

## 4. Runtime Contract
- Hanya satu macro aktif pada satu waktu.
- Service membaca `activeMacroId` lalu memuat settings untuk macro tersebut.

## 5. Rule Settings
- Rule config per macro:
  - detection type
  - match type
  - pattern
  - ROI/full-screen
  - interval global/per-rule (fixed/random)
  - cooldown
  - action type
  - tap mode
- Visual ROI selector harus bisa menulis ROI ke field tanpa input angka manual.

## 6. Permission UX
- Dashboard Home menampilkan status:
  - Accessibility
  - Overlay
  - Battery optimization exemption

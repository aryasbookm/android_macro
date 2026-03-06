> **Tentang:** Aturan kerja agent khusus repo android_macro_starter.
> **Audiens:** AI agent, developer.
> **Konteks:** Dibaca sebelum analisis, edit kode, dan handoff.

# AGENTS.md

## Scope
- Repo ini adalah prototype aplikasi macro Android native Kotlin.
- Prioritas: stabilitas flow user, bukan eksperimen fitur acak.

## Execution Rules
- Jangan aktifkan aksi macro default yang berisiko (auto tap/lock) tanpa konfigurasi user.
- Selalu jaga pemisahan mode `Setup` dan `Jalankan`.
- Rule harus tersimpan per macro profile, bukan satu global state.
- Untuk perubahan non-trivial, update docs inti (PROJECT_NOTES, spec, CHANGELOG).

## Quality Gate
- Build minimal `:app:assembleDebug` harus lulus setelah perubahan.
- Jika menyentuh logic rule/runtime, verifikasi manual flow start/stop macro.

> **Tentang:** Catatan keputusan implementasi dan tradeoff proyek.
> **Audiens:** Developer, AI agent.
> **Konteks:** Diupdate saat ada keputusan arsitektur/flow penting.

# PROJECT_NOTES.md

## 2026-03-07
- Migrasi UI dari single-screen settings ke 3-tab product flow.
- Ditetapkan bahwa macro default tidak boleh langsung aktif.
- Runtime disinkronkan ke active macro per-ID.
- Rule settings dipisah per macro profile.
- Ditambahkan permission dashboard agar troubleshooting lebih jelas bagi user.
- ROI visual selector ditambah dengan flow screen-capture permission + fallback.

## Open Decisions
- Kapan migrasi storage ke Room (disarankan sebelum fitur macro kompleks bertambah).
- Apakah rule count tetap fixed (2) atau dynamic N rules per macro.

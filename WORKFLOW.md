> **Tentang:** Runbook kerja cepat harian untuk repo android_macro_starter.
> **Audiens:** Developer, AI agent.
> **Konteks:** Dipakai untuk start/stop dev dan recovery cepat.

# WORKFLOW.md

## Project Identity
- Repo path: /Users/aryasaputra/Projects/android_macro_starter
- Main branch: (mengikuti root repo branch aktif)
- Working branch recommendation: `codex/<task-name>`

## Runtime & Ports
- Android app, tidak ada fixed HTTP port runtime.

## Browser Profile
- Tidak wajib untuk runtime app, gunakan profile dev terpisah bila testing web auth/console.

## Terminal Sessions
- `app-build`: gradle build/test
- `app-edit`: coding session

## Start / Stop Commands
- Build debug:
  - `./gradlew :app:assembleDebug`
- Build release:
  - `./gradlew :app:assembleRelease`

## Env & Secrets
- `local.properties` minimal:
  - `sdk.dir=/Users/aryasaputra/Library/Android/sdk`
- Untuk fitur screen capture, tidak ada API key tambahan.

## Recovery (30 detik)
1. Pastikan `local.properties` punya `sdk.dir` valid.
2. Jalankan `./gradlew :app:assembleDebug`.
3. Jika gagal karena gradle cache lock/sandbox, jalankan build dengan izin eskalasi.

## Lessons Learned
- Play Protect dapat memblokir install debug APK untuk app dengan accessibility + overlay; testing sering lebih stabil via ADB install.

# Changelog

All notable changes to **PixelTube Focus** are documented in this file.

## [0.1.0] — 2026-12-26

### Added
- **Project Foundation:** Single-module Android app with `Kotlin 2.0.21`, `AGP 8.5.2`, `Gradle 8.8`, `compileSdk 35`, `minSdk 26`.
- **DI & Persistence:** `Hilt 2.52` + `KSP 2.0.21-1.0.27` + `Room 2.6.1` with schema export (`app/schemas/com.pixeltube.focus.data.local.AppDatabase/1.json`).
- **Extension Seams:** `AuthRepository` (`LocalOnlyAuthRepository`) and `SyncRepository` (`NoOpSyncRepository`) bound via Hilt for future Google OAuth & Supabase integration.
- **Zero-Quota RSS Client:** `YouTubeRssClient` parses YouTube public Atom RSS feeds (`0` Data API quota) with Shorts detection.
- **SponsorBlock Client:** `SponsorBlockClient` queries skip segments (`sponsor`, `intro`, `outro`, `selfpromo`, `interaction`) with graceful `404` handling.
- **Playback Layer:**
  - `PlaybackProvider` abstraction & `PlaybackController` with auto-skip, progress persistence, playback speed, and sleep timer.
  - `YouTubeIFramePlayer` Compose wrapper (`youtube-nocookie.com`) with JS bridge.
  - `PixelTubeMediaSessionService` skeleton built on Media3 `SimpleBasePlayer`.
- **UI Screens:**
  - `FocusHomeScreen`: Group filter chips, Shorts hide toggle, unwatched toggle, manual channel add dialog, RSS refresh.
  - `MusicQueueScreen`: Embedded player, transport controls, SponsorBlock toggle, speed presets, sleep timer, Room-backed queue.
  - Minimal Material 3 dark theme foundation with sharp pixel-ready shapes.
- **CI / Documentation:**
  - `.github/workflows/build-apk.yml` for automated GitHub Actions Debug APK builds.
  - Bilingual documentation (`README.md`, `README_en.md`), `ARCHITECTURE.md`, and `Changelog.md`.

### Verified
- `gradle :app:assembleDebug --no-daemon` succeeded (`20M` `app-debug.apk`).

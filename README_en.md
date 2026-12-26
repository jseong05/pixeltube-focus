# PixelTube Focus — Distraction-Free Android YouTube Client (Material 3 × Pixel)

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026–35)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![DI](https://img.shields.io/badge/DI-Hilt%20%2B%20KSP-00897B)
![DB](https://img.shields.io/badge/DB-Room%202.6.1-FF6F00)
![Version](https://img.shields.io/badge/version-v0.1.0-blue)
![Build](https://img.shields.io/badge/APK%20Build-GitHub%20Actions-2088FF?logo=githubactions&logoColor=white)

## 한국어 문서: [PixelTube Focus — 집중형 Android YouTube 클라이언트](README.md)

## Architecture Reference: [ARCHITECTURE.md](ARCHITECTURE.md)

<details>
<summary><b>Changelog</b></summary>

### v0.1.0 (2026-12-26)
- Initial single-module Android project (`Kotlin 2.0.21`, `AGP 8.5.2`, `Gradle 8.8`, `compileSdk 35`)
- Offline-first **Room + Hilt + KSP** data layer (`AppDatabase`, DAOs, exported `schema 1.json`)
- Zero-quota **YouTube Atom RSS parser** (`YouTubeRssClient`)
- **SponsorBlock API client** (`SponsorBlockClient`) with automatic `seekTo` skipping
- **YouTube IFrame WebView** JS bridge (`YouTubeIFramePlayer`) + **Media3 `SimpleBasePlayer`** service skeleton (`PixelTubeMediaSessionService`)
- **Focus Home** (group filters, Shorts hiding, unwatched filter, manual channel add) and **Music/Queue** screens
- GitHub Actions automated debug APK workflow (`.github/workflows/build-apk.yml`)
- See [Changelog.md](Changelog.md) for full details

</details>

---

## Table of Contents

- [Overview](#overview)
- [Feature Status](#feature-status)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Build & APK Artifacts](#build--apk-artifacts)
- [Roadmap](#roadmap)
- [Known Limitations](#known-limitations)

---

## Overview

**PixelTube Focus** is a personal Android YouTube client focused on distraction-free viewing (no algorithmic recommendations, Shorts, or comments), music/queue playback, and future study workflows—styled around a **Material 3 × Pixel** aesthetic.

- **Offline-First:** Room is the single source of truth; the app launches with clean seed data and zero external console setup.
- **Zero-Quota RSS Feeds:** Subscription refreshes use YouTube's public Atom RSS feeds (`0` Data API units).
- **Clean Extension Seams:** `AuthRepository`, `SyncRepository`, and `PlaybackProvider` are decoupled via Hilt bindings for plug-and-play Google OAuth and Supabase integration later.

---

## Feature Status

| Area | Feature | Status | Notes |
|---|---|---|---|
| **Focus Home** | Channel group filter chips | ✅ v0.1 | Backed by Room queries |
| **Focus Home** | Hide Shorts / Unwatched only | ✅ v0.1 | Shorts hidden by default |
| **Focus Home** | Manual channel add (`UC...`) + RSS refresh | ✅ v0.1 | Zero API quota |
| **Playback** | YouTube IFrame WebView + JS bridge | ✅ v0.1 | `youtube-nocookie.com` embed |
| **Skipping** | SponsorBlock auto-skip | ✅ v0.1 | `sponsor`, `intro`, `outro`, `selfpromo`, `interaction` |
| **Music / Queue** | Queue management, speed presets, sleep timer | ✅ v0.1 | `1.0x / 1.25x / 1.5x`, `15m / 30m` |
| **Background** | Media3 `MediaSessionService` (`SimpleBasePlayer`) | 🟡 Skeleton | Foreground/PiP polish pending |
| **Design** | Material 3 × Pixel theme foundation | 🟡 Base | Pixel font & offset shadows planned |
| **Auth / Sync** | Google OAuth 2.0 & Supabase RLS sync | ⏳ Planned | Interfaces already bound in Hilt |
| **Study Mode** | Transcript sync, timestamp notes, BYOK AI summary | ⏳ Planned | Phase 2 |

---

## Tech Stack

- **Language / Build:** Kotlin `2.0.21`, AGP `8.5.2`, Gradle `8.8`, JDK `21`
- **UI:** Jetpack Compose, Material 3 (BOM `2024.10.01`), Navigation Compose
- **DI / Persistence:** Hilt `2.52`, KSP `2.0.21-1.0.27`, Room `2.6.1`
- **Networking / Media:** OkHttp `4.12.0`, Kotlinx Serialization `1.7.3`, Media3 `1.4.1`, Coil `2.7.0`

---

## Project Structure

```text
pixeltube/
├── .github/workflows/build-apk.yml   # Automated CI debug APK build
├── app/schemas/                      # Exported Room schema history
├── app/src/main/java/com/pixeltube/focus/
│   ├── di/                           # Hilt modules & interface bindings
│   ├── data/local/                   # Room entities, DAOs, database
│   ├── data/model/                   # Domain models
│   ├── data/remote/                  # YouTubeRssClient, SponsorBlockClient
│   ├── data/repository/              # FeedRepository, Auth/Sync seams
│   ├── player/                       # PlaybackProvider, Controller, IFrame, MediaSessionService
│   └── ui/                           # MainViewModel, screens, theme
├── ARCHITECTURE.md
├── Changelog.md
├── README.md
└── README_en.md
```

---

## Build & APK Artifacts

### GitHub Actions
Push to `main` (or trigger **workflow_dispatch**) to build `app-debug.apk` automatically. Download it from **Actions → Artifacts → `pixeltube-focus-debug-apk`** (kept for 30 days).

### Local
Requires **JDK 21**, **Gradle 8.8**, and **Android SDK 35** (`platforms;android-35`, `build-tools;35.0.0`):

```bash
gradle :app:assembleDebug --no-daemon
```

---

## Roadmap

- [ ] **Phase 1.1:** PiP trigger, auto-advance queue playback, replace deprecated icons with `AutoMirrored`
- [ ] **Phase 1.2:** `Galmuri` pixel typography, offset pixel shadow components, `Study Paper` theme
- [ ] **Phase 2:** Study mode (transcripts, Room timestamp notes with one-tap `seekTo`, BYOK AI summary)
- [ ] **Phase 3:** Google OAuth 2.0 + Supabase PostgreSQL/RLS bidirectional sync

---

## Known Limitations

- `Icons.Filled.QueueMusic` and `Icons.Filled.PlaylistAdd` trigger deprecation warnings (planned switch to `Icons.AutoMirrored`).
- Background playback with WebView on Android 14+ may be throttled without active PiP and foreground `MediaController` promotion.
- SponsorBlock HTTP `404` responses (no submitted segments) are handled gracefully as an empty skip list.

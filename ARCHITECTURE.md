# Architecture — PixelTube Focus

## High-Level Data Flow

```mermaid
flowchart TD
    UI["Compose UI (FocusHome / MusicQueue)"]
    VM["MainViewModel (StateFlow / UDF)"]
    REPO["FeedRepository"]
    ROOM["Room (AppDatabase)"]
    RSS["YouTubeRssClient (0 quota)"]
    SB["SponsorBlockClient"]
    PB["PlaybackController (PlaybackProvider)"]
    WV["YouTubeIFramePlayer (WebView + JS Bridge)"]
    MS["PixelTubeMediaSessionService (Media3 SimpleBasePlayer)"]
    AUTH["AuthRepository (LocalOnly → Google OAuth)"]
    SYNC["SyncRepository (NoOp → Supabase)"]

    UI --> VM
    VM --> REPO
    VM --> PB
    VM --> AUTH
    VM --> SYNC
    REPO --> ROOM
    REPO --> RSS
    PB --> SB
    PB --> WV
    PB --> MS
```

## Key Extension Points

| Interface | Current Binding (v0.1) | Future Replacement |
|---|---|---|
| `AuthRepository` | `LocalOnlyAuthRepository` | Google Credential Manager + OAuth 2.0 |
| `SyncRepository` | `NoOpSyncRepository` | Supabase Auth/PostgreSQL/RLS + WorkManager |
| `PlaybackProvider` | `PlaybackController` (IFrame WebView) | Enhanced PiP / alternative playback engine |

Bindings live in [`RepositoryBindingsModule`](app/src/main/java/com/pixeltube/focus/di/AppModule.kt).

## Room Schema (`v1`)

- `channel_groups` — User-defined subscription groups (`id`, `name`, `hideShorts`, `sortOrder`)
- `subscriptions` — Active/muted channels mapped to a group
- `videos` — Cached uploads, Shorts flag, `lastPositionSec`, `isWatched`
- `queue_items` — Ordered music/background playback queue

Exported schema JSON is tracked under `app/schemas/` for safe future migrations.

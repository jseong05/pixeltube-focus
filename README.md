# PixelTube Focus — 집중형 Android YouTube 클라이언트 (Material 3 × Pixel)

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026–35)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![DI](https://img.shields.io/badge/DI-Hilt%20%2B%20KSP-00897B)
![DB](https://img.shields.io/badge/DB-Room%202.6.1-FF6F00)
![Version](https://img.shields.io/badge/version-v0.1.0-blue)
![Build](https://img.shields.io/badge/APK%20Build-GitHub%20Actions-2088FF?logo=githubactions&logoColor=white)

## English Version: [PixelTube Focus — Distraction-Free Android YouTube Client](README_en.md)

## 설계 및 아키텍처 문서: [ARCHITECTURE.md](ARCHITECTURE.md)

<details>
<summary><b>변경 로그 (Changelog)</b></summary>

### v0.1.0 (2026-12-26)
- Android 단일 모듈 프로젝트 스캐폴딩 (`Kotlin 2.0.21`, `AGP 8.5.2`, `Gradle 8.8`, `compileSdk 35`)
- **Hilt + KSP + Room** 기반 Offline-First 로컬 데이터 계층 구축 (`AppDatabase`, `DAOs`, `schema 1.json`)
- API 쿼터 `0 unit` **YouTube Atom RSS 피드 파서**(`YouTubeRssClient`) 구현
- **SponsorBlock API 클라이언트**(`SponsorBlockClient`) 및 자동 스킵 로직 연동
- **YouTube IFrame WebView** + JS 브리지(`YouTubeIFramePlayer`) 및 **Media3 `SimpleBasePlayer`** 기반 `PixelTubeMediaSessionService` 뼈대 구현
- **포커스 홈** (채널 그룹 필터, 쇼츠 숨김, 안 본 영상 필터, 채널 추가) 및 **음악/큐** 화면 구현
- GitHub Actions 기반 Debug APK 자동 빌드 워크플로(`.github/workflows/build-apk.yml`) 추가
- 상세 내역은 [Changelog.md](Changelog.md) 참고

</details>

---

## 목차

- [PixelTube Focus — 집중형 Android YouTube 클라이언트 (Material 3 × Pixel)](#pixeltube-focus--집중형-android-youtube-클라이언트-material-3--pixel)
  - [English Version: PixelTube Focus](#english-version-pixeltube-focus--distraction-free-android-youtube-client)
  - [설계 및 아키텍처 문서: ARCHITECTURE.md](#설계-및-아키텍처-문서-architecturemd)
  - [목차](#목차)
  - [프로젝트 소개](#프로젝트-소개)
  - [핵심 기능 현황](#핵심-기능-현황)
  - [기술 스택](#기술-스택)
  - [프로젝트 구조](#프로젝트-구조)
  - [빌드 및 APK 다운로드](#빌드-및-apk-다운로드)
    - [GitHub Actions 자동 빌드](#github-actions-자동-빌드)
    - [로컬 빌드](#로컬-빌드)
  - [정책 및 현실적인 설계 경계](#정책-및-현실적인-설계-경계)
  - [로드맵](#로드맵)
  - [알려진 제약 사항](#알려진-제약-사항)

---

## 프로젝트 소개

**PixelTube Focus**는 추천 알고리즘·쇼츠·댓글 같은 방해 요소를 걷어내고, **구독 채널 집중 시청 + 음악/백그라운드 큐 + 학습 워크플로**에 집중한 개인용 Android YouTube 클라이언트입니다.

- **로컬 우선(Offline-First):** Room DB를 진실의 원천으로 사용하며, 외부 콘솔 세팅 없이도 즉시 실행·테스트할 수 있습니다.
- **쿼터 절약(0 unit RSS):** YouTube Data API v3 일일 한도를 아끼기 위해 구독 피드는 공개 Atom RSS로 수집합니다.
- **확장 가능한 구조:** Google OAuth(`AuthRepository`), Supabase 동기화(`SyncRepository`), 재생 엔진(`PlaybackProvider`)이 인터페이스로 분리되어 있어 Hilt 바인딩만 교체해 확장할 수 있습니다.

---

## 핵심 기능 현황

| 영역 | 기능 | 상태 | 비고 |
|---|---|---|---|
| **포커스 홈** | 채널 그룹 필터 (`개발`, `음악·집중`, `학습`) | ✅ v0.1 | Room 기반 동적 조회 |
| **포커스 홈** | 쇼츠 숨김 / 안 본 영상 필터 | ✅ v0.1 | 기본 쇼츠 숨김 ON |
| **포커스 홈** | 채널 ID(`UC...`) 직접 추가 및 RSS 새로고침 | ✅ v0.1 | API 키 불필요 (`0 unit`) |
| **재생 엔진** | YouTube IFrame WebView + JS 브리지 | ✅ v0.1 | `youtube-nocookie.com` 임베드 |
| **구간 스킵** | SponsorBlock API 자동 `seekTo` | ✅ v0.1 | `sponsor`, `intro`, `outro`, `selfpromo`, `interaction` |
| **음악 / 큐** | 재생 큐 추가·삭제·비우기, 배속, 슬립 타이머 | ✅ v0.1 | `1.0x / 1.25x / 1.5x`, `15m / 30m` |
| **백그라운드** | Media3 `MediaSessionService` (`SimpleBasePlayer`) | 🟡 뼈대 | 실기기 알림/PiP 바인딩 고도화 예정 |
| **디자인** | Material 3 × Pixel 하이브리드 테마 | 🟡 기초 | `Galmuri` 픽셀 폰트·오프셋 그림자 적용 예정 |
| **계정 연동** | Google OAuth 2.0 + YouTube Data API v3 | ⏳ 예정 | `AuthRepository` 인터페이스 분리 완료 |
| **클라우드** | Supabase 실시간 메모·그룹 동기화 | ⏳ 예정 | `SyncRepository` 인터페이스 분리 완료 |
| **학습 모드** | 자막 스크립트 + 타임스탬프 메모 + BYOK AI 요약 | ⏳ 예정 | Phase 2 |

---

## 기술 스택

| 구분 | 기술 | 버전 |
|---|---|---|
| 언어 | Kotlin | `2.0.21` |
| UI | Jetpack Compose + Material 3 | BOM `2024.10.01` |
| 의존성 주입 | Hilt + KSP | `2.52` / `2.0.21-1.0.27` |
| 로컬 DB | Room (schema export 활성) | `2.6.1` |
| 네트워크 | OkHttp + Kotlinx Serialization | `4.12.0` / `1.7.3` |
| 미디어 | AndroidX Media3 (`common`, `session`) | `1.4.1` |
| 이미지 | Coil Compose | `2.7.0` |
| 빌드 | AGP / Gradle / JDK | `8.5.2` / `8.8` / `21` |

---

## 프로젝트 구조

```text
pixeltube/
├── .github/workflows/
│   └── build-apk.yml                    # Push 시 Debug APK 자동 빌드 & Artifact 업로드
├── app/
│   ├── schemas/                         # Room DB 스키마 버전 이력 (1.json)
│   └── src/main/java/com/pixeltube/focus/
│       ├── MainActivity.kt              # 단일 Activity + Compose NavHost (홈 / 음악·큐)
│       ├── PixelTubeApp.kt              # @HiltAndroidApp 진입점
│       ├── di/
│       │   └── AppModule.kt             # Hilt Providers & Interface Bindings
│       ├── data/
│       │   ├── local/                   # Room Entity / DAO / AppDatabase
│       │   ├── model/                   # 도메인 모델
│       │   ├── remote/                  # YouTubeRssClient, SponsorBlockClient
│       │   └── repository/              # FeedRepository, Auth/Sync 확장 인터페이스
│       ├── player/                      # PlaybackProvider, PlaybackController, IFrame, MediaSessionService
│       └── ui/
│           ├── MainViewModel.kt         # 단방향 상태 흐름(StateFlow) 컨트롤러
│           ├── screens/                 # FocusHomeScreen, MusicQueueScreen
│           └── theme/                   # Material 3 × Pixel 기초 테마 토큰
├── ARCHITECTURE.md                      # 상세 설계 문서
├── Changelog.md                         # 전체 변경 이력
├── README.md                            # 한국어 문서 (현재 문서)
└── README_en.md                         # English documentation
```

---

## 빌드 및 APK 다운로드

### GitHub Actions 자동 빌드

1. 저장소의 `main` 브랜치에 push하거나 **Actions → Build Android Debug APK → Run workflow**를 수동 실행합니다.
2. 빌드가 끝나면 해당 실행 결과 하단의 **Artifacts → `pixeltube-focus-debug-apk`**에서 `app-debug.apk`를 내려받습니다. (보관 기간: 30일)

### 로컬 빌드

필수 환경: **JDK 21**, **Gradle 8.8**, **Android SDK (`platforms;android-35`, `build-tools;35.0.0`)**

```bash
gradle :app:assembleDebug --no-daemon
# 생성 위치: app/build/outputs/apk/debug/app-debug.apk
```

---

## 정책 및 현실적인 설계 경계

| 영역 | 채택 전략 | 이유 |
|---|---|---|
| 재생 방식 | 공식 IFrame 임베드 (`PlaybackProvider` 추상화) | APK 패치·비공식 스트림 추출 리스크 회피 |
| 구간 스킵 | SponsorBlock API 기반 `seekTo` | Google 광고 서버 변조 없이 인트로·스폰서 구간 건너뛰기 |
| 계정/데이터 | Google OAuth 2.0 + YouTube Data API v3 / RSS 병행 | 정식 인증 및 일일 쿼터 절약 |
| AI 요약 | BYOK (사용자 본인 API 키) | 서버 비용 제거 및 단말 Keystore 암호화 보관 |

---

## 로드맵

- [ ] **Phase 1.1 — 실기기 안정화:** `PiP` 진입 버튼, 큐 자동 다음곡 재생, `AutoMirrored` 아이콘 경고 제거
- [ ] **Phase 1.2 — Pixel 디자인:** `Galmuri` 픽셀 폰트, 오프셋 그림자 컴포넌트(`PixelCard`, `PixelButton`), `Study Paper` 테마
- [ ] **Phase 2 — 학습 모드:** 자막 스크립트 연동, 타임스탬프 메모(Room 저장 + 원탭 `seekTo`), BYOK AI 요약
- [ ] **Phase 3 — 클라우드 동기화:** Google OAuth 연동 + Supabase PostgreSQL/RLS 양방향 동기화

---

## 알려진 제약 사항

- `Icons.Filled.QueueMusic`, `Icons.Filled.PlaylistAdd`는 deprecated 경고가 발생하며 기능에는 영향이 없습니다. (`Icons.AutoMirrored`로 교체 예정)
- Android 14+ 환경에서 장시간 백그라운드 재생 시 WebView JS 스로틀링이 발생할 수 있으므로, 실기기 테스트 단계에서 `PiP` 및 `MediaController` 기반 포그라운드 승격이 필요합니다.
- SponsorBlock API가 `404`를 반환하는 영상(제보 없음)은 정상적으로 빈 스킵 목록으로 처리됩니다.

# PixelTube Focus (v0.1)

방해 요소 없는 미니멀 시청 + 음악/백그라운드 큐 + **Material 3 × Pixel** 기반 Android 유튜브 클라이언트.

## 현재 구현된 것 (v0.1)
- **Kotlin + Jetpack Compose + Material 3 + Hilt + KSP + Room** 단일 모듈
- **포커스 홈**: 채널 그룹 필터, 쇼츠 숨김, 안 본 영상 필터, 채널 추가 다이얼로그
- **YouTube RSS 피드** (`0 unit` API 쿼터): `YouTubeRssClient`
- **SponsorBlock 자동 스킵**: `SponsorBlockClient` + `PlaybackController`
- **YouTube IFrame WebView + JS 브리지**: `YouTubeIFramePlayer`
- **Media3 `MediaSessionService` 뼈대**: `PixelTubeMediaSessionService` (`SimpleBasePlayer` 브리지)
- **확장 인터페이스**: `AuthRepository`, `SyncRepository` (추후 Google OAuth / Supabase 교체용)

## APK 빌드
- **GitHub Actions**: `main` 브랜치에 push하면 `.github/workflows/build-apk.yml`이 자동으로 `app-debug.apk`를 빌드해서 **Actions → Artifacts**에 업로드합니다.
- **로컬**: Android Studio에서 열거나 `gradle :app:assembleDebug` 실행 (`compileSdk 35`, JDK 21, Gradle 8.8).

## 다음 로드맵 (우선순위)
1. `PiP` 진입 버튼 + 큐 자동 다음곡 넘기기 + deprecated 아이콘(`AutoMirrored`) 정리
2. `Galmuri` 픽셀 폰트 + 오프셋 픽셀 그림자 컴포넌트 + `Study Paper` 테마
3. 학습 모드 v0.1 (타임스탬프 노트 Room 저장 + 원탭 `seekTo`)
4. Google OAuth / Supabase 연동 (콘솔 세팅 후 `RepositoryBindingsModule` 교체)

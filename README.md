# AIMusicBattle Radio

[![Release](https://img.shields.io/github/v/release/petersholekoff/AIMusicBattleRadio-Android?label=release&color=D946EF)](https://github.com/petersholekoff/AIMusicBattleRadio-Android/releases/latest)
[![CI](https://github.com/petersholekoff/AIMusicBattleRadio-Android/actions/workflows/build.yml/badge.svg)](https://github.com/petersholekoff/AIMusicBattleRadio-Android/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Android 9+](https://img.shields.io/badge/Android-9%2B%20(API%2028)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin&logoColor=white)

<p align="center">
  <img src="docs/banner.png" alt="AIMusicBattle Radio" width="100%">
</p>

Minimal, ad-free Android radio for [aimusicbattle.top](https://aimusicbattle.top) — streams the most-listened AI music tracks in order with background playback.
Kotlin + Jetpack Compose + Media3/ExoPlayer. No ads, no trackers, no Google Play Services, no account.

## Screenshots

| Now playing | Playlist | Offline & retry |
|:---:|:---:|:---:|
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01-now-playing.png" width="270" alt="Now playing screen"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02-playlist.png" width="270" alt="Playlist scrolled"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03-offline-error.png" width="270" alt="Offline error screen with Retry button"> |

## Features

- Plays **every published song** on aimusicbattle.top, ordered by play count (most played first), with automatic next track.
- Play/pause with a buffering indicator, previous/next, seek bar, and highlighted current track.
  The previous button restarts the current track when past 3 seconds, otherwise goes to the previous one.
- Tap any track in the playlist to start it immediately.
- **Exit button** in the header (with confirmation) stops playback, removes the media notification and closes the app task cleanly.
- **Plays count on the platform:** every time a track starts playing, the app posts to `POST /api/songs/{id}/play` with a persistent anonymous visitor cookie, so radio listening updates the site's play counter and ranking just like web plays (the server still dedupes repeat plays from the same visitor within 10 minutes).
- Broken or unsupported tracks are skipped automatically; network problems show a friendly message with a dismiss option instead of failing silently.
- Background playback with a Media3 `MediaSession` notification, lock-screen and headset controls. Pauses when headphones are unplugged or another app takes audio focus.
- Cover art, titles, artists and play counts loaded from the site API (Retrofit + Gson + Coil).
- Dark Material 3 theme matching aimusicbattle.top; monochrome (themed) launcher icon.
- Null-safe API parsing: missing or partial fields never crash the app.
- Small signed release APK (~4.0 MB) with R8 minification and resource shrinking.
- 27 JVM unit tests, Android lint checks, CI and automated signed releases via GitHub Actions.

## Download

- **GitHub Releases (recommended):** [latest signed APK](https://github.com/petersholekoff/AIMusicBattleRadio-Android/releases/latest) — includes `AIMusicBattleRadio-release.apk` and its SHA-256 checksum.
- **Direct download:** <https://aimusicbattle.top/apps/AIMusicBattleRadio-release.apk>
- **Download page:** <https://aimusicbattle.top/apps/>

Requirements: Android 9 (API 28) or newer and an internet connection. On the phone, allow installing apps from unknown sources for your browser/file manager, then open the downloaded APK.

> The music and artwork are streamed from aimusicbattle.top; all rights belong to their respective owners. The MIT license covers the app source code only.

## Permissions

| Permission | Why it is needed |
|---|---|
| `INTERNET` | Load the playlist, cover art and audio streams from aimusicbattle.top |
| `ACCESS_NETWORK_STATE` | Added by the media library to detect connectivity changes |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep playback running in the background with a media notification |
| `POST_NOTIFICATIONS` | Show the media playback notification on Android 13+ |
| `WAKE_LOCK` | Keep the CPU and Wi-Fi awake while streaming with the screen off |

No storage, location, contacts, camera or advertising permissions are requested.

## Build

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleDebug          # debug APK
./gradlew testDebugUnitTest      # 27 JVM unit tests
./gradlew lintDebug              # Android lint
./gradlew assembleRelease        # minified, signed release APK
```

Requirements: JDK 17 and Android SDK Platform 34 + Build-Tools 34.0.0.

### Release signing

The release build is signed automatically when the following values are available as Gradle project properties
(`~/.gradle/gradle.properties`, `-P` flags or `ORG_GRADLE_PROJECT_*` environment variables)
or in the git-ignored `local.properties` file:

```properties
RELEASE_STORE_FILE=/absolute/path/to/radio-release.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=radioKey
RELEASE_KEY_PASSWORD=...
```

Release builds carry both JAR v1 and APK Signature Scheme v2 signatures. The keystore and passwords are never committed. Pushing a `v*` tag runs
[`.github/workflows/release.yml`](.github/workflows/release.yml), which builds the signed APK with repository secrets
(`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`), verifies the
signature and attaches `AIMusicBattleRadio-release.apk` plus its `.sha256` file to the GitHub release.
[`.github/workflows/build.yml`](.github/workflows/build.yml) runs tests, lint and a debug build on every push and pull request.

## Tech stack

- Kotlin 1.9.24, Jetpack Compose (Material 3, BOM 2024.06.00), Material Icons Extended
- AndroidX Media3 ExoPlayer + MediaSession 1.4.1
- Retrofit 2.11 + OkHttp 4.12 + Gson, Coil 2.7
- AGP 8.5.2, Gradle 8.7, `minSdk 28`, `targetSdk 34`

## Project structure

```
app/src/main/java/top/aimusicbattle/radio/
├── MainActivity.kt             Compose UI, MediaController connection, player screen
├── data/
│   ├── Models.kt               API models with null-safe accessors
│   ├── RadioApi.kt             Retrofit API (GET /api/songs, POST /api/songs/{id}/play)
│   ├── SongPagination.kt       loads every song page by page, ordered by plays
│   └── PersistentCookieJar.kt  persists the platform's anonymous visitor cookie
├── player/
│   ├── PlaybackService.kt      MediaSessionService + ExoPlayer + play reporting
│   ├── PlayReportTracker.kt    once-per-play-session reporting rules
│   └── PlaybackErrors.kt       error classification and friendly messages
├── ui/RadioViewModel.kt        playlist loading, retry and error mapping
└── util/Format.kt              duration and play-count formatting
app/src/test/java/...           27 JVM unit tests (pagination, play reporting, models, formatting, errors, view model)
fastlane/metadata/android/      F-Droid / IzzyOnDroid metadata, icon, feature graphic, screenshots
.github/workflows/              CI (tests, lint, debug APK) and signed release workflow
docs/banner.png                 README / release banner
```

## API

- Playlist (paged): `GET https://aimusicbattle.top/api/songs?sort=plays&limit=100&offset=0` → `{ songs, total }` (all songs, most played first)
- Play report: `POST https://aimusicbattle.top/api/songs/{id}/play` → `{ playCount, counted }`
- Audio stream: `GET https://aimusicbattle.top/api/songs/{id}/file`
- Cover: `GET https://aimusicbattle.top/api/songs/{id}/cover?w=640`

All requests use HTTPS; cleartext traffic is disabled in the manifest. The platform's anonymous visitor cookie (`amb_vid`) is kept on-device so play deduplication works across app restarts.

## Privacy

No ads, no analytics, no trackers, no third-party SDKs, no account. The app only talks to `aimusicbattle.top` to load the
playlist, artwork and audio and to report play starts. See [PRIVACY.md](PRIVACY.md).

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## License

[MIT](LICENSE) © 2026 John Stalker — app source code only; streamed music and artwork remain the property of their owners.

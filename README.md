# AIMusicBattle Radio

Minimal online-only Android 9+ radio player for [aimusicbattle.top](https://aimusicbattle.top).

- Kotlin + Jetpack Compose + Media3/ExoPlayer + Retrofit + Coil
- Loads `GET /api/songs?sort=plays&limit=100` and streams `/api/songs/{id}/file`
- Background playback with MediaSession notification
- No ads, no trackers, no Google Play Services, no account
- License: MIT (app source code; music/artwork remain property of their owners)

## Build

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleRelease
```

## Download

Signed release APK: https://aimusicbattle.top/apps/AIMusicBattleRadio-release.apk

# Changelog

## v1.1 — 2026-12-29

### Fixed
- Play/pause button now reflects `playWhenReady` and shows a spinner while buffering; it pauses correctly during buffering instead of re-issuing play.
- Previous button restarts the current track when past 3 seconds and otherwise goes to the previous track (`seekToPrevious`).
- Unavailable / broken tracks (bad HTTP status, missing file, invalid content type, unsupported container or manifest) are skipped automatically and no longer stop the radio; transient network errors are left to ExoPlayer retries and surface a friendly message.
- Playback errors are now visible in the app as a dismissible banner that clears once playback is ready again.
- Retry no longer races duplicate playlist requests; raw exception text is replaced with friendly messages for network, HTTP and parsing errors.
- API models tolerate missing, blank or null fields (Gson bypasses Kotlin defaults), preventing crashes on partial server data.
- Playlist rows are disabled until the media controller is connected.
- `formatMs` uses `Locale.US` so Arabic/Devanagari locales cannot change digit shaping.
- Aligned the launcher label with the app name (`AIMusicBattle Radio`).

### Added
- Play counts shown on playlist rows, with compact `K`/`M` formatting.
- Monochrome launcher icon layer for Android 13+ themed icons; removed obsolete `mipmap-anydpi-v26` qualifier.
- Release signing also reads `local.properties`, so `./gradlew assembleRelease` produces a signed APK locally without extra `-P` flags.
- 15 JVM unit tests: API model parsing, duration/play-count formatting, playback error classification and messages, load error mapping.
- CI workflow runs unit tests, lint and debug build; tag-triggered release workflow builds, verifies and publishes the signed APK with SHA-256 via GitHub Actions secrets.
- Fastlane metadata: EN + BG descriptions, changelog, 512×512 icon, 1024×500 feature graphic, three screenshots.
- README overhaul with banner, screenshots, features, permissions, build/signing docs, project structure, API and privacy sections; added `PRIVACY.md` and `CHANGELOG.md`.
- Version bumped to `versionCode 2` / `versionName 1.1`.

## v1.0 — 2026-12-22

- Initial release: Kotlin + Jetpack Compose + Media3 radio player for aimusicbattle.top with background playback, media notification, seek, playlist and dark theme.

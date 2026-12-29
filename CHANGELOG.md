# Changelog

## v1.3 — 2026-12-30

### Added
- **Exit button** in the player header with a confirmation dialog: stops playback, clears the queue, stops `PlaybackService` via a new `ACTION_EXIT` intent, removes the media notification and closes the app task with `finishAndRemoveTask()`.
- Release APKs are now signed with both **JAR v1** and **APK Signature Scheme v2** signatures for maximum installer/package-parser compatibility (previously v2 only).

### Changed
- Screenshots, feature graphic, README, fastlane metadata (EN/BG) updated with the Exit button.
- Version bumped to `versionCode 4` / `versionName 1.3`.

## v1.2 — 2026-12-30

### Added
- The radio now plays **every published song**, not just the latest/top 100: the app loads the playlist page by page (`GET /api/songs?sort=plays&limit=100&offset=N`) and keeps the server order — most played first, ties by newest. A dedupe/no-progress guard stops safely against older servers that ignore `offset`, and loading is capped at 100 pages.
- **Plays are reported to the platform from the app:** when a track actually starts playing (including background playback and auto-next), the playback service calls `POST /api/songs/{id}/play`, so radio listening updates the site's play counter and ranking. Pause/resume and buffering do not double count; switching tracks or replaying after the end does.
- `PersistentCookieJar` keeps the platform's anonymous `amb_vid` visitor cookie across app restarts, so the server's "one counted play per visitor per song per 10 minutes" rule works correctly for the app.
- Platform API: `GET /api/songs` now supports `sort=plays`, `limit` (up to 500), `offset` and returns `total`; default behaviour without parameters is unchanged (newest 100).
- 12 new JVM unit tests (27 total): multi-page loading, old-server/no-progress stop, short pages with total, cross-page dedupe, page cap, play-report session rules and `PlayResponse`/`total` parsing.
- Updated screenshots, feature graphic, fastlane descriptions (EN/BG) and download page for the all-songs-by-plays radio.

### Changed
- Player subtitle now reads "All songs • ranked by plays • N tracks".
- Version bumped to `versionCode 3` / `versionName 1.2`.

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

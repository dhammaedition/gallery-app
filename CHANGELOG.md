# Changelog

All notable changes to **Gallery** (`com.iarisu.gallery`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versioning follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-30 (Pre-release)

### Added
- **Design System & Navigation:** AMOLED Dark (`#000000` background, `#171717` surfaces, `#A78BFA` accent), Light, and System Default themes with 6 custom accent palettes, edge-to-edge system bars, and 4-tab bottom navigation (`Photos`, `Albums`, `Discover`, `Private`).
- **Photos:** MediaStore integration with `ContentObserver` auto-refresh, chronological ordering, date-based grouping, pinch-to-zoom grid columns (`2`–`5`), floating date pill, filters (`All`, `Photos`, `Videos`, `Favourites`), sorting, multi-selection action bar, and Android 14+ partial access handling.
- **Albums:** Automatic device folder albums, custom album creation, rename, cover selection, favourite albums, hide/unhide albums, sorting, and album detail actions.
- **Discover & Search:** Local smart collections (Screenshots, Selfies, Documents, Videos, Large Files, Recently Added, Recently Viewed, Favourites), offline search, Calendar Timeline, and 64-bit `dHash` duplicate/similar photo detection with Room hash caching.
- **Photo Viewer:** Swipeable `HorizontalPager`, full-resolution decoding, pinch-to-zoom with pan clamping, double-tap zoom, immersive bars toggle, slideshow playback, rotate view, EXIF metadata viewer, downsampled/EXIF-oriented wallpaper setter, Private Vault copy, and `ACTION_VIEW` intent support.
- **Video Player:** Media3 ExoPlayer with play/pause, 10s skip, seek bar, playback speeds (`0.5x`–`2x`), vertical swipe gestures for brightness (left) and volume (right), embedded subtitle toggle, video info sheet, and Room-persisted resume playback.
- **Photo Editor:** Crop presets, rotate, flip, brightness/contrast/saturation/sharpness, 9 filter presets, freehand drawing with undo, text overlays, before/after comparison, restore original, and non-destructive Save Copy.
- **Private Vault:** Salted PBKDF2-HMAC-SHA256 PIN setup/unlock/change with lockout backoff (off main thread), `BiometricPrompt`, chunked Android Keystore AES-256-GCM encryption for media and thumbnails, `FLAG_SECURE` while unlocked, import/export, secure overwrite deletion, and auto-lock on backgrounding.
- **Utilities & Widget:** Recently Deleted (`MediaStore.createTrashRequest`), Storage Analyser, Compress & Resize, EXIF Metadata Removal copy, Collage Maker (2–4 photos), pixel-accurate Colour Picker (`HEX`, `RGB`, `HSL`), home screen photo widget (`360px` `RGB_565`), local JSON settings backup/restore, and periodic WorkManager duplicate hash indexing.
- **About & Transparency:** Version info, What's New, Permissions & Data Usage breakdown, Open-source library licences, and developer profile for Amit Rao.

### Fixed (QA Audit)
- Guarded `Bitmap.CompressFormat.WEBP_LOSSY`/`WEBP_LOSSLESS` behind API 30 checks and moved `windowLightNavigationBar` to `values-v27/themes.xml` for Android 8.0–10 compatibility.
- Eliminated SQLite 999-parameter limit crash risk via chunked `500`-row Room operations in `DuplicateDetector` and `GalleryRepository`.
- Added collision-free `MediaItem.stableKey` (`i_<id>` / `v_<id>`) across all grids and pagers.
- Fixed `OutOfMemoryError` and orientation risk in `MediaOperations.setWallpaper` and added `TRANSPOSE`/`TRANSVERSE` EXIF handling.
- Fixed `VideoPlayerScreen` resume saving on a non-cancellable repository scope, restored window brightness on exit, and paused position polling when paused.
- Fixed `PhotoEditorScreen` and `ColorPickerScreen` preview alignment to exact fitted bitmap aspect ratios.
- Enabled `FLAG_SECURE` in Private Vault, moved PBKDF2 PIN hashing off the UI thread, tightened GCM chunk validation bounds, and cleaned up partial vault files on encryption failure.
- Added `flowOn(Dispatchers.Default)` to heavy repository flows, removed unnecessary calendar regrouping during search input, and downsampled picker grid thumbnails (`300×300`).
- Resolved all Kotlin deprecation/unchecked-cast warnings and all Android Lint errors (`0` errors, `0` Kotlin warnings).
- Expanded local JVM unit tests to 11 passing tests (including a 5,000-item sort/group check).

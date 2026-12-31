# Changelog

All notable changes to **Gallery** (`com.arisu.gallery`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versioning follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.2.0] - Unreleased (Branch: `feature/gallery-complete-redesign`)

### Added
- **Liquid Glass Redesign:** Translucent frosted glass panels, ambient backdrop tinting, optional Android 12+ RenderEffect blur, floating glass capsule bottom navigation (`Floating`, `Docked`, `Minimal`), and colourful accent presets (`Iris`, `Ocean`, `Mint`, `Solar`, `Coral`, `Pearl`, `Custom` HEX).
- **Redesigned Launcher Icon:** Frosted-glass overlapping photo-card emblem on twilight indigo-obsidian adaptive backdrop with matching monochrome themed icon.
- **Customization Centre (Settings):** Background/surface/nav/album styles, custom HEX accent picker, glass opacity, blur intensity, corner radius, local typography (`System`, `Sans`, `Serif`, `Mono`) with weight/text-size/UI-scale sliders and live preview.
- **Photo Editor Expansion:** Exposure, Highlights, Shadows, Warmth, Tint, Hue, Grayscale (`B&W`), Blur, Vignette, Watermark, **Undo/Redo history stack**, and **JPEG/PNG/WEBP export format & quality dialog**.
- **Video Player Expansion:** Picture-in-Picture (API 26+), orientation toggle, and `±100ms` frame-step buttons.
- **Organization & Security:** `Camera` and `Downloads` collections, `Modified` filter and `MODIFIED_DESC` sort, folder pinning (`Pin to top`), optional **App Lock** (PIN/biometric), strip EXIF on export toggle, and offline **Updates** section (opens GitHub Releases in external browser).
- **Open-Source Licence:** Added `LICENSE` (Apache License 2.0 for original source code) and `THIRD_PARTY_NOTICES.md`.

### Changed
- Unified application ID to `com.arisu.gallery` across debug and release builds (`versionCode 3`, `versionName "1.2.0"`).
- Published initial testing debug APK (`Gallery-v1.2.0-app-debug.apk`, `26,418,233` bytes) to isolated orphan branch `release-binaries/v1.2.0-debug`.
- Published verified contrast-fix debug APK (`Gallery-v1.2.0-contrast-fix-app-debug.apk`, `26,824,405` bytes, SHA-256 `b76c88f8…4ec997`) to isolated orphan branch `release-binaries/v1.2.0-contrast-fix-debug`.
- Upgraded `.github/workflows/android-ci.yml` to verify zero forbidden permissions, check `package="com.arisu.gallery"`, build debug/release APKs and AAB, generate SHA-256 checksums, and upload artifacts.

### Fixed
- **Global Theme Contrast & Settings Layout Overlap:** Provided root `LocalContentColor` in `GalleryTheme` and `GlassBackdropBox`, added WCAG 2.1 contrast helpers (`blendWith`, `contrastRatio`, `readableContentColorFor`, `ensureReadableAccentOn`) across all themes/presets/custom HEX accents, changed `SettingsCard` from `Box` to `Column` with `LocalContentColor`, updated selected chip/badge colours to `onPrimaryContainer`, and added `themeContrast_meetsWcagAcrossAllThemesBackgroundsAndAccents` (`26/26` unit tests passing).
- **Startup Permission Flash:** Added synchronous permission resolution and `permissionResolved` guards across Photos, Albums, Timeline, and Discover to eliminate permission screen flashing on cold start.

## [1.1.0] - 2026-12-31 (Branch: `feature/amoled-purple-redesign`)

### Added
- **AMOLED Purple Design Tokens (`Tokens.kt`, `Color.kt`, `Theme.kt`):** Pure `#000000` background, `#0B0B0F` secondary background, `#121216` surface, `#19191F` elevated surface, `#9B72F5` primary purple, `#B58AFF` secondary purple, `#D2BFFF` light purple, `#FFFFFF` / `#A5A5AD` text tokens, `#24242A` divider, and `#CF6679` error.
- **Redesigned Adaptive & Monochrome Icon:** Minimal photo-frame mark inside Android adaptive safe zone on pure `#000000` background with Android 13+ monochrome themed layer (`ic_launcher_monochrome.xml`).
- **4-Tab Bottom Navigation:** `Photos`, `Albums`, `Timeline`, and `Settings` (preserving Discover, Private Vault, Favourites, Trash, Excluded Albums, Editor, Video Player, and all utilities).
- **Dedicated Timeline Tab (`TimelineScreen.kt`):** Month/Year & daily sections, horizontal jump-to-month chips, Jump-to-Month modal sheet, and honest `"Unknown Date"` grouping for items with missing metadata.
- **Categorized Settings (A–G):** Appearance (theme, accent, grid columns 2–5, thumbnail corner radius, compact/comfortable spacing, app language `System / English / हिन्दी`), Gallery (date grouping, default sort, show/hide videos & screenshots, default landing screen, album exclusions), Photo Viewer (pinch/double-tap zoom, immersive mode, info overlay pill, rotation lock), Privacy & Security (Vault, biometric, auto-lock, honest non-encryption notice for hidden folders), Storage & Cache (live thumbnail/temp/app storage inspection + safe cache clear confirmations), Performance, and About (GitHub repo, Changelog, What's New, Privacy Policy, Report an Issue, third-party acknowledgements).
- **Enhanced Search & Viewer:** Persisted local Recent Searches (add, remove, clear all), plural/date search matching, viewer `"Open with…"` external app chooser, viewer delete confirmation dialog, and `Recent` filter chip on Photos.
- **Expanded Hindi Localization (`res/values-hi/strings.xml`):** Complete 1-to-1 Hindi translations (`161` translatable strings, zero missing/extra keys) covering navigation, filters, all 7 Settings sections, dialogs, About, Changelog, Privacy Policy, Hidden Albums, and core screen/tool headers, applied instantly via zero-blocking `SharedPreferences` boot mirror.

### Changed
- Bumped `versionCode = 2` and `versionName = "1.1.0"` while keeping `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`, and package `com.arisu.gallery`.
- Replaced `runBlocking` DataStore reads in `MainActivity` with instant `gallery_boot_prefs` mirror and `bundle.language.enableSplit = false` for offline language switching in AABs.
- Updated public developer identity across the app, strings (EN/HI), Settings, About screen (clickable Instagram `@dhammaedition`), README, and release notes to **ARISU** / **dhammaedition** (*Developer & UI/UX Designer*), and clarified honest unlicensed status.
- Updated home screen widget accent hex to `#9B72F5`, retained adaptive icon XMLs in `mipmap-anydpi-v26` (verified required by AGP 8.6.1), and documented API 31+ widget attributes cleanly.

### Fixed
- Synchronized `appLanguage` and `defaultLandingTab` between DataStore and `gallery_boot_prefs` on writes, JSON imports (preserving backward compatibility with legacy backups), and v1.0.0 upgrades, with immediate activity recreation when an imported backup changes language.
- Fixed stale `Locale.setDefault()` pollution when switching `English → Hindi → System → English` by reading true device locales from `Resources.getSystem().configuration.locales` via `AppLocaleHelper`.
- Hardened `VaultCryptoManager` against truncated end sentinels (`readIntStrict`) and path traversal, cleared PIN `CharArray`/`PBEKeySpec` memory after PBKDF2 hashing in `PinManager`, sanitized temp preview extensions in `VaultRepository`, stripped `..` segments in `MediaOperations.copyMediaToFolder`, and enforced canonical `cacheDir` boundary checks in `CacheManager`.
- Fixed `ModifierParameter` warning on `GalleryEmptyState` and resolved all actionable Android Lint warnings (`0` errors, `0` Kotlin warnings).
- Expanded JVM unit test suite from `11` to `20` passing tests (covering locale transitions, boot-pref sync, Android API 26–37 permission matrix & partial photo access, PIN format validation, and cache path safety).

## [1.0.0] - 2026-12-30 (Pre-release)

### Added
- **Design System & Navigation:** AMOLED Dark (`#000000` background, `#171717` surfaces, `#A78BFA` accent), Light, and System Default themes with 6 custom accent palettes, edge-to-edge system bars, and 4-tab bottom navigation (`Photos`, `Albums`, `Discover`, `Private`).
- **Photos:** MediaStore integration with `ContentObserver` auto-refresh, chronological ordering, date-based grouping, pinch-to-zoom grid columns (`2`–`5`), floating date pill, filters (`All`, `Photos`, `Videos`, `Favourites`), sorting, multi-selection action bar, and Android 14+ partial access handling.
- **Albums:** Automatic device folder albums, custom album creation, rename, cover selection, favourite albums, hide/unhide albums, sorting, and album detail actions.
- **Discover & Search:** Local collections (Screenshots, Selfies, Documents, Videos, Large Files, Recently Added, Recently Viewed, Favourites), offline search, Calendar Timeline, and 64-bit `dHash` duplicate/similar photo detection with Room hash caching.
- **Photo Viewer:** Swipeable `HorizontalPager`, full-resolution decoding, pinch-to-zoom with pan clamping, double-tap zoom, immersive bars toggle, slideshow playback, rotate view, EXIF metadata viewer, downsampled/EXIF-oriented wallpaper setter, Private Vault copy, and `ACTION_VIEW` intent support.
- **Video Player:** Media3 ExoPlayer with play/pause, 10s skip, seek bar, playback speeds (`0.5x`–`2x`), vertical swipe gestures for brightness (left) and volume (right), embedded subtitle toggle, video info sheet, and Room-persisted resume playback.
- **Photo Editor:** Crop presets, rotate, flip, brightness/contrast/saturation/sharpness, 9 filter presets, freehand drawing with undo, text overlays, before/after comparison, restore original, and non-destructive Save Copy.
- **Private Vault:** Salted PBKDF2-HMAC-SHA256 PIN setup/unlock/change with lockout backoff (off main thread), `BiometricPrompt`, chunked Android Keystore AES-256-GCM encryption for media and thumbnails, `FLAG_SECURE` while unlocked, import/export, secure overwrite deletion, and auto-lock on backgrounding.
- **Utilities & Widget:** Recently Deleted (`MediaStore.createTrashRequest`), Storage Analyser, Compress & Resize, EXIF Metadata Removal copy, Collage Maker (2–4 photos), pixel-accurate Colour Picker (`HEX`, `RGB`, `HSL`), home screen photo widget (`360px` `RGB_565`), local JSON settings backup/restore, and periodic WorkManager duplicate hash indexing.
- **About & Transparency:** Version info, What's New, Permissions & Data Usage breakdown, Open-source library licences, and developer profile.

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

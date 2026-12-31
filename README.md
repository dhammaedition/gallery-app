<div align="center">

<img src="docs/assets/banner.svg" alt="Gallery — Privacy-focused, fully offline Android gallery" width="100%" />

<br />

[![Version](https://img.shields.io/badge/Version-1.2.0-8B7CFF?style=flat-square)](docs/RELEASE_NOTES_v1.2.0.md)
[![Package](https://img.shields.io/badge/Package-com.arisu.gallery-1F2347?style=flat-square)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](gradle/libs.versions.toml)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=android&logoColor=white)](gradle/libs.versions.toml)
[![Android API](https://img.shields.io/badge/Android-8.0%20–%2015%20(API%2026–35)-34D399?style=flat-square)](app/build.gradle.kts)
[![Offline](https://img.shields.io/badge/Network-100%25%20Offline-0F3D4B?style=flat-square)](#6-permissions-and-privacy)
[![License](https://img.shields.io/badge/License-Apache%202.0-67E8F9?style=flat-square)](LICENSE)

**YOUR MEMORIES. YOUR SPACE.**

</div>

---

## 1. Introduction

**Gallery** is a privacy-focused, fully offline native Android gallery for photos and videos. Built with Kotlin, Jetpack Compose, and Material 3, it connects directly to Android's **MediaStore** with a Liquid Glass-inspired AMOLED interface, non-destructive photo editing, Media3 video playback, customizable themes and typography, and an encrypted local Private Vault.

The application declares no internet permission, requires no account, and contains no analytics, telemetry, ads, or cloud services.

---

## 2. Current Version & Application Identity

| Property | Value |
| :--- | :--- |
| **App Name** | Gallery |
| **Application ID** | `com.arisu.gallery` (unified for debug and release) |
| **Current Version** | `1.2.0` (`versionCode 3`) |
| **Branch** | `feature/gallery-complete-redesign` |
| **Minimum SDK** | Android 8.0 Oreo (`minSdk 26`) |
| **Target / Compile SDK** | Android 15 (`targetSdk 35`, `compileSdk 35`) |
| **Languages** | English (default), Hindi (`values-hi`) |
| **Developer** | ARISU (`dhammaedition`) |
| **Licence** | [Apache License 2.0](LICENSE) (original code) |
| **Repository** | `dhammaedition/gallery-app` (Public) |

> **Upgrade Note:** The unified `com.arisu.gallery` application ID is a distinct Android app identity relative to earlier pre-release builds, so app-private data (settings, favourites, Private Vault) does not migrate automatically. Export settings and restore any vaulted media before uninstalling an older build.

---

## 3. Feature Overview

### Photos & Media Browsing
- Retrieves actual device photos and videos via **Android MediaStore** with live `ContentObserver` refresh.
- Chronological ordering with date grouping (`Today`, `Yesterday`, formatted dates) and a floating date header pill while scrolling.
- Adjustable grid columns (`2`–`5`) via toolbar toggle or two-finger **pinch-to-zoom**.
- Filter chips (`All`, `Photos`, `Videos`, `Recent`, `Modified`, `Favourites`) and sorting (Newest, Oldest, Recently modified, Name A–Z / Z–A, Largest / Smallest).
- Multi-selection bar for sharing, favouriting, copying/adding to albums, and moving to Trash with confirmation.
- Synchronous permission state resolution eliminates startup permission-screen flashing, with full handling for Android 14+ partial access (`READ_MEDIA_VISUAL_USER_SELECTED`), denial, permanent denial (**Open App Settings**), and revocation.

### Albums & Timeline
- Automatic folder albums (`Camera`, `Screenshots`, `Downloads`, and all device media directories).
- Custom album creation, renaming, cover selection, favouriting, **folder pinning** (`Pin to top`), excluding/restoring from browsing, and safe deletion of custom albums without deleting media files.
- Compact, grid, and card album layouts with sorting by name, item count, update date, or favourites first.
- Dedicated **Timeline** tab grouping actual media metadata by month/year and day, with horizontal jump-to-month chips, Jump-to-Month sheet, and `"Unknown Date"` handling for items missing timestamps.

### Discover, Search & Utilities
- Local collections: `Camera`, `Screenshots`, `Downloads`, `Selfies`, `Documents`, `Videos`, `Large Files`, `Recently Added`, `Recently Viewed`, and `Favourites`.
- Offline search across filenames, folder names, relative paths, MIME types, media types, and formatted dates with persisted **Recent searches**.
- **Calendar Timeline** grouped month by month.
- **Duplicate & Similar Photo Detection** using local 64-bit difference hashing (`dHash`) cached in Room with chunked queries and a "Keep best" cleanup flow.
- **Recently Deleted** (`MediaStore.createTrashRequest`) with restore, permanent delete, Empty Trash, and days-remaining indicator.
- **Storage Analyser**, **Compress & Resize**, **EXIF Metadata Removal** copy tool, **Collage Maker** (2–4 photos), and pixel-accurate **Colour Picker** (`HEX`, `RGB`, `HSL`).
- **Home Screen Photo Widget** (`GalleryPhotoWidgetProvider`) with refresh action and downsampled `360px` `RGB_565` decoding.

---

## 4. Screenshots

> **Screenshots pending:** Real device screenshots have not yet been captured for `v1.2.0` because this environment has no physical Android device attached. No mock or fabricated screenshots are included.

Planned captures for `docs/screenshots/` once device QA completes:

| Screen | Filename | Description |
| :--- | :--- | :--- |
| Photos | `photos_grid_amoled.png` | Liquid Glass AMOLED grid with floating bottom navigation |
| Albums | `albums_screen.png` | Pinned, automatic, and custom albums |
| Timeline | `timeline_screen.png` | Month/year and daily timeline with jump chips |
| Discover | `discover_screen.png` | Local collections and offline utilities |
| Photo Viewer | `photo_viewer.png` | Full-screen viewer with controls and EXIF sheet |
| Video Player | `video_player.png` | Media3 player with PiP, frame step, and gesture HUD |
| Photo Editor | `photo_editor.png` | Adjustments, filters, undo/redo, and export dialog |
| Private Vault | `private_vault.png` | Encrypted vault lock screen |
| Settings | `settings_customization.png` | Liquid Glass customization centre and typography preview |

---

## 5. Installation Instructions

### Option A: Download Latest Verified `v1.2.0` Debug APK (Contrast Fix — Recommended)

The latest verified debug APK (`com.arisu.gallery`, `versionName 1.2.0`, `versionCode 3`) includes the global theme contrast, WCAG accent readability, and Settings `SettingsCard` layout fixes (confirmed on a physical Motorola device):

- **Direct download:** [Gallery-v1.2.0-contrast-fix-app-debug.apk](https://raw.githubusercontent.com/dhammaedition/gallery-app/release-binaries/v1.2.0-contrast-fix-debug/Gallery-v1.2.0-contrast-fix-app-debug.apk)
- **File size:** `26,824,405` bytes
- **SHA-256:** `b76c88f8b0d11755620b69ef0605429b5353af521b856a743d838c586e4ec997`
- **Signing:** Android Debug key (for testing — not a signed production release)

Verify integrity after downloading:

```bash
sha256sum Gallery-v1.2.0-contrast-fix-app-debug.apk
# Expected: b76c88f8b0d11755620b69ef0605429b5353af521b856a743d838c586e4ec997
```

Install on Android:
1. Open `Gallery-v1.2.0-contrast-fix-app-debug.apk` from your Files app or Downloads.
2. Allow installation from that source if Android prompts you.
3. Tap **Install**, launch **Gallery**, and choose your preferred media access level.

Or install via ADB:

```bash
adb install -r Gallery-v1.2.0-contrast-fix-app-debug.apk
```

### Option B: Unsigned Release APK / AAB

Release outputs (`app-release-unsigned.apk` and `app-release.aab`) are R8-minified and resource-shrunk, and remain **unsigned** until signed with a legitimate release keystore. Unsigned APKs cannot be installed directly on Android without signing first.

### Preserved Historical Pre-releases & Builds

- **Original `v1.2.0` Debug Build (pre-contrast-fix):** Preserved on branch `release-binaries/v1.2.0-debug` ([Gallery-v1.2.0-app-debug.apk](https://raw.githubusercontent.com/dhammaedition/gallery-app/release-binaries/v1.2.0-debug/Gallery-v1.2.0-app-debug.apk), `26,418,233` bytes, SHA-256 `f0fa6c396851f1b66f274f9a1615fbc9c8c240087db2fcd52ea8b22ed460be13`).
- **v1.1.0 Debug Binary Branch:** Preserved at branch `release-binaries/v1.1.0-debug`.
- **Gallery v1.0.0 Pre-release:** Available on [GitHub Releases](https://github.com/dhammaedition/gallery-app/releases/tag/v1.0.0) (preserved baseline).

---

## 6. Permissions and Privacy

Gallery explicitly strips network permissions in [`app/src/main/AndroidManifest.xml`](app/src/main/AndroidManifest.xml) using `tools:node="remove"`:

- `android.permission.INTERNET` — **Removed**
- `android.permission.ACCESS_NETWORK_STATE` — **Removed**

Permissions declared in the merged manifest:

| Permission | Purpose |
| :--- | :--- |
| `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` | Read device photos and videos on Android 13+ |
| `READ_MEDIA_VISUAL_USER_SELECTED` | Partial selected-media access on Android 14+ |
| `READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"`) | Media access on Android 12 and below |
| `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`) | Saving edited/exported copies on Android 8–9 |
| `ACCESS_MEDIA_LOCATION` | Optional GPS EXIF tags in photo details |
| `SET_WALLPAPER` | Apply photos as Home/Lock screen wallpaper |
| `USE_BIOMETRIC` / `USE_FINGERPRINT` | Optional biometric unlock for Private Vault and App Lock |
| `VIBRATE` | Selection haptic feedback |
| `WAKE_LOCK` / `RECEIVE_BOOT_COMPLETED` / `FOREGROUND_SERVICE` | Added internally by AndroidX WorkManager for idle duplicate indexing |

`android:allowBackup="false"` and custom backup/data-extraction rules keep the encrypted Private Vault and Room database strictly on-device.

---

## 7. Offline Functionality

Every feature operates locally without an internet connection:
- Media browsing, searching, filtering, sorting, Timeline grouping, and album organization.
- Duplicate detection (`dHash`), Storage Analyser, Collage Maker, Compress/Resize, Colour Picker, and EXIF stripping.
- Photo Viewer, Photo Editor, and Media3 ExoPlayer video playback.
- Encrypted Private Vault, optional App Lock, and local JSON settings backup/restore.
- Bundled English and Hindi resources (`bundle.language.enableSplit = false`).
- **Updates:** **Settings → Updates → Check for updates** opens the GitHub Releases page in your external browser only — the app makes no background network requests.

---

## 8. Customization and Themes

The redesigned Settings screen serves as a full customization centre persisted through DataStore:

- **Themes:** `AMOLED`, `Dark`, `Light`, and `System` default.
- **Accent Colours:** `Iris`, `Ocean`, `Mint`, `Solar`, `Coral`, `Pearl`, and a **Custom HEX** picker with live swatch preview.
- **Liquid Glass Controls:** Background style (`Pure Black`, `Obsidian`, `Midnight`, `Plum Dusk`, `Cool Slate`), Surface style (`Glass`, `Elevated`, `Minimal`), ambient tint toggle, glass opacity (`15%–100%`), optional backdrop blur (`0–32 dp`, Android 12+ `RenderEffect`), and thumbnail corner radius (`0–24 dp`).
- **Layout & Navigation:** Navigation bar style (`Floating` glass capsule, `Docked`, `Minimal`), album appearance (`Cards`, `Grid`, `Compact`), grid columns (`2`–`5`), spacing (`Compact`, `Comfortable`), and default landing tab.
- **Typography:** Local offline font families (`System`, `Sans`, `Serif`, `Mono`), font weight (`Regular`, `Medium`, `Bold`), text size (`85%–130%`), overall UI scale (`90%–115%`), and a **live preview card**.
- **Viewer Options:** Background (`Black`, `Charcoal`, `Light`), fit mode (`Fit`, `Fill`, `1:1`), tap-to-toggle controls, swipe navigation, pinch/double-tap zoom, immersive mode, info pill, rotation lock, and slideshow interval (`1–15s`).
- **Language:** `System`, `English`, or `हिन्दी` (applied instantly via `gallery_boot_prefs`).

---

## 9. Photo Editor Features

Built in [`PhotoEditorScreen.kt`](app/src/main/java/com/arisu/gallery/ui/editor/PhotoEditorScreen.kt) and [`ImageEditorEngine.kt`](app/src/main/java/com/arisu/gallery/core/media/ImageEditorEngine.kt):

- **Crop & Geometry:** Rotate 90°, flip horizontal/vertical, and crop presets (`Full`, `1:1`, `4:3`, `16:9`, `3:4`).
- **Adjustments:** Brightness, Exposure, Contrast, Highlights, Shadows, Saturation, Warmth (Temperature), Tint, Hue (`-180°` to `+180°`), Sharpness, Blur, Vignette (with live preview), and `B&W` Grayscale toggle.
- **Filters:** 9 presets (`Original`, `Vivid`, `Warm`, `Cool`, `Noir`, `Fade`, `Dramatic`, `Sepia`, `Mint`).
- **Draw & Text:** Freehand drawing canvas with brush size and colour swatches, text overlays, and optional corner watermark.
- **History & Compare:** Multi-step **Undo / Redo** stack, before/after original toggle, and reset control.
- **Safe Export:** Choose `JPEG`, `PNG`, or `WEBP` and quality (`50%–100%`). Saved copies are written cleanly to `Pictures/Gallery/Edited` without overwriting original photos or carrying source EXIF metadata.

---

## 10. Video Player Features

Powered by **AndroidX Media3 ExoPlayer** in [`VideoPlayerScreen.kt`](app/src/main/java/com/arisu/gallery/ui/viewer/VideoPlayerScreen.kt):

- Play/pause, double-tap toggle, seek bar, `±10s` skip, and `±100ms` **frame-step** controls.
- Playback speed menu (`0.5x`, `0.75x`, `1.0x`, `1.25x`, `1.5x`, `2.0x`).
- **Picture-in-Picture** mode (API 26+ feature check with clamped aspect ratio).
- **Orientation toggle** (portrait / sensor landscape, restored on exit).
- Vertical drag gestures for **brightness** (left) and **volume** (right) with HUD indicator.
- Embedded subtitle track toggle, video info sheet, and Room-persisted playback resume position.

---

## 11. Private Vault and Security

- **Encryption:** Chunked **AES-256-GCM** using random per-chunk IVs and keys managed by **Android Keystore** inside app-private storage (including encrypted thumbnails), with strict truncation detection and path-traversal guards.
- **PIN Protection:** Raw PINs are never stored. PINs use salted **PBKDF2-HMAC-SHA256** (`120,000` iterations) off the main thread, brute-force lockout backoff, and in-memory buffer wiping.
- **Biometrics & App Lock:** Optional `BiometricPrompt` unlock for Private Vault and optional **App Lock** gate at launch (Settings → Privacy & Security).
- **Screen & Cache Safety:** `FLAG_SECURE` while the vault is unlocked blocks screenshots and hides content from Recents. Safe thumbnail/temp cache clearing enforces canonical path checks inside `cacheDir` so original media and vaulted files are never touched.
- **Honest Folder Exclusion Note:** Hiding/excluding an album only removes it from Gallery browsing — it does **not** encrypt files on disk. Use Private Vault for encrypted storage.

---

## 12. Technical Stack

| Layer | Technology | Version |
| :--- | :--- | :--- |
| Language | Kotlin | `2.0.21` |
| UI | Jetpack Compose (Material 3) | BOM `2024.10.01` |
| Architecture | MVVM + Repository Pattern | — |
| Build Tooling | Android Gradle Plugin / Gradle / KSP | `8.6.1` / `8.8` / `2.0.21-1.0.27` |
| Navigation | AndroidX Navigation Compose | `2.8.4` |
| Database | Room | `2.6.1` |
| Preferences | DataStore Preferences | `1.1.1` |
| Image Loading | Coil (`coil-compose`, `coil-video`) | `2.7.0` |
| Video | AndroidX Media3 (ExoPlayer) | `1.4.1` |
| Security | Android Keystore + AndroidX Biometric | `1.1.0` |
| Background Work | WorkManager | `2.9.1` |
| Metadata & Storage | ExifInterface / DocumentFile / MediaStore | `1.3.7` / `1.0.1` |
| Testing | JUnit 4 / Kotlinx Coroutines Test | `4.13.2` / `1.9.0` |

---

## 13. Supported Android Versions

Verified from [`app/build.gradle.kts`](app/build.gradle.kts):

- **Minimum SDK:** `26` (Android 8.0 Oreo)
- **Target SDK:** `35` (Android 15)
- **Compile SDK:** `35` (Android 15)
- **16 KB Page-Size Support:** Both bundled `arm64-v8a` native libraries (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`) are verified `0x4000` (16 KB) ELF-aligned.

> **Physical-device testing note:** Automated JVM unit tests (`25/25`), Android Lint (`0` errors), R8 release builds, manifest audits, and 16 KB ELF alignment checks pass in CI/VM. Real-device testing on Android 13–17 (including launcher icon rendering, backdrop blur, PiP, and permissions) is still pending.

---

## 14. Build Instructions

### Prerequisites
- JDK 17 (or JDK 21)
- Android SDK Platform 35 and Build Tools 35.0.0

### Commands

```bash
git clone https://github.com/dhammaedition/gallery-app.git
cd gallery-app

# Run JVM unit tests (25 tests)
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Build debug APK
./gradlew assembleDebug

# Build unsigned release APK & AAB
./gradlew assembleRelease bundleRelease
```

### Signed Release Builds

Copy `keystore.properties.example` to `keystore.properties` (git-ignored) and supply your keystore credentials, or pass `GALLERY_KEYSTORE_PATH`, `GALLERY_STORE_PASSWORD`, `GALLERY_KEY_ALIAS`, and `GALLERY_KEY_PASSWORD` environment variables before running `./gradlew assembleRelease bundleRelease`.

---

## 15. Project Structure

```text
gallery-app/
├── .github/
│   ├── ISSUE_TEMPLATE/
│   │   ├── bug_report.md
│   │   └── feature_request.md
│   ├── workflows/
│   │   └── android-ci.yml
│   └── pull_request_template.md
├── app/
│   ├── schemas/                             # Exported Room database schemas
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/arisu/gallery/
│   │   │   │   ├── GalleryApplication.kt    # App container, Coil cache, WorkManager
│   │   │   │   ├── MainActivity.kt          # Edge-to-edge host, App Lock, SplashScreen, ACTION_VIEW
│   │   │   │   ├── core/
│   │   │   │   │   ├── common/              # AppLocaleHelper, CacheManager, DateGrouping, FormatUtils, PermissionHelper
│   │   │   │   │   ├── database/            # Room entities, DAOs, GalleryDatabase
│   │   │   │   │   ├── datastore/           # DataStore preferences, boot mirror & JSON backup/restore
│   │   │   │   │   ├── media/               # MediaStore, EXIF, ImageEditorEngine, DuplicateDetector, Utilities
│   │   │   │   │   ├── security/            # Keystore AES-256-GCM, PBKDF2 PIN, BiometricPrompt
│   │   │   │   │   ├── theme/               # LiquidGlass, Color, Type, Theme, Tokens
│   │   │   │   │   └── work/                # Periodic idle duplicate hash indexing worker
│   │   │   │   ├── data/
│   │   │   │   │   ├── model/               # Immutable domain models
│   │   │   │   │   └── repository/          # GalleryRepository & VaultRepository
│   │   │   │   └── ui/
│   │   │   │       ├── albums/              # Albums & AlbumDetail screens/ViewModel
│   │   │   │       ├── components/          # Shared thumbnail cells, dialogs & sheets
│   │   │   │       ├── discover/            # Discover, Search, Calendar, Duplicates
│   │   │   │       ├── editor/              # PhotoEditorScreen
│   │   │   │       ├── navigation/          # GalleryNavHost & Liquid Glass bottom bar
│   │   │   │       ├── photos/              # PhotosScreen & PhotosViewModel
│   │   │   │       ├── settings/            # SettingsScreen, HiddenAlbums, About, Licences
│   │   │   │       ├── timeline/            # Dedicated Month/Day Timeline tab
│   │   │   │       ├── trash/               # Recently Deleted screen
│   │   │   │       ├── utilities/           # Storage Analyser, Image Tools, Collage, Colour Picker
│   │   │   │       ├── vault/               # Encrypted Private Vault screen
│   │   │   │       ├── viewer/              # PhotoViewer, VideoPlayer (PiP), ViewerSession
│   │   │   │       └── widget/              # GalleryPhotoWidgetProvider
│   │   │   ├── res/                         # Adaptive/monochrome icons, EN/HI strings, themes, XML
│   │   │   └── AndroidManifest.xml
│   │   └── test/                            # Local JVM unit tests (25 tests)
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── docs/
│   ├── assets/banner.svg                    # Repository README banner
│   ├── RELEASE_NOTES_v1.1.0.md              # Historical draft notes (v1.1.0)
│   └── RELEASE_NOTES_v1.2.0.md              # Draft release notes (v1.2.0)
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── CHANGELOG.md
├── CONTRIBUTING.md
├── LICENSE                                  # Apache License 2.0
├── SECURITY.md
├── THIRD_PARTY_NOTICES.md                   # Dependency licence attributions
├── build.gradle.kts
├── gradle.properties
├── keystore.properties.example
├── settings.gradle.kts
└── README.md
```

---

## 16. Licence

Original source code in this repository is licensed under the **[Apache License 2.0](LICENSE)** (`Copyright 2026 ARISU (dhammaedition)`).

---

## 17. Third-Party Acknowledgements

Gallery does not claim ownership of any third-party dependency. See **[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)** for full attributions covering Kotlin, Jetpack Compose, AndroidX, Media3, Coil, and JUnit 4.

---

## 18. Contribution Guidelines

Contributions are welcome via pull request. Read **[CONTRIBUTING.md](CONTRIBUTING.md)** for branch workflow, offline/privacy rules, code conventions, and verification commands. For security issues, see **[SECURITY.md](SECURITY.md)**.

---

## 19. Developer

**ARISU**  
Developer & UI/UX Designer  
Brand: `dhammaedition`  
Instagram: [https://www.instagram.com/dhammaedition/](https://www.instagram.com/dhammaedition/)

Building thoughtful digital experiences with an interest in Android development, interface design, privacy and usability.

---

## 20. Changelog and Releases

- Full change history: **[CHANGELOG.md](CHANGELOG.md)**
- Draft `v1.2.0` release notes: **[docs/RELEASE_NOTES_v1.2.0.md](docs/RELEASE_NOTES_v1.2.0.md)**
- Releases page: **[github.com/dhammaedition/gallery-app/releases](https://github.com/dhammaedition/gallery-app/releases)**

*Disclaimer: Pre-release debug APKs are provided for testing and evaluation. Keep backups of important media before testing deletion, Trash, metadata removal, or Private Vault workflows.*

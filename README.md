# Gallery

> **YOUR MEMORIES. YOUR SPACE.**

A clean, modern, offline-first Android gallery application built for a simple and private photo browsing experience.

---

## 1. Introduction

**Gallery** (`com.iarisu.gallery`) is a native Android photo and video gallery designed around privacy, pure AMOLED aesthetics, and completely offline local storage. It connects directly to Android's **MediaStore** with no cloud accounts, no trackers, no advertisements, and zero network permissions.

## 2. App Overview

| Property | Value |
| :--- | :--- |
| **App Name** | Gallery |
| **Package Name** | `com.iarisu.gallery` (debug: `com.iarisu.gallery.debug`) |
| **Version** | `1.0.0` (versionCode `1`) |
| **Developer** | Amit Rao |
| **Platform** | Android (Kotlin + Jetpack Compose) |
| **Minimum Android Version** | Android 8.0 Oreo (`minSdk 26`) |
| **Target / Compile Android Version** | Android 15 (`targetSdk 35`, `compileSdk 35`) |
| **Repository Visibility** | Private |
| **Release Status** | Pre-release (`v1.0.0` debug APK — pending physical-device testing) |

## 3. Key Features

### Photos
- Loads actual device photos and videos directly via **Android MediaStore** with live `ContentObserver` refresh.
- Chronological ordering and date-based grouping (`Today`, `Yesterday`, formatted dates).
- Adjustable grid columns (`2`–`5`) via toolbar toggle or two-finger **pinch-to-zoom** gesture.
- Floating date header pill while scrolling.
- Filter chips (`All`, `Photos`, `Videos`, `Favourites`) and sorting options (Newest, Oldest, Name A–Z / Z–A, Size Largest / Smallest).
- Multi-selection with contextual action bar (Share, Favourite/Unstar, Copy/Add to Album, Move to Trash).
- Android 14+ partial photo access (`READ_MEDIA_VISUAL_USER_SELECTED`) banner and graceful permission handling.

### Albums
- Automatic albums derived from device folders (`Camera`, `Screenshots`, `Downloads`, etc.).
- Create, rename, favourite, hide/unhide, and delete custom albums (without deleting underlying media).
- Custom album cover selection and album sorting (Name, Item count, Recently updated, Favourites first).
- Quick shortcuts to **Recently Deleted** and **Hidden Albums**.

### Discover & Search
- Local smart collections: Screenshots, Selfies, Documents, Videos, Large Files, Recently Added (last 30 days), Recently Viewed, and Favourites.
- Offline search across filenames, folder names, month/year labels, and media types.
- **Calendar Timeline** grouped month by month.
- **Duplicate & Similar Photo Detection** using local 64-bit perceptual difference hashing (`dHash`) cached in Room, with chunked pruning and a one-tap "Keep best" cleanup flow.

### Photo Viewer & Video Player
- Full-screen swipeable `HorizontalPager` with full-resolution image decoding (`Size.ORIGINAL`).
- Pinch-to-zoom (with viewport pan clamping), double-tap zoom, and tap-to-toggle immersive controls.
- Favourite toggle, share, trash, rotate view, set as Home/Lock/Both wallpaper (downsampled and EXIF-oriented), copy to Private Vault, slideshow playback, and **EXIF Metadata** details sheet.
- External `ACTION_VIEW` support for opening images and videos from other apps.
- **Media3 ExoPlayer** video player with play/pause, 10s rewind/forward, seek bar, playback speed (`0.5x`–`2x`), vertical swipe gestures for **brightness** (left) and **volume** (right), embedded subtitle toggle, video info sheet, and Room-persisted resume playback.

### Built-in Photo Editor
- Rotate, horizontal/vertical flip, and crop presets (`Full`, `1:1`, `4:3`, `16:9`, `3:4`).
- Brightness, contrast, saturation, and sharpness sliders.
- 9 colour filter presets (`Original`, `Vivid`, `Warm`, `Cool`, `Noir`, `Fade`, `Dramatic`, `Sepia`, `Mint`).
- Freehand drawing canvas with colour swatches and undo, plus text overlay support.
- Before/after comparison toggle and restore original reset.
- Non-destructive **Save Copy** exporting to `Pictures/Gallery/Edited` — originals are never silently overwritten.

### Private Vault
- Salted **PBKDF2-HMAC-SHA256** (`120,000` iterations) PIN setup, verification, and change flow executed off the UI thread with brute-force lockout backoff.
- Optional **BiometricPrompt** authentication.
- Hardware-backed chunked **AES-256-GCM** encryption via **Android Keystore** inside app-private storage (including encrypted thumbnails).
- Import from device gallery (with optional move-to-trash prompt for the public original), in-memory full photo viewing, export back to `Pictures/Gallery Restored`, and secure zero-overwrite deletion.
- `FLAG_SECURE` enabled while unlocked to block screenshots and hide content from Recents, plus automatic lock and temp-file cleanup on app backgrounding.

### Utilities, Widget & Settings
- **Recently Deleted** (`MediaStore.createTrashRequest`) with restore, permanent erase, Empty Trash, and days-remaining indicator.
- **Storage Analyser** showing device free space, category breakdown, and largest folders.
- **Compress & Resize** tool saving optimized copies safely.
- **Metadata Removal** saving clean copies stripped of EXIF/GPS metadata.
- **Collage Maker** supporting 2–4 photo rounded grid layouts.
- **Colour Picker** sampling pixel-accurate `HEX`, `RGB`, and `HSL` values with clipboard copy.
- **Home Screen Photo Widget** (`GalleryPhotoWidgetProvider`) showing a random photo with refresh control (downsampled to `360px` `RGB_565`).
- **Settings**: AMOLED Dark, Light, and System Default themes, 6 custom accent palettes, grid/display preferences, animation & haptic toggles, vault auto-lock & biometric controls, hidden folder management, and **local JSON backup/restore** via Storage Access Framework.
- **About** screen with version details, privacy & permissions transparency, open-source library licences, and developer profile.

## 4. Screenshots

> **Screenshots placeholder:** Real device screenshots have not yet been captured because this release has not completed physical-device testing.

Once tested on an Android device, capture and add the following screenshots under `docs/screenshots/`:

- `photos_grid_amoled.png` — Main Photos tab (AMOLED Dark theme, date-grouped grid)
- `albums_screen.png` — Albums tab with automatic & custom albums
- `discover_screen.png` — Discover smart collections & offline utilities
- `photo_viewer.png` — Immersive full-screen Photo Viewer with controls visible
- `video_player.png` — Media3 ExoPlayer Video Player with controls / gesture HUD
- `photo_editor.png` — Built-in Photo Editor with filters & adjustments
- `private_vault.png` — Private Vault PIN / lock screen
- `settings_theme.png` — Settings screen showing theme & accent options

## 5. App Preview

> **App preview placeholder:** No screen recording or promotional GIF is currently included. You can add a short demo clip or GIF here after physical-device verification.

## 6. Technology Stack

| Layer | Technology | Version |
| :--- | :--- | :--- |
| Language | Kotlin | `2.0.21` |
| UI Framework | Jetpack Compose (Material 3) | BOM `2024.10.01` |
| Architecture | MVVM + Repository Pattern | — |
| Build Tooling | Android Gradle Plugin / Gradle / KSP | `8.6.1` / `8.8` / `2.0.21-1.0.27` |
| Navigation | AndroidX Navigation Compose | `2.8.4` |
| Local Database | Room | `2.6.1` |
| Preferences | DataStore Preferences | `1.1.1` |
| Image Loading | Coil (`coil-compose`, `coil-video`) | `2.7.0` |
| Video Playback | AndroidX Media3 (ExoPlayer) | `1.4.1` |
| Security & Auth | Android Keystore (AES-256-GCM) + AndroidX Biometric | `1.1.0` |
| Background Work | WorkManager | `2.9.1` |
| Metadata | AndroidX ExifInterface | `1.3.7` |
| Storage | Android MediaStore (Scoped Storage) + DocumentFile | `1.0.1` |
| Testing | JUnit 4 + Kotlinx Coroutines Test | `4.13.2` / `1.9.0` |

## 7. Minimum & Target Android Versions

Verified directly from [`app/build.gradle.kts`](app/build.gradle.kts):

- **Minimum SDK:** `26` (Android 8.0 Oreo)
- **Target SDK:** `35` (Android 15)
- **Compile SDK:** `35` (Android 15)

## 8. How to Download the APK from GitHub Releases

1. Sign in to GitHub with an authorized account that has access to this private repository.
2. Open the **Releases** page for `dhammaedition/gallery-app`.
3. Select **Gallery v1.0.0** (marked as a **Pre-release**).
4. Under **Assets**, download `Gallery-app-debug.apk`.
5. Optionally verify integrity using SHA-256:
   ```bash
   sha256sum Gallery-app-debug.apk
   # Expected: 3fb1e342de5bd753b96295180dbdbc91421cd22749a6e63a0b5e2e5050095024
   ```

## 9. Installation Instructions

### Direct Install on Android
1. Download `Gallery-app-debug.apk` to your phone.
2. Open the downloaded file from your Files app or browser Downloads.
3. If prompted, allow your browser/file manager to install unknown apps.
4. Tap **Install**, then launch **Gallery** and grant local media access when prompted.

### Install via ADB
```bash
adb install -r Gallery-app-debug.apk
```

> **Note:** `v1.0.0` is a **debug build** (`com.iarisu.gallery.debug`), not a signed Play Store release build.

## 10. How to Build from Source

### Prerequisites
- JDK 17 (or JDK 21)
- Android Studio (Ladybug or newer recommended) or Android SDK command-line tools
- Android SDK Platform 35 and Build Tools 35.0.0

### Build Commands
```bash
git clone https://github.com/dhammaedition/gallery-app.git
cd gallery-app

# Run local unit tests
./gradlew :app:testDebugUnitTest

# Run Android Lint checks
./gradlew :app:lintDebug

# Build debug APK
./gradlew :app:assembleDebug
```
Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

### Signed Release Build (for future distribution)
1. Copy `keystore.properties.example` to `keystore.properties` (git-ignored) and configure your keystore credentials, or set `GALLERY_KEYSTORE_PATH`, `GALLERY_STORE_PASSWORD`, `GALLERY_KEY_ALIAS`, and `GALLERY_KEY_PASSWORD` environment variables.
2. Run:
   ```bash
   ./gradlew :app:bundleRelease :app:assembleRelease
   ```

## 11. Project Structure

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
│   │   │   ├── java/com/iarisu/gallery/
│   │   │   │   ├── GalleryApplication.kt    # DI container, Coil cache, WorkManager
│   │   │   │   ├── MainActivity.kt          # Edge-to-edge host, SplashScreen, ACTION_VIEW
│   │   │   │   ├── core/
│   │   │   │   │   ├── common/              # FormatUtils, PermissionHelper, DateGrouping
│   │   │   │   │   ├── database/            # Room entities, DAOs, GalleryDatabase
│   │   │   │   │   ├── datastore/           # DataStore preferences & JSON backup/restore
│   │   │   │   │   ├── media/               # MediaStore, EXIF, Editor, DuplicateDetector, Utilities
│   │   │   │   │   ├── security/            # Keystore AES-256-GCM, PBKDF2 PIN, BiometricPrompt
│   │   │   │   │   ├── theme/               # AMOLED, Light, System themes & 6 custom accents
│   │   │   │   │   └── work/                # Periodic idle duplicate hash indexing worker
│   │   │   │   ├── data/
│   │   │   │   │   ├── model/               # Immutable domain models
│   │   │   │   │   └── repository/          # GalleryRepository & VaultRepository
│   │   │   │   └── ui/
│   │   │   │       ├── albums/              # Albums & AlbumDetail screens/ViewModel
│   │   │   │       ├── components/          # Shared thumbnail cells, dialogs & sheets
│   │   │   │       ├── discover/            # Discover, Search, Calendar, Duplicates
│   │   │   │       ├── editor/              # PhotoEditorScreen
│   │   │   │       ├── navigation/          # GalleryNavHost & bottom navigation
│   │   │   │       ├── photos/              # PhotosScreen & PhotosViewModel
│   │   │   │       ├── settings/            # Settings, HiddenAlbums, About, Licences
│   │   │   │       ├── trash/               # Recently Deleted screen
│   │   │   │       ├── utilities/           # Storage Analyser, Image Tools, Collage, Colour Picker
│   │   │   │       ├── vault/               # Encrypted Private Vault screen
│   │   │   │       ├── viewer/              # PhotoViewer, VideoPlayer, ViewerSession
│   │   │   │       └── widget/              # GalleryPhotoWidgetProvider
│   │   │   ├── res/                         # Layouts, adaptive icons, strings, themes, XML configs
│   │   │   └── AndroidManifest.xml
│   │   └── test/                            # Local JVM unit tests (11 tests)
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── keystore.properties.example
├── gradlew / gradlew.bat
├── CHANGELOG.md
├── CONTRIBUTING.md
├── SECURITY.md
└── README.md
```

## 12. Permissions & Privacy

Gallery explicitly strips network permissions in `AndroidManifest.xml` using `tools:node="remove"`:
- `android.permission.INTERNET` — **Removed**
- `android.permission.ACCESS_NETWORK_STATE` — **Removed**

Permissions declared in the merged manifest:
- `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` (Android 13+) — Display device photos and videos locally.
- `READ_MEDIA_VISUAL_USER_SELECTED` (Android 14+) — Support partial selected-media access.
- `READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"`) — Media access on Android 12 and below.
- `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`) — Saving edited/exported copies on Android 8–9.
- `ACCESS_MEDIA_LOCATION` — Optional; reads GPS EXIF tags when viewing photo details.
- `SET_WALLPAPER` — Applies a photo as Home/Lock screen wallpaper.
- `USE_BIOMETRIC` — Optional biometric unlock for Private Vault.
- `VIBRATE` — Subtle haptic feedback during selection.
- AndroidX / WorkManager internal permissions (`WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, dynamic receiver permission).

`android:allowBackup="false"` and custom `backup_rules.xml` / `data_extraction_rules.xml` keep the encrypted Private Vault and database strictly on-device.

## 13. Offline Functionality

All features run locally on-device with no network connection:
- Media browsing, searching, sorting, filtering, and album management.
- Local smart category grouping and `dHash` duplicate detection.
- Photo viewing, editing, compression, resizing, metadata stripping, collage generation, and colour sampling.
- Local video playback via Media3 ExoPlayer.
- Hardware-backed AES-256-GCM Private Vault encryption/decryption.
- Settings backup/restore via local JSON files.

## 14. Known Limitations

- **Debug pre-release only:** `v1.0.0` is an unsigned-release / debug-signed APK (`com.iarisu.gallery.debug`). It has passed automated unit tests, R8 compilation check, and Android Lint (`0` errors), but **has not yet completed physical-device testing**.
- **In-vault video playback:** Encrypted videos inside Private Vault currently display file metadata and offer Export/Restore rather than streaming decrypted video directly inside ExoPlayer.
- **On-device permissions & hardware checks pending:** Android 14+ partial-access dialogs, biometric prompts, Keystore hardware behavior, video codecs, widget resizing, and system trash confirmation sheets still need hands-on testing on physical Android hardware.
- **Configurable placeholders:** Contact Developer, Other Projects, and Privacy Policy URL entries inside the About screen are intentionally left unconfigured until ready for publication.
- **Non-blocking Lint notes:** Targeting SDK 35 (with SDK 36 available), API 31+ widget attributes gracefully ignored on API 26–30, and minor resource/style suggestions remain documented in the QA report.

## 15. Future Improvements

- Direct encrypted video streaming inside Private Vault via a custom Media3 `DataSource`.
- Drag-to-adjust crop handles and repositionable/scalable text overlays in the Photo Editor.
- Optional runtime prompt flow for `ACCESS_MEDIA_LOCATION` directly from the EXIF details sheet.
- Instrumented Compose UI tests (`androidTest`) and physical-device verification matrix.
- Signed Google Play App Bundle (`AAB`) release pipeline.
- Real screenshots and demo preview GIF once device QA completes.

## 16. Developer Information

- **Developer:** Amit Rao
- **Project Name:** Gallery
- **Package Name:** `com.iarisu.gallery`

*(Personal contact details, phone numbers, and private email addresses are intentionally omitted from this repository.)*

## 17. Licence Information

**No licence file is currently included.** All rights remain reserved by **Amit Rao** until a licence is explicitly selected and added. Because this repository is private and unlicensed, this project is **not** currently distributed as open source.

## 18. Disclaimer

This pre-release debug APK (`v1.0.0`) is provided for testing and evaluation on personal devices. Always keep backups of important photographs and videos before testing deletion, trash, metadata modification, or Private Vault workflows. If you uninstall the app or clear its storage while files are stored exclusively inside the encrypted Private Vault without exporting them first, those encrypted files cannot be recovered.

# Gallery v1.2.0 (Draft — Unsigned Release Artifacts)

> **Status:** Draft release notes on branch `feature/gallery-complete-redesign` (`versionCode 3`, `versionName "1.2.0"`). No production release has been published yet. Release keystore signing and physical-device QA remain pending.

## Highlights

- **Unified Application ID:** `com.arisu.gallery` across debug APK, release APK, and release AAB (`versionCode 3`, `versionName "1.2.0"`).
- **Liquid Glass Redesign:** Translucent glass panels, ambient backdrop tinting, optional Android 12+ `RenderEffect` blur, floating glass capsule navigation bar (`Floating`, `Docked`, `Minimal`), and colourful accent presets (`Iris`, `Ocean`, `Mint`, `Solar`, `Coral`, `Pearl`, `Custom` HEX).
- **Redesigned Launcher Icon:** Frosted-glass overlapping photo-frame emblem on a twilight indigo-obsidian backdrop with adaptive foreground/background and Android 13+ monochrome themed icon.
- **Startup Permission Flash Fix:** Synchronous permission state resolution with `permissionResolved` guards across Photos, Albums, Timeline, and Discover — prevents the permission prompt from flashing on cold start when access is already granted.
- **Customization Centre (Settings):**
  - Appearance: theme (`AMOLED`, `Dark`, `Light`, `System`), background style, surface style, custom HEX accent picker, glass opacity, blur intensity, corner radius, nav style, album style, spacing, language.
  - Typography: live preview card, local offline font families (`System`, `Sans`, `Serif`, `Mono`), weight, text size, and UI scale.
  - Photo Viewer: background style, image fit mode (`Fit`, `Fill`, `1:1`), tap toggle, swipe toggle, zoom, immersive mode, rotation, and slideshow interval.
  - Privacy & Security: Private Vault, optional App Lock (PIN/biometric), strip EXIF on export, hidden albums with clear non-encryption note.
  - Updates (100% offline): installed version, bundled changelog, and external browser link to GitHub Releases.
- **Photo Editor Expansion:** Exposure, Highlights, Shadows, Warmth, Tint, Hue, Grayscale (`B&W`), Sharpness, Blur, Vignette, Watermark, **Undo/Redo stack**, and **JPEG/PNG/WEBP export format & quality dialog**. Originals are never overwritten.
- **Video Player Expansion:** Picture-in-Picture (API 26+), orientation toggle, and `±100ms` frame-step buttons.
- **Organization:** `Camera` and `Downloads` collections, `Modified` filter & `MODIFIED_DESC` sort, and folder pinning (`Pin to top`).
- **Global Theme Contrast & Settings Layout Fix:** Provided root `LocalContentColor` in `GalleryTheme` and `GlassBackdropBox`, added WCAG 2.1 contrast helpers (`readableContentColorFor`, `ensureReadableAccentOn`) for all presets and custom HEX accents, and fixed `SettingsCard` from `Box` to `Column` with `LocalContentColor` to eliminate `"Theme"` / `"Ambient glass tint"` overlap. Confirmed on a physical Motorola device.

## Verified Build Artifacts

| Artifact | Status | Package ID | Size (bytes) | SHA-256 | Signing |
| :--- | :--- | :--- | ---: | :--- | :--- |
| `Gallery-v1.2.0-contrast-fix-app-debug.apk` | **Latest verified debug build** | `com.arisu.gallery` | `26,824,405` | `b76c88f8b0d11755620b69ef0605429b5353af521b856a743d838c586e4ec997` | Android Debug key |
| `Gallery-v1.2.0-app-debug.apk` | Historical (pre-contrast-fix) | `com.arisu.gallery` | `26,418,233` | `f0fa6c396851f1b66f274f9a1615fbc9c8c240087db2fcd52ea8b22ed460be13` | Android Debug key |
| `app-release-unsigned.apk` | Pre-contrast-fix unsigned build | `com.arisu.gallery` | `4,783,397` | `26fa1e16489f847f61b252d36a33fee3809f5df598a84dd6690485aed7876eed` | **Unsigned** |
| `app-release.aab` | Pre-contrast-fix unsigned bundle | `com.arisu.gallery` | `8,884,642` | `f91dd6d44fa9d08093739febafa06514ebc9eba3d4a1f89d24fb7bb51da6a62a` | **Unsigned** |

- **Latest debug APK download (recommended):** [Gallery-v1.2.0-contrast-fix-app-debug.apk](https://raw.githubusercontent.com/dhammaedition/gallery-app/release-binaries/v1.2.0-contrast-fix-debug/Gallery-v1.2.0-contrast-fix-app-debug.apk) (branch `release-binaries/v1.2.0-contrast-fix-debug`, verified HTTP `200`).
- **Historical initial `v1.2.0` debug APK (pre-contrast-fix):** [Gallery-v1.2.0-app-debug.apk](https://raw.githubusercontent.com/dhammaedition/gallery-app/release-binaries/v1.2.0-debug/Gallery-v1.2.0-app-debug.apk) (branch `release-binaries/v1.2.0-debug`).

## Verification Summary

- **Gradle (contrast-fix debug verification):** `./gradlew testDebugUnitTest lintDebug assembleDebug --stacktrace` — Exit code `0`
- **Kotlin warnings:** `0`
- **Unit tests:** `26/26` passed (`0` failures, `0` errors, `0` skipped, incl. `themeContrast_meetsWcagAcrossAllThemesBackgroundsAndAccents`)
- **Android Lint:** `0` errors (`81` warnings — mostly dependency/AGP advisories)
- **Permissions:** Zero `INTERNET`, `ACCESS_NETWORK_STATE`, or `MANAGE_EXTERNAL_STORAGE`
- **16 KB page-size alignment:** Both `arm64-v8a` `.so` libraries verified `0x4000` aligned
- **SDK:** `minSdk 26`, `targetSdk 35`, `compileSdk 35`

## Important Upgrade Note

The unified `com.arisu.gallery` application ID is a distinct Android app identity from earlier pre-release builds. App-private data (Private Vault, favourites, settings) does not migrate automatically — export settings and restore any vaulted media before uninstalling an older build.

## Known Limitations

- Settings text contrast and layout fixes have been confirmed on a physical Motorola device; broader device-wide QA (all edge cases, Android versions, Private Vault hardware flows, and release-mode R8 build testing) remains ongoing.
- Release APK and AAB remain unsigned until a legitimate release keystore is supplied.
- Encrypted videos inside Private Vault currently offer Export/Restore rather than direct in-vault streaming.

## Developer

**ARISU** — Developer & UI/UX Designer  
Brand: `dhammaedition`  
Instagram: [https://www.instagram.com/dhammaedition/](https://www.instagram.com/dhammaedition/)

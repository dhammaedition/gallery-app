# Gallery v1.1.0 — Draft Release Notes (Not Yet Published)

> **Status:** Draft prepared on branch `feature/amoled-purple-redesign` (`versionCode 2`, `versionName 1.1.0`).
> Physical-device QA on Motorola Edge 60 Fusion (Android 17) and release signing remain pending before publishing.

## Highlights

- **Pure AMOLED Black & Purple Redesign:** New reusable design tokens (`#000000` background, `#0B0B0F` secondary, `#121216` surface, `#19191F` elevated surface, `#9B72F5` primary purple, `#B58AFF` secondary, `#D2BFFF` light purple, `#FFFFFF` / `#A5A5AD` text, `#24242A` divider, `#CF6679` error) with optional accents, Light, and System themes.
- **Redesigned Adaptive & Monochrome Icon:** Minimal photo-frame mark on pure black (`#000000`) with an Android 13+ monochrome themed icon layer (`ic_launcher_monochrome.xml`).
- **4-Tab Navigation:** `Photos`, `Albums`, `Timeline`, and `Settings` (preserving Discover, Private Vault, Favourites, Trash, Excluded Albums, Photo Editor, Video Player, and all offline utilities).
- **Dedicated Timeline Tab:** Chronological Month/Year & Day browsing with jump-to-month chips, Jump-to-Month bottom sheet, and honest `"Unknown Date"` grouping for missing metadata.
- **Categorized Settings (A–G):** Appearance, Gallery, Photo Viewer, Privacy & Security (with honest non-encryption notice for excluded folders), Storage & Cache (live sizes + safe clearing + JSON backup/restore synced with `gallery_boot_prefs`), Performance, and About.
- **Expanded Hindi Localization:** `161` matched translatable strings (`0` missing, `0` extra) covering navigation, filters, all 7 Settings sections, dialogs, About, Changelog, Privacy Policy, Hidden Albums, and core screen/tool headers. English remains the default language.
- **Enhanced Viewer & Search:** `Open with…` chooser, optional info overlay pill, rotation mode, delete confirmation dialog, `Recent` filter chip, and persisted local Recent Searches.
- **Security & Reliability Hardening:**
  - Strict truncation check (`readIntStrict`) and canonical path-traversal guards in `VaultCryptoManager`.
  - In-memory PIN `CharArray` / `PBEKeySpec` wiping after PBKDF2 hashing in `PinManager`.
  - Sanitized temp preview extensions in `VaultRepository` and `..`-filtered copy paths in `MediaOperations`.
  - Canonical `cacheDir` boundary guard (`isSafeCacheChild`) in `CacheManager`.
  - Synchronized `appLanguage` & `defaultLandingTab` across DataStore, `gallery_boot_prefs`, and JSON backup import, plus stale-free `English → Hindi → System → English` locale switching in `AppLocaleHelper` / `MainActivity`.
  - Fixed unescaped `100%` strings with `formatted="false"` in EN/HI XMLs.

## Build Artifacts & Checksums

| Artifact | Package ID | Size (bytes) | SHA-256 | Signing |
| :--- | :--- | ---: | :--- | :--- |
| `app-debug.apk` | `com.arisu.gallery.debug` | `28,124,437` | `af8504e74d70e6d6d08b113921981bf05f74402e2b4c6837ea872e9b0e9bd8bb` | Android Debug key (v2) |
| `app-release-unsigned.apk` | `com.arisu.gallery` | `4,744,893` | `0151e35492b901176d1aa4fce2ecdb925cd6c337ced2b50b31b0864371be2dd5` | **Unsigned** (requires release keystore) |
| `app-release.aab` | `com.arisu.gallery` | `8,736,021` | `e73dce701f0c029b16e5cbcb60981dceb5a4fd5d96dfad77fff3a9c85e4bf3be` | **Unsigned** (requires release keystore) |

> **Debug vs Release Warning:** Only `app-debug.apk` can be sideloaded immediately for testing (under `com.arisu.gallery.debug`, separate from `com.arisu.gallery`). Both `app-release-unsigned.apk` and `app-release.aab` are **unsigned** and must be signed with your legitimate release keystore before distribution or Play Console upload.

## Verification Summary

- **Gradle:** `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease :app:bundleRelease` — Exit code `0` (`BUILD SUCCESSFUL in 2m 26s`)
- **Kotlin warnings:** `0`
- **Unit tests:** `20/20` passed (`0` failed, `0` errors, `0` skipped, `0.191s`)
- **Android Lint:** `0` errors, `0` fatal, `77` non-actionable warnings (`72` `GradleDependency`, `3` `AndroidGradlePluginVersion`, `1` `OldTargetApi` for `targetSdk 35`, `1` `ObsoleteSdkInt` for `mipmap-anydpi-v26` required by AGP 8.6.1)
- **Permissions:** Strictly offline — zero `INTERNET`, `ACCESS_NETWORK_STATE`, or `MANAGE_EXTERNAL_STORAGE`
- **16 KB page-size alignment:** Both `arm64-v8a` `.so` libraries verified `0x4000` (16 KB) aligned
- **SDK:** `minSdk 26`, `targetSdk 35`, `compileSdk 35`

## Installation (Testing Debug APK)

```bash
adb install -r app-debug.apk
```

Or copy `app-debug.apk` to your Android device and install via Files / Downloads (allowing "Install unknown apps" when prompted). Verify integrity beforehand:

```bash
sha256sum app-debug.apk
```

## Developer

**ARISU** — Developer & UI/UX Designer  
Brand: `dhammaedition`  
Instagram: [https://www.instagram.com/dhammaedition/](https://www.instagram.com/dhammaedition/)

## Known Limitations

- Physical-device verification (including Android 17 on Motorola Edge 60 Fusion) has not yet been completed.
- Encrypted videos inside Private Vault currently offer Export/Restore rather than direct in-vault ExoPlayer streaming.
- Deep secondary tooltips/snackbars inside Photo Editor, Video Player, and utility screens remain in English.
- No project open-source licence file is attached; all rights remain reserved by **ARISU (`dhammaedition`)**.

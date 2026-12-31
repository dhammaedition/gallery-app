# Contributing

Thank you for your interest in **Gallery**. Original source code in this repository is licensed under the **[Apache License 2.0](LICENSE)** (`Copyright 2026 ARISU (dhammaedition)`). Contributions are welcome via pull request.

## Development Workflow

1. Create a focused feature or bug-fix branch from `main`:
   ```bash
   git checkout -b fix/short-description
   ```
2. Keep changes minimal, modular, and aligned with the existing MVVM + Repository architecture and Material 3 Liquid Glass / AMOLED design system.
3. Preserve offline-first privacy guarantees:
   - Never add `INTERNET` or `ACCESS_NETWORK_STATE` permissions.
   - Never introduce analytics, ad SDKs, cloud storage, or account requirements.
   - Never commit signing keys, `keystore.properties`, `local.properties`, or personal data.
4. Run verification before opening a pull request:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
   ```
5. Open a pull request describing what changed, why it changed, and how it was tested (including Android version / device if tested on hardware).

## Code Style & Conventions

- Follow official Kotlin style (`kotlin.code.style=official`).
- Avoid Kotlin compiler warnings and deprecated APIs (`Icons.AutoMirrored.*`, `androidx.lifecycle.compose.LocalLifecycleOwner`, explicit `Locale.US` for formatting).
- Always use `MediaItem.stableKey` as the key in Compose `LazyVerticalGrid` / `HorizontalPager`.
- Keep expensive bitmap, crypto, MediaStore, and hashing work off the main thread.
- Never silently overwrite a user's original photographs or videos; save edited/compressed/cleaned copies separately.

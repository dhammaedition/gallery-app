# Security Policy

## Supported Versions

| Version | Status |
| :--- | :--- |
| `1.0.0` (debug pre-release) | Active development — pending physical-device testing |

## Security Architecture

- **Strictly offline:** `INTERNET` and `ACCESS_NETWORK_STATE` permissions are explicitly removed via `tools:node="remove"` in `app/src/main/AndroidManifest.xml`.
- **Private Vault encryption:** Files and thumbnails imported into the Private Vault are encrypted inside app-private storage using chunked **AES-256-GCM** with random per-chunk 12-byte IVs and a master key managed by **Android Keystore**.
- **PIN protection:** Raw PINs are never stored. PINs are hashed using **PBKDF2-HMAC-SHA256** (`120,000` iterations) with a random 16-byte salt and brute-force lockout backoff.
- **Screen protection:** `FLAG_SECURE` is enabled while the Private Vault is unlocked to block screenshots and hide content from the Recent Apps switcher.
- **Backup exclusion:** `android:allowBackup="false"` and custom backup/data-extraction rules exclude the Private Vault and database from cloud backups.
- **Repository hygiene:** Never commit `.jks`/`.keystore` files, `keystore.properties`, API keys, tokens, or personal data.

## Reporting a Vulnerability

Because this repository is currently private and no public security email is configured, authorized collaborators should report security issues privately through the repository maintainer's private channel or a restricted GitHub issue/advisory visible only to repository members.

Please include:
- A clear description of the vulnerability and potential impact.
- Affected Android version, device model, and Gallery version/commit.
- Reproduction steps or proof-of-concept details (avoid sharing personal media or secrets).

Do **not** post sensitive details, keys, or private photos in issue threads.

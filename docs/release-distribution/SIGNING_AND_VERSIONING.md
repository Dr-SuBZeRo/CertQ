# Signing & Versioning Strategy — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Strategy Proposed (No Production Keys Generated)

---

## 1. Strict Key Hygiene Rules

- **Do NOT generate production signing keys during Milestone 0/1 planning.**
- **NEVER** commit `.jks`, `.keystore`, `keystore.properties`, key passwords, or store passwords to Git.
- Add `*.jks`, `*.keystore`, `keystore.properties`, and local signing configs to `.gitignore` before any project initialization.

---

## 2. Signing Key Architecture

| Key | Purpose | Channels Covered | Custodian |
| :--- | :--- | :--- | :--- |
| **Play App Signing Key** | Signs APKs served to Play Store users | Google Play Store | Google Play (managed) |
| **Play Upload Key** | Signs `.aab` uploaded to Google Play Console | Google Play Upload | Developer (`SuBZeRo`) + CI Secret |
| **Direct Distribution Signing Key** | Signs release `.apk` for direct distribution | GitHub Releases, IzzyOnDroid, Obtainium, Website links | Developer (`SuBZeRo`) + CI Secret |
| **F-Droid Signing Key** | Signs APKs compiled from source by F-Droid | F-Droid Mainline | F-Droid Build Server (managed) |

> [!NOTE]
> Keeping the **Play Upload Key** separate from the **Direct Distribution Signing Key** allows independent upload key reset on Google Play if ever needed without disrupting GitHub/IzzyOnDroid/Obtainium users. Alternatively, using the same key for Upload + Direct is possible (`OD-012` `OPEN` for developer preference).

---

## 3. Key Backup, Recovery & Rotation

- **Offline Encrypted Backup:** Store production keystores and alias/password metadata in at least two offline encrypted backups (e.g., hardware-encrypted USB + offline password manager vault), separate from the development machine.
- **CI/CD Injection:** Inject keystore base64 + passwords exclusively via encrypted GitHub Actions Repository Secrets at build time, cleaning temp files immediately after signing.
- **Rotation Considerations:**
  - *Play Upload Key:* Can be reset via Google Play Console support if compromised.
  - *Direct Distribution Key:* Cannot be rotated silently without breaking in-place upgrades; treat as permanent for `com.certq` v1+.

---

## 4. Versioning Policy

- **Semantic Versioning (`versionName`):** `MAJOR.MINOR.PATCH` (e.g., `1.0.0`), optional pre-release suffix (`1.0.0-rc.1`).
- **Monotonic `versionCode`:** Strictly increasing positive integer across all channels (e.g., `MAJOR * 10000 + MINOR * 100 + PATCH`, or sequential integer `1, 2, 3...` — `OD-013` `OPEN`).
- **Synchronization Rule:** A given `versionName` and `versionCode` must correspond to the exact same Git tag (`vX.Y.Z`) and `CHANGELOG.md` entry across all six distribution channels.

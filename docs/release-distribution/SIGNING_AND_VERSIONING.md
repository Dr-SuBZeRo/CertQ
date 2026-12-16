# Signing & Versioning Strategy — CertQ

- **Document Version:** 0.2.0
- **Owner:** SuBZeRo
- **Status:** `OD-011` Approved; `OD-012` Proposed ([Awaiting Approval](../decisions/OD-012-signing-key-custody.md)) — No Production Keys Generated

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
> Per `OD-011` (Approved), CertQ uses **separate signing arrangements** across channels. Under `OD-012` (Proposed), the **Play Upload Key** and **Direct Distribution Signing Key** are kept strictly separate and held in offline-backed local custody by `SuBZeRo`. Google Play release remains **blocked** until an eligible, verified organization developer account exists. See [SIGNING_KEY_CUSTODY.md](SIGNING_KEY_CUSTODY.md), [RELEASE_SECURITY.md](RELEASE_SECURITY.md), and [ARTIFACT_VERIFICATION.md](ARTIFACT_VERIFICATION.md).

---

## 3. Key Backup, Recovery & Rotation

- **Offline Encrypted Backup:** Store production keystores and alias/password metadata in at least two offline encrypted backups (e.g., hardware-encrypted USB + offline password manager vault), separate from the development machine.
- **CI/CD vs. Local Signing (`OD-012` Proposed):** GitHub Actions runs tests and unsigned/verification builds; production `.aab` and universal `.apk` signing is performed locally by `SuBZeRo` with explicit manual release approval (`OD-011`). See [RELEASE_SECURITY.md](RELEASE_SECURITY.md).
- **Rotation Considerations:**
  - *Play Upload Key:* Can be reset via Google Play Console support if compromised.
  - *Direct Distribution Key:* Cannot be rotated silently without breaking in-place upgrades; treat as permanent for `com.certq` v1+.

---

## 4. Versioning Policy

- **Semantic Versioning (`versionName`):** `MAJOR.MINOR.PATCH` (e.g., `1.0.0`), optional pre-release suffix (`1.0.0-rc.1`).
- **Monotonic `versionCode`:** Strictly increasing positive integer across all channels (e.g., `MAJOR * 10000 + MINOR * 100 + PATCH`, or sequential integer `1, 2, 3...` — `OD-013` `OPEN`).
- **Synchronization Rule:** A given `versionName` and `versionCode` must correspond to the exact same Git tag (`vX.Y.Z`) and `CHANGELOG.md` entry across all six distribution channels.

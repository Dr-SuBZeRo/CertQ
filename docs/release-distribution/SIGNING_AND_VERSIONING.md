# Signing & Versioning Strategy — CertQ

- **Document Version:** 0.3.0
- **Owner:** SuBZeRo
- **Status:** `OD-011` Approved; `OD-012` Approved (16 December 2026) — No Production Keys Generated

---

## 1. Strict Key Hygiene Rules

- Production key generation is not authorized by the OD-012 architecture approval; obtain separate explicit authorization.
- Never commit `.jks`, `.keystore`, `keystore.properties`, key passwords or store passwords to Git.
- Keep production keystores outside the project directory on encrypted storage.
- Keep at least two offline encrypted backups in separate physical locations.
- Store passwords and recovery material separately from keystore files.
- Do not put production signing material in CI secrets, logs, prompts, chat or build artifacts.

## 2. Signing Identity Architecture

| Identity | Purpose | Custody |
| :--- | :--- | :--- |
| **Play App Signing Key** | Signs APKs delivered to Play users | Google-managed |
| **Play Upload Key** | Signs AAB uploads to Play Console | SuBZeRo, encrypted offline-backed local custody |
| **Direct-Distribution Key** | Signs GitHub/website/Obtainium/IzzyOnDroid APK | SuBZeRo, encrypted offline-backed local custody |
| **F-Droid Repository Key** | Signs F-Droid repository builds | F-Droid-managed |

The Play Upload Key and Direct-Distribution Key must never be reused. Google Play publication remains blocked until an eligible, verified organization developer account exists.

## 3. Backup, Recovery and Rotation

- The portable encrypted `.certqbackup` must be restorable without the old APK signing key, old app installation, old device or online service.
- Restore must validate and stage the complete archive before transactional replacement; failures must leave existing local data intact.
- Backup restoration preserves application data; it does not restore or replace APK signing identity.
- Direct-key loss/compromise may require users to uninstall the previous build, install a replacement-signed build and restore a valid backup. Users must confirm backup and passphrase availability before uninstalling.
- Do not promise in-place update compatibility across different signing certificates unless a supported signing-lineage mechanism is implemented and verified for the specific channel.
- Play Upload Key reset is distinct from Play App Signing Key management.
- See [SIGNING_KEY_CUSTODY.md](SIGNING_KEY_CUSTODY.md) for custody controls, recovery runbooks and acceptance criteria.

## 4. Versioning Policy

- Semantic versioning (`versionName`): `MAJOR.MINOR.PATCH`, with optional pre-release suffix (for example, `1.0.0-rc.1`).
- Android `versionCode` must be a strictly increasing positive integer across all channels.
- The exact `versionCode` encoding remains OD-013 and is not decided here.
- The same release version and source commit must be represented consistently across channels, with channel-specific signing identities and artifacts.

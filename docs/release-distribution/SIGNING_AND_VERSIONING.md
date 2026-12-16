# Signing & Versioning Strategy — CertQ

- **Document Version:** 0.4.0
- **Owner:** SuBZeRo
- **Status:** OD-011, OD-012 and OD-013 Approved — No Production Keys Generated; No Release Version Reserved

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

### 4.1 Semantic Version Name

- User-facing `versionName` follows semantic versioning: `MAJOR.MINOR.PATCH`, with optional pre-release identifiers (for example, `1.0.0-rc.1`).
- Semantic version communicates the product release level; it does not determine the Android update ordering integer.

### 4.2 Android versionCode — OD-013 Approved

- Use one global sequential positive-integer counter across all CertQ channels and release tracks.
- The first release candidate reservation starts at `versionCode = 1`, provided it has not already been reserved.
- Increment by exactly one for each reserved release candidate. Cancelled or withdrawn reservations remain burned and must never be reused.
- The same release identity uses the same `versionCode` on every channel. Channel-specific signing does not create separate counters.
- Promotion of an unchanged build between testing tracks retains its existing code; a new candidate or hotfix receives the next unused code.
- Non-release CI verification builds do not consume production codes.
- Universal APK packaging uses the same code; no ABI-specific ranges are planned.
- Validate positivity, uniqueness, strict monotonicity and current Android/store limits before reservation.

### 4.3 Authoritative Version Source and Release Ledger

- Planned single machine-readable source: repository-root `version.properties`, with `VERSION_NAME` and `VERSION_CODE`. This file is not created by the OD-013 documentation approval.
- Build configuration and release automation must read from this source rather than maintaining duplicate editable version constants.
- The authoritative reservation history is [VERSION_CODE_LEDGER.md](VERSION_CODE_LEDGER.md). Record each reservation, candidate identity, date, intended channels and final outcome.
- If the source and ledger disagree, stop release preparation and reconcile before building or publishing. Never guess or silently reset the sequence.
- The initial ledger states that code 1 is next and unconsumed. No code is reserved by approving OD-013.

### 4.4 Cross-Channel Release Identity

- The same release version and source commit must be represented consistently across channels, with channel-specific signing identities and artifacts.
- Every public release still requires explicit manual approval under OD-011/OD-012.

---

## 5. Authorization Boundary

OD-013 approves the versioning policy and documentation only. It does not authorize creation of `version.properties`, Android implementation, Gradle configuration, executable CI workflows, production builds, signing-key generation/configuration, signing, or publication.

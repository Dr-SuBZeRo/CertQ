# Security Specification — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Initial Structure (Pending Technical Design Lock in Milestone 1)

---

## 1. Security Objectives

- Protect locally stored practitioner, institute, patient, and certificate data on the device.
- Provide optional, frictionless app access control (PIN/password + biometric lock).
- Enable secure, portable, password-protected offline backups with integrity verification.
- Maintain strict honesty regarding visual signatures vs. cryptographic signatures.

---

## 2. Local Storage & Key Management

- **Default Storage:** All operational data (Room DB, signatures, logos, preserved PDFs) resides in Android app-private storage (`filesDir` / `databases`). Asset references are stored as relative paths inside app-private storage with path-traversal protection and backward-compatible legacy resolution.
- **Screen-Capture Protection (`FLAG_SECURE`):** Sensitive screens displaying patient records, certificate drafts/details, and signature configuration apply `WindowManager.LayoutParams.FLAG_SECURE` while active, and restore normal window flags upon leaving.
- **Key Management:** Hardware-backed **Android Keystore** where supported, used to protect local app-lock secrets/tokens.
- **Database Encryption at Rest:** `OPEN` (evaluate SQLCipher vs. OS-level FBE + Keystore-wrapped backup keys in Milestone 1).

---

## 3. Application Lock (Optional)

- **PIN / Password Lock:** Optional user-configured application PIN or password, stored as a salted cryptographic hash (never plaintext). *Note: Preference capture is present in onboarding; active lock enforcement is pending implementation in a future milestone.*
- **Biometric Lock:** Optional Android `BiometricPrompt` integration when device biometrics are enrolled.
- **Lockout / Recovery:** `OPEN` (define failed-attempt backoff and recovery behavior in Milestone 1).

---

## 4. Encrypted Backup & Restore

- **Password Required:** Every backup export requires a user-supplied backup password (never auto-generated silently without user knowledge).
- **Encryption & Integrity:** Authenticated encryption (e.g., AES-256-GCM) with password-based key derivation and explicit integrity verification before restore (`OD-005` `OPEN`).
- **Archive & Restore Hardening (`.certqbackup`):**
  - **ZIP Slip Prevention:** Every archive entry name must be validated and canonicalized against an isolated staging directory; entries containing `..`, absolute paths, drive prefixes, or symlinks must be rejected before writing.
  - **Resource & ZIP-Bomb Limits:** Restore must enforce maximum entry count, per-entry uncompressed size limits, and total uncompressed archive size limits while streaming.
  - **Staged Atomic Swap:** Decryption, integrity verification, and schema compatibility checks must complete inside an isolated staging directory before touching live Room databases or app-private asset directories, with guaranteed staging cleanup on failure.
- **Restore Flow:**
  - Accessible directly from the **Welcome Screen** before onboarding setup.
  - Also accessible from **More -> Backup & Restore**.
  - Successful restore validates integrity, restores local DB + assets (logos, headers, signatures, preserved PDFs), and opens directly to the **Dashboard**, bypassing onboarding.

---

## 5. Signature Integrity Rule

- **v1.0 Scope:** Drawn signatures, imported signature images, and manual print-and-sign placeholders.
- **Strict Rule:** Visual signature images **must never** be represented, labeled, or marketed as cryptographic digital signatures.
- **Future Scope:** Cryptographic PDF signatures, certificate-based signing, and signature integrity verification are reserved for future releases.

---

## 6. Release Signing & Vulnerability Reporting

- **Signing Key Governance:** Production signing keys (`Play Upload Key`, `Direct Distribution Key`) must never be committed to Git or generated before M1/M2 approval. See [SIGNING_AND_VERSIONING.md](docs/release-distribution/SIGNING_AND_VERSIONING.md).
- **Artifact Verification:** All GitHub Releases publish `SHA-256` checksums and support reproducible builds for IzzyOnDroid / F-Droid verification.
- **Responsible Vulnerability Reporting:**
  - **Do not** open a public GitHub Issue for undisclosed security vulnerabilities.
  - Report vulnerabilities privately via **GitHub Security Advisories** ("Report a vulnerability" on `Dr-SuBZeRo/CertQ`, once enabled for code milestones) or by contacting the maintainer (`SuBZeRo`) through private developer channels listed on `https://dr-subzero.github.io/`.
  - Include reproduction steps, affected component/version, and impact. We will acknowledge reports and coordinate a fix before public disclosure.
- **Privacy Commitments:** See [PRIVACY.md](PRIVACY.md) for offline-first and zero-tracking guarantees.

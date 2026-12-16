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

- **Default Storage:** All operational data (Room DB, signatures, logos, preserved PDFs) resides in Android app-private storage (`filesDir` / `databases`).
- **Key Management:** Hardware-backed **Android Keystore** where supported, used to protect local app-lock secrets/tokens.
- **Database Encryption at Rest:** `OPEN` (evaluate SQLCipher vs. OS-level FBE + Keystore-wrapped backup keys in Milestone 1).

---

## 3. Application Lock (Optional)

- **PIN / Password Lock:** Optional user-configured application PIN or password, stored as a salted cryptographic hash (never plaintext).
- **Biometric Lock:** Optional Android `BiometricPrompt` integration when device biometrics are enrolled.
- **Lockout / Recovery:** `OPEN` (define failed-attempt backoff and recovery behavior in Milestone 1).

---

## 4. Encrypted Backup & Restore

- **Password Required:** Every backup export requires a user-supplied backup password (never auto-generated silently without user knowledge).
- **Encryption & Integrity:** Authenticated encryption (e.g., AES-256-GCM) with password-based key derivation and explicit integrity verification before restore (`OD-005` `OPEN`).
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

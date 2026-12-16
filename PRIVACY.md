# Privacy Policy & Commitments — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Initial Structure (Core Constraints Approved)

---

## 1. Core Privacy Guarantees

CertQ is engineered from the ground up to respect practitioner and patient privacy:
- **Offline-First:** Core workflows operate without an Internet connection.
- **Zero Cloud Accounts:** No user registration, no phone number verification, no email sign-up, and no mandatory cloud synchronization.
- **Local-First Storage:** All patient records, doctor profiles, institute profiles, signatures, and certificates are stored locally on the user's device by default.
- **Zero Analytics or Tracking:** No analytics SDKs, no crash-reporting telemetry, no advertising identifiers, and no third-party tracking.
- **No Unnecessary Permissions:** Only request Android permissions strictly required for user-initiated actions (e.g., biometric prompt if enabled, document/image picker via system SAF/Photo Picker without broad storage permissions).

---

## 2. Patient Data Minimization

- **Mandatory Fields Only What Certificates Require:** Title, Name, DOB/Age, Primary Contact Number, Identification Mark 1, Identification Mark 2.
- **No Aadhaar / Unnecessary Govt IDs:** CertQ **must never** require Aadhaar numbers or unnecessary government identifiers.
- **Controlled Sharing:** PDFs and encrypted backups are only shared/exported when explicitly initiated by the user via Android system intents (`ShareSheet`, `PrintManager`, or Storage Access Framework).
- **Public Website & Store Privacy Alignment:** The public privacy policy hosted at `https://dr-subzero.github.io/certq/privacy` (planned in [WEBSITE_PLAN.md](docs/website/WEBSITE_PLAN.md)) and Google Play Data Safety / Health Apps declarations ([STORE_METADATA_PLAN.md](docs/release-distribution/STORE_METADATA_PLAN.md)) will strictly mirror these offline-first, zero-tracking commitments.

---

## 3. Data Retention & Deletion

- Users have full local control over their data and encrypted backups.
- When deletion of a patient, doctor, or institute is requested where historical issued certificates exist, CertQ preserves historical certificate integrity via controlled archival/deactivation rather than destructive cascade deletion.

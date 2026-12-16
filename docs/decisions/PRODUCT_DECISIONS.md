# Product Decisions Log — CertQ

- **Document Version:** 1.0.0
- **Owner:** SuBZeRo
- **Status:** Baseline Recorded

This document tracks finalized product decisions (authoritative baseline) and unresolved (`OPEN`) technical or product decisions awaiting developer approval.

---

## 1. Finalized Product Decisions (Approved)

| ID | Category | Decision | Notes / Rationale |
| :--- | :--- | :--- | :--- |
| **PD-001** | Identity | Product name `CertQ`, tagline `"Medical Certificates, Made Simple."`, developer `SuBZeRo`, proposed ID `com.certq`, license `Apache License 2.0`. | Authoritative baseline. Never mention "Q Apps". |
| **PD-002** | Business Model | 100% free, ad-free, subscription-free, no IAPs, no analytics/tracking SDKs. | Core trust commitment for Indian medical practitioners. |
| **PD-003** | Architecture | Offline-first, local-first storage, no mandatory registration, phone/email verification, or cloud account. | Core workflows must work without Internet. |
| **PD-004** | Scope | Dedicated certificate management app; not an HMS, EMR, or diagnostic system. | Keeps UX focused and avoids clinical record bloat. |
| **PD-005** | Organization | Institute-centric hierarchy (`Institute -> Optional Departments -> Doctors`). Every doctor belongs to an institute; multiple institutes supported. | Supports solo practitioners, multi-doctor clinics, and hospitals uniformly. |
| **PD-006** | Data Integrity | Non-destructive deletion (controlled archival/deactivation) when historical certificates exist for an institute, doctor, or patient. | Preserves legal/historical integrity of issued certificates. |
| **PD-007** | Certificates | 9 dedicated certificate workflows in v1.0, each with its own form, validation, wording, PDF layout, signature placement, and numbering. | Must not be collapsed into one generic form. |
| **PD-008** | Patient Fields | Mandatory: Title, Name, DOB/Age, Primary Contact, Identification Mark 1, Identification Mark 2. No Aadhaar or unnecessary govt IDs. | Matches Indian medical certificate conventions while protecting privacy. |
| **PD-009** | Titles | Title dropdown: `Mr.`, `Mrs.`, `Ms.`, `Miss`, `Master`, `Dr.`, `Prof.`, `Other`. `M/s.` supported for organizational records only. | Prevents organizational prefixes from polluting individual patient records. |
| **PD-010** | Signatures (v1.0) | Draw signature, import signature image, or manual print-and-sign. Never label visual signatures as cryptographic digital signatures. | Cryptographic PDF signing deferred to future release. |
| **PD-011** | PDF Paper Sizes | Initial release supports `A4`, `A5`, and `Legal` with selectable text and Unicode font support. | Custom paper dimensions deferred to future release. |
| **PD-012** | Templates (v1.0) | 5 predefined letterhead designs, logo/header upload, auto monogram, built-in templates with editable approved wording. | Drag-and-drop template designer deferred to future release. |
| **PD-013** | Onboarding | 9-step resumable flow (`Splash -> Welcome -> Doctor -> Institute -> Signature -> Numbering -> Security & Backup -> Review -> Dashboard`), with Restore from Welcome bypassing onboarding. | Ensures practitioners can restore or resume seamlessly. |
| **PD-014** | Navigation & UI | Floating island bottom navigation (`Home`, `Patients`, `New Certificate`, `History`, `More`) + custom animated CertQ `Q` loader + blue/cyan visual direction. | Rejects generic AI dashboard templates; enforces accessibility (reduced motion, gesture nav). |
| **PD-015** | Tech Stack (Planned) | Kotlin, Jetpack Compose, Material 3, MVVM, Clean Architecture, Room, DataStore, Hilt, Coroutines/Flow, Android `PdfDocument`, Print Framework, Keystore, maintained QR library, JUnit. | Subject to exact version & library selection in Technical Design milestone. |
| **PD-016** | Distribution Channels | Synchronized distribution across GitHub Releases, Google Play, F-Droid, IzzyOnDroid, Obtainium, and official website. | Consistent `com.certq` ID, versioning, and changelogs across all channels. |
| **PD-017** | FOSS Compliance | 100% FOSS runtime dependencies (Apache 2.0 compatible); no GMS, no Firebase, no trackers. | Required for F-Droid, IzzyOnDroid, and privacy commitments. |
| **PD-018** | Website Scope | Dedicated static product page at `https://dr-subzero.github.io/certq/` with zero tracking/ads; existing `https://dr-subzero.github.io/` preserved intact. | Provides public privacy policy URL and verified download links. |

---

## 2. Open Decisions (Awaiting Developer Approval)

> [!IMPORTANT]
> Per Milestone 0 rules, unresolved decisions are documented here with their impact and a proposed recommendation rather than being silently decided.

| ID | Topic | Impact | Proposed Recommendation | Status |
| :--- | :--- | :--- | :--- | :--- |
| **OD-001** | **Android SDK Targets (`minSdk`, `targetSdk`, `compileSdk`)** | Determines device compatibility, Compose/Keystore/Biometric API availability, and Google Play compliance. | **APPROVED (16 December 2026):** `minSdk = 26` (Android 8.0), `compileSdk = 36` (Android 16), `targetSdk = 36` (Android 16). See [ADR-001-SDK-TARGETS.md](ADR-001-SDK-TARGETS.md). | **APPROVED** |
| **OD-002** | **Dependency Policy & Stack Selection** | Governs Kotlin/Compose/M3, Room, DataStore, Hilt vs. manual DI, `PdfDocument`, Print Framework, offline QR library eval, Keystore/vetted crypto, and stable-only FOSS deps. | See [ADR-002-DEPENDENCY-POLICY.md](ADR-002-DEPENDENCY-POLICY.md) & [DEPENDENCY_REGISTER.md](../engineering/DEPENDENCY_REGISTER.md). Lock compatible stable set after approval. | **OPEN (Prepared for Review)** |
| **OD-003** | **Final Color Hex Tokens & Typography Scale** | Governs exact UI contrast (WCAG AA/AAA) and brand consistency with [icon.png](../../assets/branding/icon/icon.png). | Extract exact primary/cyan palette from official icon/logo and define light/dark Material 3 color schemes in `DESIGN_SYSTEM.md` during Milestone 1. | **OPEN** |
| **OD-004** | **Default Certificate Numbering Format & Sequence Scope** | Affects uniqueness guarantees across multiple institutes/doctors and annual rollovers. | Default format: `CERTQ-{INST_CODE}-{YYYY}-{SEQ:05d}` with per-institute sequential counter and optional user-configurable prefix/reset policy. | **OPEN** |
| **OD-005** | **Encrypted Backup File Format & KDF** | Determines cross-version restore compatibility and brute-force resistance for password-protected backups. | Versioned `.certqbackup` archive (header + metadata + AES-256-GCM encrypted payload + SHA-256/GCM integrity tag) with PBKDF2-HMAC-SHA256 (or Argon2id if pure-Kotlin/approved lib). | **OPEN** |
| **OD-006** | **Optional QR Code Payload Specification** | Defines what a verifier sees when scanning the QR code offline. | Encode compact, self-contained JSON or structured text (Certificate No., Issue Date, Type, Patient Name, Doctor Name & Reg No., Institute, SHA-256 digest) — no URL/cloud dependency. | **OPEN** |
| **OD-007** | **Void & Replacement Certificate Behavior** | Affects legal audit trail and PDF re-export for voided/replaced certificates. | Keep original record immutable with `VOID` / `REPLACED` status, reason, timestamp, and link to replacement ID; render diagonal `VOID` watermark on re-exported voided PDFs. | **OPEN** |
| **OD-008** | **Image Upload Constraints (Logos, Headers, Signatures)** | Prevents OOM errors during PDF generation and keeps backup sizes manageable. | Normalize/compress imported PNG/JPEG/WebP assets to bounded dimensions (e.g., max 1024px) in app-private storage while preserving aspect ratio. | **OPEN** |
| **OD-009** | **Indian Medical Council Directory Seed List** | Determines initial dropdown completeness (NMC, State Medical Councils, Dental/AYUSH councils if applicable). | Seed official NMC + State Medical Councils + allow custom council entry. Clarify whether Dental (DCI) / AYUSH (NCISM/NCH) councils should be pre-seeded in v1.0. | **OPEN** |
| **OD-010** | **Google Play Developer Account Type** | Personal accounts (new) require 12 testers / 14 continuous days of closed testing; Organization accounts have different verification rules. | Confirm whether `SuBZeRo` will publish via Personal or Organization Play Console account before M8 submission. | **OPEN** |
| **OD-011** | **Release Packaging, Signing & Publishing Model** | Governs outputs, ABI strategy, signing separation, versioning, CI, and release gating. | **APPROVED:** Both AAB & APK; Universal APK; Separate signing arrangements; Semantic versioning; GitHub Actions + local builds; Manual approval for every release. | **APPROVED** |
| **OD-012** | **Signing-Key Custody & Release Security** | Governs key custody, local vs. CI signing, offline encrypted backups, and compromise recovery. | See [OD-012-signing-key-custody.md](OD-012-signing-key-custody.md), [SIGNING_KEY_CUSTODY.md](../release-distribution/SIGNING_KEY_CUSTODY.md), [RELEASE_SECURITY.md](../release-distribution/RELEASE_SECURITY.md). | **PROPOSED — AWAITING DEVELOPER APPROVAL** |
| **OD-013** | **`versionCode` Encoding Scheme** | Must be monotonically increasing across all stores and ABI splits. | Use `MAJOR * 10000 + MINOR * 100 + PATCH` (e.g., `10000` for `1.0.0`). | **OPEN** |
| **OD-014** | **Toolchain & Candidate Skill Approvals** | Locks JDK 17 vs. 21, AGP/Kotlin versions, and which `.agents/skills/` to install from the 7 evaluated repos. | Keep Temurin JDK 17 + `android-36`, lock AGP/Kotlin in M1, and inspect `android/skills` + `material-design-3-ui-skill` + `genjutsu` before installing. | **OPEN** |

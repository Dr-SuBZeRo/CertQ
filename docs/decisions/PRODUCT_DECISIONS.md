# Product Decisions Log — CertQ

- **Document Version:** 1.0.2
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
| **OD-005** | **Encrypted Backup File Format & KDF** | Determines cross-version restore compatibility and brute-force resistance for password-protected backups. | Versioned `.certqbackup` archive with authenticated encryption and a vetted KDF selected after implementation-time evaluation. | **OPEN** |
| **OD-006** | **Optional QR Code Payload Specification** | Defines what a verifier sees when scanning the QR code offline. | Signed, minimal canonical payload with data minimization and offline trusted-key verification; detailed threat model and field allowlist required. | **OPEN** |
| **OD-007** | **Void & Replacement Certificate Behavior** | Affects legal audit trail and PDF re-export for voided/replaced certificates. | Keep original record immutable with `VOID` / `REPLACED` status, reason, timestamp, and link to replacement ID; retain original PDF and append-only audit history. | **OPEN** |
| **OD-008** | **Image Upload Constraints (Logos, Headers, Signatures)** | Prevents OOM errors during PDF generation and keeps backup sizes manageable. | Validate file signatures and dimensions, sanitize/re-encode assets, bound sizes and preserve historical PDF snapshots. | **OPEN** |
| **OD-009** | **Indian Medical Council Directory Seed List** | Determines initial dropdown completeness for modern-medicine registration authorities. | Versioned offline State/UT Medical Council directory sourced from official NMC/EMRB/NMR references, with custom authority support. | **OPEN** |
| **OD-010** | **Google Play Developer Account Type** | Determines Google Play eligibility and verification requirements. | Google Play remains blocked until an eligible, verified organization developer account exists. | **PARTIALLY APPROVED — PLAY BLOCKED** |
| **OD-011** | **Release Packaging, Signing & Publishing Model** | Governs outputs, ABI strategy, signing separation, versioning, CI, and release gating. | Both AAB & APK; Universal APK; separate signing arrangements; semantic versioning; GitHub Actions + local builds; manual approval for every release. | **APPROVED (16 December 2026)** |
| **OD-012** | **Signing-Key Custody & Release Security** | Governs channel-separated signing identities, encrypted offline custody/backups, local production signing, CI isolation, artifact verification and compromise recovery. | **APPROVED (16 December 2026): Option B.** Separate Play Upload and Direct-Distribution keys; F-Droid-managed repository signing; encrypted local custody outside VCS; at least two offline encrypted backups with separately stored passphrases; CI builds/verifies without production keys; local production signing; SHA-256 manifest and signature checks; mandatory manual publication approval. Require independently restorable `.certqbackup` and documented key-loss/compromise recovery. See [OD-012 decision record](OD-012-signing-key-custody.md), [custody](../release-distribution/SIGNING_KEY_CUSTODY.md), and [release security](../release-distribution/RELEASE_SECURITY.md). | **APPROVED** |
| **OD-013** | **Android `versionCode` Strategy** | Guarantees one strictly increasing, non-reused code across all channels and release tracks. | **APPROVED (16 December 2026): Option A — global sequential positive-integer counter starting at 1, independent of semantic `versionName`.** Future root `version.properties` is the single machine-readable version source; [VERSION_CODE_LEDGER.md](../release-distribution/VERSION_CODE_LEDGER.md) records every reservation and outcome. See [OD-013 decision record](OD-013-versioncode-strategy.md). | **APPROVED** |
| **OD-014** | **Toolchain & Candidate Skill Approvals** | Locks JDK, AGP/Kotlin versions, and which project skills to install. | Keep audited toolchain baseline and evaluate candidates before installing; lock compatible versions during technical design. | **OPEN** |

---

## 3. Approval and Change Control

Approved decisions are authoritative. Changes require a documented rationale, impact assessment and a new review; do not silently overwrite an approved decision.

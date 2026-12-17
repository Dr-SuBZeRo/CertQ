# Development Roadmap — CertQ

- **Document Version:** 1.1.0
- **Owner:** SuBZeRo
- **Status:** Active Execution Plan (Synced with `main` @ `ff70bbe`)

---

## Milestone Overview

| Milestone | Name | Focus | Status |
| :--- | :--- | :--- | :--- |
| **M0** | Project Initialization & Product Foundation | Documentation baseline, constraints, decision log | **Done** |
| **M0.5** | Release Engineering, Website & Dev Environment Foundation | Multi-channel distribution, website plan, toolchain & IDE audit, `.agents/` rules | **Done** |
| **M1A** | Architecture Decision Record & Repo Organization | `OD-001` approved, `OD-002` prepared, `docs/` & `assets/` hierarchy, GitHub templates | **Done** |
| **M1B** | Technical Design & Signing Custody Lock | `OD-011` & `OD-012` approved; `OD-002`–`OD-009`, `OD-013`–`OD-014` remain `OPEN` | **Done (Design Lock Partial)** |
| **M2A–2C** | App Foundation, Onboarding, Org, Doctors & Patients | Material 3 Design System v1.0, Institute-first onboarding, Multi-institute/dept, Doctor + NMC directory, Patient CRUD/search/history | **Implemented (`ff70bbe`)** |
| **M3A** | Certificate Management Foundation (Drafts) | 9 typed certificate models, `CertificateValidator`, `CertificateDraftRepository`, auto-save forms, draft review & list | **Implemented (`ff70bbe`)** |
| **Spec Review** | Finalise 9 Certificate Workflows Before Issuance | Complete specs, wording templates, field/validation/PDF matrices, review checklist | **Requires developer/doctor review** |
| **M3B** | Certificate Issuance Engine & PDF Generation | Numbering allocation, immutable snapshots, A4/A5/Legal `PdfDocument`, printing/sharing, void/replace | **Blocked (Awaiting Spec Approval)** |
| **M7** | Security, App Lock & Encrypted Backup/Restore | PIN/Biometric lock, Keystore, encrypted `.certqbackup`, welcome-screen restore | Planned |
| **M8** | QA, Hardening & Release Preparation | Unit/UI/PDF/backup tests, reduced-motion & accessibility audit, physical-device QA | Planned |

---

## Milestone Details

### M0 — Project Initialization & Product Foundation (Current)
- Inspect workspace and preserve official branding assets (`icon/icon.png`, `icon/logo.png`).
- Establish all 15 foundational documentation files.
- Record all approved requirements and surface `OPEN` decisions for developer sign-off.
- **Exit Criteria:** Developer approves documentation baseline and resolves `OPEN` decisions for M1.

### M1 — Technical Design & Architecture Lock
- Resolve `OD-001` through `OD-009` in [PRODUCT_DECISIONS.md](../decisions/PRODUCT_DECISIONS.md).
- Finalize Room entities, migrations strategy, and FTS/search indexing in [DATABASE_SCHEMA.md](../architecture/DATABASE_SCHEMA.md).
- Finalize exact Material 3 color tokens and typography in [DESIGN_SYSTEM.md](../design/DESIGN_SYSTEM.md).
- Finalize PDF coordinate grids (A4, A5, Legal) and 5 letterhead templates in [PDF_SPECIFICATION.md](../certificates/PDF_SPECIFICATION.md).
- Finalize exact field matrices and wording templates for all 9 certificate types in [CERTIFICATE_RULES.md](../certificates/CERTIFICATE_RULES.md), [CERTIFICATE_SPECIFICATIONS.md](../certificates/CERTIFICATE_SPECIFICATIONS.md), [CERTIFICATE_WORDING_TEMPLATES.md](../certificates/CERTIFICATE_WORDING_TEMPLATES.md), [CERTIFICATE_FIELD_MATRIX.md](../certificates/CERTIFICATE_FIELD_MATRIX.md), [CERTIFICATE_VALIDATION_MATRIX.md](../certificates/CERTIFICATE_VALIDATION_MATRIX.md), [CERTIFICATE_PDF_LAYOUT_SPECIFICATION.md](../certificates/CERTIFICATE_PDF_LAYOUT_SPECIFICATION.md), and [CERTIFICATE_REVIEW_CHECKLIST.md](../certificates/CERTIFICATE_REVIEW_CHECKLIST.md) *(drafted for developer/doctor review prior to M3B issuance)*.

### M2 — Android Project Setup & Core Foundation
- Initialize Git repository and Android Gradle project (`com.certq`, Apache 2.0 `LICENSE`).
- Configure Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore.
- Integrate official app icon and horizontal logo; implement `by ❤️ SuBZeRo` splash screen.
- Implement design tokens, floating island bottom navigation, and custom animated CertQ `Q` indicator.

### M3 — Onboarding, Institute & Doctor Management
- Build 9-step resumable onboarding flow with auto-save and restore entry point.
- Implement multi-institute CRUD, optional department management, and Indian Medical Council directory.
- Implement doctor CRUD, active doctor switcher, and controlled archival when historical records exist.

### M4 — Patient Management & Signature Engine
- Build patient CRUD, search, and certificate history view with mandatory identification marks and title rules.
- Implement signature canvas (draw), image import, and manual print-and-sign configuration.

### M5 — Certificate Engine (9 Workflows) & Templates
- Implement all 9 dedicated certificate forms with auto-draft saving and certificate-specific validation.
- Implement unique certificate numbering, leave extension linking, review & explicit issue confirmation, immutability, and void/replacement workflows.
- Implement 5 predefined letterhead designs, custom header/logo upload, monogram generator, and editable wording.

### M6 — PDF Engine, Printing, Sharing & QR
- Implement `PdfDocument` generator for A4, A5, and Legal with selectable text and Unicode fonts.
- Integrate Android Print Framework, local PDF sharing, optional offline QR generation, and historical PDF preservation.

### M7 — Security, App Lock & Encrypted Backup/Restore
- Implement optional PIN/password and biometric app lock.
- Implement password-encrypted backup export with integrity verification and welcome-screen restore (bypassing onboarding).

### M8 — QA, Hardening & Release Preparation
- Run unit tests, Room migration tests, Compose UI tests, PDF/backup verification.
- Perform accessibility audit (reduced motion, TalkBack, gesture navigation).
- Developer executes physical-device testing and signs off for v1.0 release.

<p align="center">
  <img src="assets/branding/logo/logo.png" alt="CertQ — Medical Certificates, Made Simple." width="520" />
</p>

<h1 align="center">CertQ</h1>

<p align="center">
  <strong>Medical Certificates, Made Simple.</strong><br/>
  Offline-first, privacy-focused Android application for doctors, clinics, and hospitals in India.
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache_2.0-00529B.svg" alt="License: Apache 2.0" /></a>
  <img src="https://img.shields.io/badge/Platform-Android_8.0%E2%80%9316_(API_26%E2%80%9336)-00B4D8.svg" alt="Platform: Android API 26-36" />
  <img src="https://img.shields.io/badge/Status-Planning_%26_Architecture_(M1A)-1E293B.svg" alt="Status: Planning & Architecture (M1A)" />
  <img src="https://img.shields.io/badge/Architecture-Offline--First_%7C_FOSS-0F766E.svg" alt="Offline-First | FOSS" />
</p>

---

> [!NOTE]
> **Project Stage:** CertQ is currently in **Milestone 1A (Planning, Architecture Decisions & Repository Organization)**. No Android application source code or release APKs have been published yet.

## Overview

**CertQ** (`com.certq`) is a 100% free, advertisement-free, subscription-free, and offline-first Android application designed for registered medical practitioners, clinics, and hospitals in India to create, issue, sign, print, and manage professional medical certificates.

CertQ is a **dedicated medical certificate management application** — not a Hospital Management System (HMS), Electronic Medical Record (EMR), or diagnostic system.

---

## Core Principles

- **Offline-First & Local-Only:** Core workflows run completely without Internet connectivity, user registration, phone/email verification, or cloud accounts.
- **Zero Tracking & FOSS Compliant:** No analytics, no telemetry, no advertising SDKs, no Google Play Services, and no Firebase.
- **Institute-Centric Hierarchy:** Supports solo practitioners, multi-doctor clinics, and hospitals via `Institute -> Optional Departments -> Doctors`.
- **Historical Integrity:** Issued certificates are immutable snapshots; controlled archival protects historical records when institutes, doctors, or patients are deactivated.

---

## Supported Certificate Workflows (v1.0)

CertQ implements **nine dedicated certificate workflows**, each with its own form, validation rules, wording configuration, PDF layout, signature placement, and unique numbering:

| # | Certificate Workflow | # | Certificate Workflow |
| :---: | :--- | :---: | :--- |
| 1 | Medical Leave / Sick Leave Certificate | 6 | Hospital Admission Certificate |
| 2 | Medical Fitness Certificate | 7 | Medical Attendance Certificate |
| 3 | Medical Fitness Certificate for Job Joining | 8 | Travel Fitness Certificate |
| 4 | Medical Leave Extension Certificate | 9 | School/College Medical Certificate |
| 5 | General Medical Certificate | | |

---

## Core Capabilities

- **PDF Engine:** Vector, selectable-text PDFs in **A4**, **A5**, and **Legal** sizes using Android `PdfDocument`, Unicode font support, 5 predefined letterheads, custom logo/header upload, automatic institute monogram, optional offline QR, Android Print Framework printing, and `FileProvider` sharing.
- **Signatures (v1.0):** Canvas-drawn signature, imported signature image, and manual print-and-sign *(visual signatures are never represented as cryptographic digital signatures)*.
- **Security & Encrypted Backup:** Optional PIN/password and `BiometricPrompt` lock, Android Keystore protection, and password-encrypted backups with integrity verification and welcome-screen restore.
- **9-Step Resumable Onboarding:** Auto-saves setup progress and allows immediate restore from backup on the Welcome screen.

---

## Approved Technology Direction

- **Platform Targets (`OD-001` Approved 16 Dec 2026):** `minSdk = 26` (Android 8.0), `compileSdk = 36` (Android 16), `targetSdk = 36` (Android 16).
- **Planned Stack (`OD-002` Pending Approval):** Kotlin, Jetpack Compose, Material 3, MVVM + Clean Architecture, Room, DataStore, Hilt or Manual DI, Coroutines & Flow, Android `PdfDocument`, Android Print Framework, Android Keystore, and an evaluated FOSS offline QR library.

<details>
<summary><strong>Architecture & Organization Hierarchy (Mermaid Diagram)</strong></summary>

```mermaid
flowchart TB
  Inst["Institute / Clinic / Hospital<br/>(Branding, Letterheads, Monogram)"]
  Dept["Departments (Optional)<br/>Solo practitioners need zero departments"]
  Doc["Doctors<br/>(Council Reg No., Optional HPR ID, Signature)"]
  Cert["9 Dedicated Certificate Workflows<br/>(Immutable Issued Snapshots + Vector PDF)"]
  Inst --> Dept --> Doc
  Inst --> Doc
  Doc --> Cert
```

</details>

---

## Documentation Navigation

Browse the full structured documentation in the **[CertQ Documentation Portal](docs/README.md)**:

| Area | Key Documents |
| :--- | :--- |
| **Product** | [PRD](docs/product/PRD.md) · [Roadmap](docs/product/ROADMAP.md) |
| **Decisions** | [Product Decisions](docs/decisions/PRODUCT_DECISIONS.md) · [ADR-001 (SDK Targets)](docs/decisions/ADR-001-SDK-TARGETS.md) · [ADR-002 (Dependency Policy)](docs/decisions/ADR-002-DEPENDENCY-POLICY.md) · [OD-012 (Signing Custody)](docs/decisions/OD-012-signing-key-custody.md) |
| **Architecture & Design** | [Architecture](docs/architecture/ARCHITECTURE.md) · [Database Schema](docs/architecture/DATABASE_SCHEMA.md) · [Design System](docs/design/DESIGN_SYSTEM.md) · [Screen Specs](docs/design/SCREEN_SPECIFICATIONS.md) |
| **Certificates & PDF** | [Certificate Rules](docs/certificates/CERTIFICATE_RULES.md) · [PDF Specification](docs/certificates/PDF_SPECIFICATION.md) |
| **Security & Privacy** | [Security Policy](SECURITY.md) · [Privacy Policy](PRIVACY.md) |
| **Engineering & QA** | [Checklist](docs/engineering/IMPLEMENTATION_CHECKLIST.md) · [Dependency Register](docs/engineering/DEPENDENCY_REGISTER.md) · [Toolchain](docs/engineering/TOOLCHAIN_SETUP.md) · [Testing](docs/quality-testing/TESTING.md) |
| **Release & Website** | [Distribution Strategy](docs/release-distribution/DISTRIBUTION_STRATEGY.md) · [FOSS Compliance](docs/release-distribution/FOSS_COMPLIANCE.md) · [Signing Custody](docs/release-distribution/SIGNING_KEY_CUSTODY.md) · [Release Security](docs/release-distribution/RELEASE_SECURITY.md) · [Website Plan](docs/website/WEBSITE_PLAN.md) |

---

## Roadmap

- **M0–M0.5 (Done):** Product foundation, release/distribution strategy, website plan, toolchain & IDE audit, public GitHub repository.
- **M1A (Current):** `OD-001` approved, `OD-002` prepared, `docs/` & `assets/` hierarchy, GitHub templates & governance docs.
- **M1B (Next):** Lock `OD-002`–`OD-014`, database schema, PDF coordinate grids, and design tokens.
- **M2–M8 (Planned):** Android project setup, onboarding, org/patient/certificate engines, PDF/print/QR, encrypted backup, QA & multi-channel release.

---

## Contributing, Security & License

- **Contributing:** See [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
- **Security Reporting:** See [SECURITY.md](SECURITY.md) for responsible vulnerability disclosure.
- **Changelog:** See [CHANGELOG.md](CHANGELOG.md).
- **License:** Licensed under the [Apache License 2.0](LICENSE) — Copyright 2026 **SuBZeRo**.

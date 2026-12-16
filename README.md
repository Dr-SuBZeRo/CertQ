# CertQ

**Medical Certificates, Made Simple.**

- **Version:** 0.1.0-docs (Planning & Documentation Foundation)
- **Developer:** SuBZeRo
- **Platform:** Standalone Android Application (Offline-First)
- **Target Market:** India
- **Proposed Application ID:** `com.certq`
- **License:** Apache License 2.0

---

## Overview

**CertQ** is a free, advertisement-free, subscription-free, privacy-focused, offline-first Android application designed for registered medical practitioners, clinics, and hospitals in India to create, issue, sign, print, share, verify, and manage professional medical certificates.

CertQ is a **dedicated certificate management application** — not a hospital management system (HMS), electronic medical record (EMR), or diagnostic system. Core workflows operate 100% offline with local-first storage and no mandatory registration, cloud accounts, or tracking SDKs.

---

## Visual Branding

Authoritative visual references are located in [`icon/`](icon/):
- **App Icon:** [`icon/icon.png`](icon/icon.png) — Square rounded app icon with medical certificate, caduceus, stethoscope, verification seal, deep blue/cyan wave band, "CertQ" wordmark, and cyan ECG pulse line.
- **Horizontal Logo:** [`icon/logo.png`](icon/logo.png) — Horizontal lockup featuring the certificate emblem, "CertQ" wordmark, cyan ECG pulse line, and tagline *"Medical Certificates, Made Simple."*
- **Splash Screen Attribution:** `by ❤️ SuBZeRo`

---

## Documentation Index

| Document | Purpose | Status |
| :--- | :--- | :--- |
| [PRD.md](PRD.md) | Authoritative Product Requirements Document | Populated (Baseline) |
| [PRODUCT_DECISIONS.md](PRODUCT_DECISIONS.md) | Finalized product decisions & open decision log | Populated (Baseline) |
| [ROADMAP.md](ROADMAP.md) | Phased development milestones | Populated (Baseline) |
| [IMPLEMENTATION_CHECKLIST.md](IMPLEMENTATION_CHECKLIST.md) | Planning, documentation, and milestone checklists | Populated (Baseline) |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Clean Architecture, MVVM, and planned tech stack | Initial Structure |
| [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) | Visual direction, tokens, floating nav, Q loader | Initial Structure |
| [SCREEN_SPECIFICATIONS.md](SCREEN_SPECIFICATIONS.md) | Onboarding, core tabs, and certificate flows | Initial Structure |
| [CERTIFICATE_RULES.md](CERTIFICATE_RULES.md) | Rules for the 9 certificate types & lifecycle | Initial Structure |
| [SECURITY.md](SECURITY.md) | App lock, Keystore, and encrypted backup specs | Initial Structure |
| [PRIVACY.md](PRIVACY.md) | Offline-first & zero-tracking privacy guarantees | Initial Structure |
| [PDF_SPECIFICATION.md](PDF_SPECIFICATION.md) | Paper sizes, layout, fonts, QR, and preservation | Initial Structure |
| [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) | Institute-centric local Room schema outline | Initial Structure |
| [TESTING.md](TESTING.md) | Unit, UI, PDF, backup, and manual device testing | Initial Structure |
| [DISTRIBUTION_STRATEGY.md](DISTRIBUTION_STRATEGY.md) | GitHub, Play Store, F-Droid, IzzyOnDroid, Obtainium, Website | Planning Baseline |
| [RELEASE_ENGINEERING.md](RELEASE_ENGINEERING.md) | Future GitHub Actions CI/CD & reproducible builds | Planned |
| [SIGNING_AND_VERSIONING.md](SIGNING_AND_VERSIONING.md) | Signing keys, backup, rotation, and versioning policy | Proposed |
| [STORE_METADATA_PLAN.md](STORE_METADATA_PLAN.md) | Fastlane layout & Google Play / FOSS store checklists | Planned |
| [WEBSITE_PLAN.md](WEBSITE_PLAN.md) | Plan for `https://dr-subzero.github.io/certq/` | Planning Baseline |
| [WEBSITE_CONTENT_SPECIFICATION.md](WEBSITE_CONTENT_SPECIFICATION.md) | Website copy, sections, and download spec | Planning Baseline |
| [WEBSITE_RELEASE_LINKS.md](WEBSITE_RELEASE_LINKS.md) | Verified channel link registry (no invented URLs) | Active Registry |
| [FOSS_COMPLIANCE.md](FOSS_COMPLIANCE.md) | Apache 2.0 & F-Droid / IzzyOnDroid dependency policy | Baseline Policy |
| [TOOLCHAIN_SETUP.md](TOOLCHAIN_SETUP.md) | Windows JDK/SDK/Git/Python audit & toolchain | Audited |
| [ANTIGRAVITY_SETUP.md](ANTIGRAVITY_SETUP.md) | Antigravity IDE, plugins, MCP & `.agents/rules/` | Audited & Configured |
| [SKILLS_AND_EXTENSIONS.md](SKILLS_AND_EXTENSIONS.md) | IDE extensions & candidate agent skills evaluation | Audited |
| [DEPENDENCY_REGISTER.md](DEPENDENCY_REGISTER.md) | Dependency governance across build, runtime, IDE & CI | Initial Register |
| [CHANGELOG.md](CHANGELOG.md) | Documentation & release change history | Active |

---

## Current Project Status

**Milestone 0.5 — Release Engineering, Website & Developer Environment Foundation (Current)**
- 27 documentation files and 6 project-local `.agents/rules/` files established.
- Windows toolchain and Antigravity IDE audited (no unapproved installations or global changes made).
- No Android/Gradle project initialized yet; no application source code generated yet.
- Pending developer review of `OPEN` decisions (`OD-001`–`OD-014`) before Milestone 1 (Technical Design & Architecture Lock).

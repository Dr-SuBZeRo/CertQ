# CertQ Documentation Portal

Welcome to the **CertQ** documentation portal. All product, architecture, design, certificate, security, and release specifications are organized by domain below.

```mermaid
flowchart LR
  Root["README.md"] --> Portal["docs/README.md"]
  Portal --> Product["product/<br/>PRD & Roadmap"]
  Portal --> Decisions["decisions/<br/>Product Decisions & ADRs"]
  Portal --> Arch["architecture/<br/>Clean Arch & DB Schema"]
  Portal --> Design["design/<br/>Design System & Screens"]
  Portal --> Certs["certificates/<br/>9 Workflows & PDF Spec"]
  Portal --> Sec["security-privacy/<br/>Security & Privacy"]
  Portal --> Eng["engineering/<br/>Checklists, Tooling & Deps"]
  Portal --> QA["quality-testing/<br/>Testing Strategy"]
  Portal --> Rel["release-distribution/<br/>Stores, CI/CD, FOSS & Signing"]
  Portal --> Web["website/<br/>dr-subzero.github.io/certq/"]
```

---

## Status Legend
- **Approved** — Authoritative baseline approved by the developer (`SuBZeRo`).
- **Draft / Initial** — Structured initial specification; unresolved items marked `OPEN` for Milestone 1B.
- **Proposed / Open** — Pending explicit developer review and approval.

---

## 1. Product & Decisions

| Document | Description | Status |
| :--- | :--- | :--- |
| [PRD.md](product/PRD.md) | Authoritative Product Requirements Document covering scope, org hierarchy, 9 workflows, and constraints. | Approved Baseline |
| [ROADMAP.md](product/ROADMAP.md) | Phased development milestones from M0 through v1.0 release preparation (M8). | Approved Baseline |
| [PRODUCT_DECISIONS.md](decisions/PRODUCT_DECISIONS.md) | Master log of finalized decisions (`PD-001`–`PD-018`) and open decisions (`OD-001`–`OD-014`). | Active Register |
| [ADR-001-SDK-TARGETS.md](decisions/ADR-001-SDK-TARGETS.md) | `OD-001` decision locking `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`. | **Approved (16 Dec 2026)** |
| [ADR-002-DEPENDENCY-POLICY.md](decisions/ADR-002-DEPENDENCY-POLICY.md) | `OD-002` technology stack, DI, QR separation, and stable-only FOSS dependency policy. | Proposed / Open |
| [OD-012-signing-key-custody.md](decisions/OD-012-signing-key-custody.md) | `OD-012` signing-key custody, channel key separation, and local vs. CI signing proposal. | Proposed / Open |

---

## 2. Architecture & Design

| Document | Description | Status |
| :--- | :--- | :--- |
| [ARCHITECTURE.md](architecture/ARCHITECTURE.md) | Clean Architecture + MVVM layering, planned stack, and logical modules. | Draft / Initial |
| [DATABASE_SCHEMA.md](architecture/DATABASE_SCHEMA.md) | Institute-centric Room schema outline, non-destructive archival, and immutable snapshots. | Draft / Initial |
| [DESIGN_SYSTEM.md](design/DESIGN_SYSTEM.md) | Visual identity, blue/cyan direction, floating island nav, and custom `Q` loader. | Draft / Initial |
| [SCREEN_SPECIFICATIONS.md](design/SCREEN_SPECIFICATIONS.md) | 9-step resumable onboarding, welcome-screen restore, and 5 main navigation destinations. | Draft / Initial |

---

## 3. Certificates & PDF Engine

| Document | Description | Status |
| :--- | :--- | :--- |
| [CERTIFICATE_RULES.md](certificates/CERTIFICATE_RULES.md) | Rules for the 9 dedicated certificate workflows, auto-drafts, immutability, and void/replace. | Draft / Initial |
| [PDF_SPECIFICATION.md](certificates/PDF_SPECIFICATION.md) | A4/A5/Legal paper sizes, selectable Unicode text, 5 letterheads, QR, and preservation. | Draft / Initial |

---

## 4. Security & Privacy

| Document | Description | Status |
| :--- | :--- | :--- |
| [SECURITY.md](../SECURITY.md) | App lock, Android Keystore, encrypted `.certqbackup`, signature honesty, and vulnerability reporting. | Draft / Initial |
| [PRIVACY.md](../PRIVACY.md) | Offline-first, zero-account, zero-tracking, and patient data minimization commitments. | Approved Baseline |
| [security-privacy/README.md](security-privacy/README.md) | Portal pointer to root security and privacy policies. | Active |

---

## 5. Engineering, Tooling & Quality

| Document | Description | Status |
| :--- | :--- | :--- |
| [IMPLEMENTATION_CHECKLIST.md](engineering/IMPLEMENTATION_CHECKLIST.md) | Milestone checklists tracking M0, M0.5, M1A, M1B, and M2+ readiness. | Active |
| [DEPENDENCY_REGISTER.md](engineering/DEPENDENCY_REGISTER.md) | Structured evaluation register for runtime, build-tool, IDE, and CI dependencies. | Proposed / Open |
| [TOOLCHAIN_SETUP.md](engineering/TOOLCHAIN_SETUP.md) | Windows JDK, Android SDK, Git, and CLI audit with recommended toolchain. | Audited |
| [ANTIGRAVITY_SETUP.md](engineering/ANTIGRAVITY_SETUP.md) | Antigravity IDE plugins, MCP configuration, and `.agents/rules/` structure. | Audited |
| [SKILLS_AND_EXTENSIONS.md](engineering/SKILLS_AND_EXTENSIONS.md) | IDE extensions audit and external agent skill repository evaluations. | Audited |
| [TESTING.md](quality-testing/TESTING.md) | JVM unit, Room migration, PDF, backup/crypto, and developer-owned physical-device QA scope. | Draft / Initial |

---

## 6. Release, Distribution & Website

| Document | Description | Status |
| :--- | :--- | :--- |
| [DISTRIBUTION_STRATEGY.md](release-distribution/DISTRIBUTION_STRATEGY.md) | Synchronized strategy for GitHub, Google Play, F-Droid, IzzyOnDroid, Obtainium, and Website. | Approved Baseline |
| [FOSS_COMPLIANCE.md](release-distribution/FOSS_COMPLIANCE.md) | Apache 2.0, zero-GMS/Firebase, and F-Droid / IzzyOnDroid compliance policy. | Approved Baseline |
| [RELEASE_ENGINEERING.md](release-distribution/RELEASE_ENGINEERING.md) | Planned GitHub Actions CI/CD stages and reproducible build requirements. | Draft / Initial |
| [SIGNING_AND_VERSIONING.md](release-distribution/SIGNING_AND_VERSIONING.md) | Play App Signing, Upload Key, Direct Key, key backup, and `versionCode` policy. | Proposed / Open |
| [SIGNING_KEY_CUSTODY.md](release-distribution/SIGNING_KEY_CUSTODY.md) | Channel signing identities, Windows encrypted custody, and compromise recovery. | Proposed / Open |
| [RELEASE_SECURITY.md](release-distribution/RELEASE_SECURITY.md) | Local vs. CI signing, least-privilege GitHub Actions, and 11-stage release pipeline. | Proposed / Open |
| [ARTIFACT_VERIFICATION.md](release-distribution/ARTIFACT_VERIFICATION.md) | Signature/checksum verification, release manifest, and authenticity boundaries. | Draft / Initial |
| [STORE_METADATA_PLAN.md](release-distribution/STORE_METADATA_PLAN.md) | Fastlane metadata structure and Google Play / F-Droid / IzzyOnDroid checklists. | Draft / Initial |
| [WEBSITE_PLAN.md](website/WEBSITE_PLAN.md) | Static, zero-tracking product site plan for `https://dr-subzero.github.io/certq/`. | Approved Baseline |
| [WEBSITE_CONTENT_SPECIFICATION.md](website/WEBSITE_CONTENT_SPECIFICATION.md) | Page-by-page content specification and verified download presentation rules. | Draft / Initial |
| [WEBSITE_RELEASE_LINKS.md](website/WEBSITE_RELEASE_LINKS.md) | Verified channel link registry (no invented URLs). | Active Registry |

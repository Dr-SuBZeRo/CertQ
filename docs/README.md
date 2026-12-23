# CertQ Documentation Portal

Welcome to the **CertQ** documentation portal. All product, architecture, design, certificate, security, and release specifications are organized by domain below.

## Status Legend
- **Approved** — Authoritative baseline approved by the developer.
- **Draft / Initial** — Structured initial specification; unresolved items remain open.
- **Proposed / Open** — Pending explicit developer review and approval.

## 1. Product & Decisions

| Document | Description | Status |
| :--- | :--- | :--- |
| [PRD.md](product/PRD.md) | Product requirements, organization hierarchy, nine workflows and constraints. | Approved Baseline |
| [ROADMAP.md](product/ROADMAP.md) | Phased development milestones through v1.0 release preparation. | Approved Baseline |
| [PRODUCT_DECISIONS.md](decisions/PRODUCT_DECISIONS.md) | Master log of finalized and unresolved decisions. | Active Register |
| [ADR-001-SDK-TARGETS.md](decisions/ADR-001-SDK-TARGETS.md) | SDK target decision. | Approved |
| [ADR-002-DEPENDENCY-POLICY.md](decisions/ADR-002-DEPENDENCY-POLICY.md) | Dependency policy and technology proposal. | Proposed / Open |
| [OD-012-signing-key-custody.md](decisions/OD-012-signing-key-custody.md) | Approved signing-key custody, local signing, backup restoration and compromise recovery decision. | **Approved (16 Dec 2026)** |

## 2. Architecture & Design

| Document | Description | Status |
| :--- | :--- | :--- |
| [ARCHITECTURE.md](architecture/ARCHITECTURE.md) | Clean Architecture, MVVM and planned modules. | Draft / Initial |
| [DATABASE_SCHEMA.md](architecture/DATABASE_SCHEMA.md) | Institute-centric data schema and historical snapshots. | Draft / Initial |
| [DESIGN_SYSTEM.md](design/DESIGN_SYSTEM.md) | Visual identity, palette, navigation and motion. | Draft / Initial |
| [SCREEN_SPECIFICATIONS.md](design/SCREEN_SPECIFICATIONS.md) | Onboarding and primary navigation specifications. | Draft / Initial |

## 3. Certificates & PDF Engine

| Document | Description | Status |
| :--- | :--- | :--- |
| [CERTIFICATE_RULES.md](certificates/CERTIFICATE_RULES.md) | Nine certificate workflows, immutability, void and replacement. | Requires developer/doctor review |
| [CERTIFICATE_SPECIFICATIONS.md](certificates/CERTIFICATE_SPECIFICATIONS.md) | Master specification for all 9 certificate workflows, leave policy, and safeguards. | Requires developer/doctor review |
| [CERTIFICATE_WORDING_TEMPLATES.md](certificates/CERTIFICATE_WORDING_TEMPLATES.md) | Editable professional wording templates for all 9 certificate types. | Requires developer/doctor review |
| [CERTIFICATE_FIELD_MATRIX.md](certificates/CERTIFICATE_FIELD_MATRIX.md) | Field-by-field `M`/`CM`/`O`/`AC`/`SG` classification across all 9 types. | Requires developer/doctor review |
| [CERTIFICATE_VALIDATION_MATRIX.md](certificates/CERTIFICATE_VALIDATION_MATRIX.md) | Type-specific validation, date ordering, and 30-day review threshold rules. | Requires developer/doctor review |
| [CERTIFICATE_PDF_LAYOUT_SPECIFICATION.md](certificates/CERTIFICATE_PDF_LAYOUT_SPECIFICATION.md) | A4/A5/Legal PDF layout zones, pagination, and watermark rules. | Requires developer/doctor review |
| [CERTIFICATE_REVIEW_CHECKLIST.md](certificates/CERTIFICATE_REVIEW_CHECKLIST.md) | Sign-off checklist for developer and practitioner review prior to M3B. | Requires developer/doctor review |
| [INDIAN_MEDICAL_COUNCIL_DIRECTORY.md](certificates/INDIAN_MEDICAL_COUNCIL_DIRECTORY.md) | Offline NMC State/UT Medical Council directory governance. | Implemented (v2026.12.1) |
| [PDF_SPECIFICATION.md](certificates/PDF_SPECIFICATION.md) | Paper sizes, selectable Unicode text, letterheads, pagination, and QR. | Requires developer/doctor review |

## 4. Security & Privacy

| Document | Description | Status |
| :--- | :--- | :--- |
| [SECURITY.md](../SECURITY.md) | Application security, local data and backup commitments. | Draft / Initial |
| [PRIVACY.md](../PRIVACY.md) | Offline-first, no mandatory account and data minimization. | Approved Baseline |
| [security-privacy/README.md](security-privacy/README.md) | Portal pointer to root security and privacy policies. | Active |

## 5. Engineering, Tooling & Quality

| Document | Description | Status |
| :--- | :--- | :--- |
| [IMPLEMENTATION_CHECKLIST.md](engineering/IMPLEMENTATION_CHECKLIST.md) | Milestone readiness and implementation checklist. | Active |
| [DEPENDENCY_REGISTER.md](engineering/DEPENDENCY_REGISTER.md) | Runtime, build-tool, IDE and CI dependency evaluation. | Proposed / Open |
| [TOOLCHAIN_SETUP.md](engineering/TOOLCHAIN_SETUP.md) | Windows JDK, Android SDK, Git and CLI audit. | Audited |
| [ANTIGRAVITY_SETUP.md](engineering/ANTIGRAVITY_SETUP.md) | Workspace setup and project engineering rules. | Audited |
| [SKILLS_AND_EXTENSIONS.md](engineering/SKILLS_AND_EXTENSIONS.md) | IDE extensions and skill evaluations. | Audited |
| [TESTING.md](quality-testing/TESTING.md) | Unit, migration, PDF, backup/crypto and device QA strategy. | Draft / Initial |

## 6. Release, Distribution & Website

| Document | Description | Status |
| :--- | :--- | :--- |
| [DISTRIBUTION_STRATEGY.md](release-distribution/DISTRIBUTION_STRATEGY.md) | Six-channel distribution strategy. | Approved Baseline |
| [FOSS_COMPLIANCE.md](release-distribution/FOSS_COMPLIANCE.md) | FOSS and store compliance. | Approved Baseline |
| [RELEASE_ENGINEERING.md](release-distribution/RELEASE_ENGINEERING.md) | CI/CD and release engineering plan. | Draft / Initial |
| [SIGNING_AND_VERSIONING.md](release-distribution/SIGNING_AND_VERSIONING.md) | Signing identities, custody and versioning. | OD-011 / OD-012 Approved |
| [SIGNING_KEY_CUSTODY.md](release-distribution/SIGNING_KEY_CUSTODY.md) | Encrypted offline custody, independent backup restore and compromise runbooks. | OD-012 Approved |
| [RELEASE_SECURITY.md](release-distribution/RELEASE_SECURITY.md) | Local signing, CI isolation, release gates and incident controls. | OD-012 Approved |
| [ARTIFACT_VERIFICATION.md](release-distribution/ARTIFACT_VERIFICATION.md) | Signature, checksum, manifest and channel verification. | OD-012 Approved |
| [STORE_METADATA_PLAN.md](release-distribution/STORE_METADATA_PLAN.md) | Store metadata and channel checklists. | Draft / Initial |
| [WEBSITE_PLAN.md](website/WEBSITE_PLAN.md) | Static product site plan. | Approved Baseline |
| [WEBSITE_CONTENT_SPECIFICATION.md](website/WEBSITE_CONTENT_SPECIFICATION.md) | Product website content specification. | Draft / Initial |
| [WEBSITE_RELEASE_LINKS.md](website/WEBSITE_RELEASE_LINKS.md) | Verified channel link registry. | Active Registry |

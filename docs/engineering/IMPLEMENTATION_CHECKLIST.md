# Implementation Checklist — CertQ

- **Document Version:** 1.0.0
- **Owner:** SuBZeRo
- **Current Milestone:** M0 — Project Initialization & Product Foundation

---

## Milestone 0: Planning & Documentation Foundation

### Workspace & Asset Verification
- [x] Inspect `G:\SuBZeRo\CertQ` directory contents
- [x] Verify official branding assets exist (`assets/branding/icon/icon.png`, `assets/branding/logo/logo.png`)
- [x] Confirm no existing Gradle/Android project or Git repo is overwritten
- [x] Confirm zero application code generated, zero dependencies installed, zero device tests run

### Required Documentation Deliverables (15 Files)
- [x] `README.md` — Project overview & documentation index
- [x] `PRD.md` — Approved product requirements baseline
- [x] `PRODUCT_DECISIONS.md` — Finalized decisions & `OPEN` decision log
- [x] `ROADMAP.md` — Phased development milestones (M0–M8)
- [x] `IMPLEMENTATION_CHECKLIST.md` — Milestone checklists
- [x] `ARCHITECTURE.md` — Initial Clean Architecture / MVVM structure
- [x] `DESIGN_SYSTEM.md` — Initial visual direction, tokens, floating nav, `Q` loader
- [x] `SCREEN_SPECIFICATIONS.md` — Initial screen inventory & onboarding flow
- [x] `CERTIFICATE_RULES.md` — Initial 9-certificate rules & lifecycle spec
- [x] `SECURITY.md` — Initial app lock, Keystore & encrypted backup spec
- [x] `PRIVACY.md` — Initial offline-first & zero-tracking policy
- [x] `PDF_SPECIFICATION.md` — Initial A4/A5/Legal PDF & QR specification
- [x] `DATABASE_SCHEMA.md` — Initial institute-centric Room schema outline
- [x] `TESTING.md` — Initial testing strategy & manual device test scope
- [x] `CHANGELOG.md` — Initial documentation changelog

### Developer Sign-Off (Before Milestone 1B / M2)
- [x] Approve `OD-001` (`minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`) — *Approved 16 December 2026*
- [ ] Review and approve `OD-002` (Dependency policy & DI/QR choices)
- [ ] Resolve remaining `OPEN` decisions (`OD-003` to `OD-014`) in [PRODUCT_DECISIONS.md](../decisions/PRODUCT_DECISIONS.md)
- [ ] Authorize transition to Milestone 1B (Detailed Technical Design Lock)

---

## Milestone 1A: Architecture Decision Record & Repository Organization
- [x] Reorganize repository into clean `docs/`, `assets/`, `.github/`, `.agents/` hierarchy
- [x] Record `OD-001` as APPROVED in [ADR-001-SDK-TARGETS.md](../decisions/ADR-001-SDK-TARGETS.md)
- [x] Prepare `OD-002` proposal in [ADR-002-DEPENDENCY-POLICY.md](../decisions/ADR-002-DEPENDENCY-POLICY.md) & [DEPENDENCY_REGISTER.md](DEPENDENCY_REGISTER.md)
- [x] Add GitHub templates (`.github/ISSUE_TEMPLATE/`, `PULL_REQUEST_TEMPLATE.md`) and governance docs (`CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`)
- [x] Create `docs/README.md` documentation portal and polish root `README.md` with Mermaid diagrams

---

## Milestone 0.5: Release Engineering, Website & Dev Environment Foundation
- [x] Audit Windows toolchain (`TOOLCHAIN_SETUP.md`) and Antigravity IDE (`ANTIGRAVITY_SETUP.md`)
- [x] Evaluate candidate skills & IDE extensions (`SKILLS_AND_EXTENSIONS.md`) without unapproved installs
- [x] Create project-local `.agents/rules/` (6 rule files) and `.agents/skills/` placeholder
- [x] Document multi-channel distribution (`DISTRIBUTION_STRATEGY.md`, `STORE_METADATA_PLAN.md`, `FOSS_COMPLIANCE.md`)
- [x] Document CI/CD release pipeline & signing/versioning (`RELEASE_ENGINEERING.md`, `SIGNING_AND_VERSIONING.md`)
- [x] Document official website plan (`WEBSITE_PLAN.md`, `WEBSITE_CONTENT_SPECIFICATION.md`, `WEBSITE_RELEASE_LINKS.md`)
- [x] Establish `DEPENDENCY_REGISTER.md`

---

## Milestone 1B: Technical Design & Architecture Lock (Upcoming)
- [ ] Lock exact compatible dependency versions after `OD-002` approval
- [ ] Finalize Material 3 color hex tokens and typography scale from official branding assets
- [ ] Finalize Room entity definitions, foreign keys, indices, and archival flags
- [ ] Finalize exact field schemas and wording templates for all 9 certificate types *(drafted in `docs/certificates/CERTIFICATE_SPECIFICATIONS.md`, `CERTIFICATE_WORDING_TEMPLATES.md`, `CERTIFICATE_FIELD_MATRIX.md`, `CERTIFICATE_VALIDATION_MATRIX.md`, `CERTIFICATE_PDF_LAYOUT_SPECIFICATION.md`, and `CERTIFICATE_REVIEW_CHECKLIST.md` — awaiting developer/doctor review)*
- [ ] Finalize `.certqbackup` encryption, KDF, and integrity verification specification
- [ ] Finalize offline QR code payload schema and PDF coordinate layouts (A4, A5, Legal)

## Milestone 2+: Implementation Milestones (Blocked Until M1B Complete)
- [ ] Initialize Apache License 2.0 Android Gradle project (`com.certq`)
- [ ] Implement core modules per M2–M8 in [ROADMAP.md](../product/ROADMAP.md)

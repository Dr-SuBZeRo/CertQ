# Implementation Checklist — CertQ

- **Document Version:** 1.0.0
- **Owner:** SuBZeRo
- **Current Milestone:** M0 — Project Initialization & Product Foundation

---

## Milestone 0: Planning & Documentation Foundation

### Workspace & Asset Verification
- [x] Inspect `G:\SuBZeRo\CertQ` directory contents
- [x] Verify official branding assets exist (`icon/icon.png`, `icon/logo.png`)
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

### Developer Sign-Off (Before Milestone 1)
- [ ] Review and approve `PRD.md` and `PRODUCT_DECISIONS.md`
- [ ] Resolve `OPEN` decisions (`OD-001` to `OD-014`) in `PRODUCT_DECISIONS.md`
- [ ] Authorize transition to Milestone 1 (Technical Design & Architecture Lock)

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

## Milestone 1: Technical Design & Architecture Lock (Upcoming)
- [ ] Lock `minSdk`, `targetSdk`, `compileSdk`, and exact dependency versions
- [ ] Finalize Material 3 color hex tokens and typography scale from official branding assets
- [ ] Finalize Room entity definitions, foreign keys, indices, and archival flags
- [ ] Finalize exact field schemas and wording templates for all 9 certificate types
- [ ] Finalize `.certqbackup` encryption, KDF, and integrity verification specification
- [ ] Finalize offline QR code payload schema and PDF coordinate layouts (A4, A5, Legal)

## Milestone 2+: Implementation Milestones (Blocked Until M1 Complete)
- [ ] Initialize Git repository and Apache License 2.0 `LICENSE` file
- [ ] Initialize Android Gradle project (`com.certq`)
- [ ] Implement core modules per M2–M8 in [ROADMAP.md](ROADMAP.md)

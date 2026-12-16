# Changelog — CertQ

All notable changes to CertQ documentation and future releases will be documented in this file.

---

## [0.4.0-docs] — 2026-12-16 (Milestone 1B: OD-012 Signing-Key Custody & Release Security)

### Added
- Created `docs/decisions/OD-012-signing-key-custody.md` (`PROPOSED — AWAITING DEVELOPER APPROVAL`, approval date blank).
- Created `docs/release-distribution/SIGNING_KEY_CUSTODY.md`, `docs/release-distribution/RELEASE_SECURITY.md`, and `docs/release-distribution/ARTIFACT_VERIFICATION.md`.

### Changed
- Recorded `OD-011` as **APPROVED** in `docs/decisions/PRODUCT_DECISIONS.md` (Both AAB & APK, Universal APK, Separate signing arrangements, Semantic versioning, GitHub Actions + local builds, Manual approval for every release).
- Updated `SIGNING_AND_VERSIONING.md`, `DISTRIBUTION_STRATEGY.md`, `docs/README.md`, and `README.md` (noting Google Play remains blocked until an eligible, verified organization developer account exists).

---

## [0.3.0-docs] — 2026-12-16 (Milestone 1A: Architecture Decision Record & Repository Organization)

### Added
- Created `docs/README.md` documentation portal with category navigation, status indicators, and Mermaid diagram.
- Created `docs/decisions/ADR-001-SDK-TARGETS.md` (`OD-001` **APPROVED**: `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`).
- Created `docs/decisions/ADR-002-DEPENDENCY-POLICY.md` (`OD-002` prepared for developer review).
- Added GitHub governance & templates: `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `.github/PULL_REQUEST_TEMPLATE.md`, `.github/ISSUE_TEMPLATE/bug_report.md`, `.github/ISSUE_TEMPLATE/feature_request.md`, and `docs/security-privacy/README.md`.

### Changed
- Reorganized repository into `docs/`, `assets/branding/`, `.github/`, and `.agents/` using `git mv` to preserve history.
- Updated `README.md` with official logo, verified badges, Mermaid hierarchy diagram, and portal navigation.
- Updated `DEPENDENCY_REGISTER.md` with full evaluation fields (`Library`, `Purpose`, `Version`, `License`, `Official source`, `Maintenance`, `Compatibility`, `Decision`, `Risk`).
- Updated `PRD.md`, `ROADMAP.md`, `ARCHITECTURE.md`, `PRODUCT_DECISIONS.md`, `TOOLCHAIN_SETUP.md`, `IMPLEMENTATION_CHECKLIST.md`, `DESIGN_SYSTEM.md`, `CERTIFICATE_RULES.md`, `SCREEN_SPECIFICATIONS.md`, and `SECURITY.md`.

---

## [0.2.0-docs] — 2026-12-16 (Milestone 0.5: Release Engineering, Website & Dev Environment Foundation)

### Added
- Initialized local Git repository (`main`), `.gitignore`, and Apache License 2.0 (`LICENSE`), and published documentation foundation to `https://github.com/Dr-SuBZeRo/CertQ`.
- Created 12 release, distribution, website, and tooling documents:
  - `DISTRIBUTION_STRATEGY.md`, `RELEASE_ENGINEERING.md`, `SIGNING_AND_VERSIONING.md`, `STORE_METADATA_PLAN.md`
  - `WEBSITE_PLAN.md`, `WEBSITE_CONTENT_SPECIFICATION.md`, `WEBSITE_RELEASE_LINKS.md`, `FOSS_COMPLIANCE.md`
  - `TOOLCHAIN_SETUP.md`, `ANTIGRAVITY_SETUP.md`, `SKILLS_AND_EXTENSIONS.md`, `DEPENDENCY_REGISTER.md`
- Created `.agents/rules/` with 6 project-local rule files (`certq-product-rules.md`, `android-architecture-rules.md`, `ui-design-rules.md`, `security-rules.md`, `testing-rules.md`, `release-rules.md`).
- Audited Windows toolchain and Antigravity IDE environment without modifying global configs or installing unapproved tools.

### Changed
- Updated `PRD.md`, `PRODUCT_DECISIONS.md` (added `PD-016`–`PD-018` and `OD-010`–`OD-014`), `ROADMAP.md`, `IMPLEMENTATION_CHECKLIST.md`, `ARCHITECTURE.md`, `PRIVACY.md`, `SECURITY.md`, `TESTING.md`, and `README.md`.

---

## [0.1.0-docs] — 2026-12-16 (Milestone 0: Project Initialization & Product Foundation)

### Added
- Established initial 15-file documentation foundation in `G:\SuBZeRo\CertQ`:
  - `README.md`
  - `PRD.md`
  - `PRODUCT_DECISIONS.md`
  - `ROADMAP.md`
  - `IMPLEMENTATION_CHECKLIST.md`
  - `ARCHITECTURE.md`
  - `DESIGN_SYSTEM.md`
  - `SCREEN_SPECIFICATIONS.md`
  - `CERTIFICATE_RULES.md`
  - `SECURITY.md`
  - `PRIVACY.md`
  - `PDF_SPECIFICATION.md`
  - `DATABASE_SCHEMA.md`
  - `TESTING.md`
  - `CHANGELOG.md`
- Verified preservation of official branding assets in `icon/icon.png` and `icon/logo.png`.
- Recorded finalized product decisions (`PD-001` to `PD-015`) and unresolved decisions (`OD-001` to `OD-009`).

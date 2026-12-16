# Changelog — CertQ

All notable changes to CertQ documentation and future releases will be documented in this file.

---

## [0.5.0-docs] — 2026-12-16 (OD-012 Approved: Signing-Key Custody & Recovery)

### Changed
- Approved OD-012 Option B: separate channel signing identities, encrypted offline-backed local custody, CI verification without production keys, local production signing and mandatory manual publication approval.
- Updated the OD-012 decision record and master Product Decisions register to approved status.
- Clarified that encrypted `.certqbackup` restoration must work independently of the old signing key, old installation and old device, with validation/staging before transactional replacement.
- Added recovery acceptance criteria and explicit direct-signing-key loss/compromise migration limitations.
- Updated signing, release-security, artifact-verification and documentation-portal references.

### Security boundaries
- No production keys generated or imported.
- No production signing configuration or GitHub signing secrets configured.
- No production APK/AAB signed, uploaded or published.
- Google Play remains blocked pending eligible organization-account verification.

---

## [0.4.0-docs] — 2026-12-16 (Milestone 1B: OD-012 Signing-Key Custody & Release Security)

### Added
- Created the OD-012 proposal and signing custody, release security and artifact verification documentation.

### Changed
- Recorded OD-011 as approved and documented its package, ABI, signing separation, versioning, CI and manual publishing decisions.

---

## [0.3.0-docs] — 2026-12-16 (Milestone 1A: Architecture Decision Record & Repository Organization)

### Added
- Created the documentation portal, SDK decision record, dependency policy proposal and GitHub governance templates.

### Changed
- Reorganized repository documentation and branding assets into the documented directory structure.
- Updated product, architecture, design, certificate, tooling, security and website documentation.

---

## [0.2.0-docs] — 2026-12-16 (Milestone 0.5: Release Engineering, Website & Dev Environment Foundation)

### Added
- Added release, distribution, website, tooling and project-rule documentation.

### Changed
- Updated the product baseline, roadmap, implementation checklist, architecture, privacy, security and testing documentation.

---

## [0.1.0-docs] — 2026-12-16 (Milestone 0: Project Initialization & Product Foundation)

### Added
- Established the initial CertQ product and technical documentation foundation.
- Preserved the approved official branding assets.

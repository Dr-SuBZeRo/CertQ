<div align="center">

  <img src="assets/branding/logo/logo.png" alt="CertQ — Medical Certificates, Made Simple" width="520">

  # CertQ

  **Medical Certificates, Made Simple.**

  Offline-first medical certificate management for Android.

  <a href="https://github.com/Dr-SuBZeRo/CertQ"><img src="https://img.shields.io/badge/Project-Active%20Development-1769AA?style=for-the-badge" alt="Active development"></a>
  <img src="https://img.shields.io/badge/Release-Pre--release%20only-64748b?style=for-the-badge" alt="Pre-release only">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-123B67?style=for-the-badge" alt="Apache 2.0"></a>
  <img src="https://img.shields.io/badge/Android-API%2026%E2%80%9336-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android API 26 to 36">

  <br>

  <a href="https://dr-subzero.github.io/certq/">Website</a> ·
  <a href="https://dr-subzero.github.io/certq/privacy/">Privacy notice</a> ·
  <a href="https://github.com/Dr-SuBZeRo/CertQ/issues">Issues</a> ·
  <a href="https://github.com/Dr-SuBZeRo/CertQ/releases">Releases</a>

</div>

---

> [!IMPORTANT]
> **Development status — 23 December 2026:** CertQ is an actively developed Android application. The current `main` branch includes the nine certificate workflows, patient and organization management, certificate issuance/PDF foundation, the redesigned Certificate Experience, and the unified Clinical Bento interface. A **development/debug pre-release** (`v0.1.0-dev`) is published for evaluation; it is not a production release. Certificate wording still requires practising-doctor review, and all certificate PDFs and print outputs require physical-device acceptance. Do not use this debug build with real patient data or to issue real medical certificates.

## At a glance

| | |
|---|---|
| **Application** | CertQ |
| **Application ID** | com.certq |
| **Platform** | Android |
| **Minimum Android** | Android 8.0 · API 26 |
| **Compile / target SDK** | API 36 |
| **Language & UI** | Kotlin · Jetpack Compose · Material 3 |
| **Architecture** | MVVM · layered / Clean Architecture |
| **Local database** | Room · SQLite |
| **Current development version** | 0.1.0-dev · versionCode 1 (development only) |
| **Database schema** | Room schema version 8 |
| **License** | Apache License 2.0 |
| **Developer** | SuBZeRo |

## What CertQ is

CertQ is a focused certificate-management application for individual medical practitioners, clinics and hospitals in India. It is designed to help practitioners prepare, review, issue, print, share and maintain professional medical certificates.

CertQ is **not** a Hospital Management System, Electronic Medical Record system, diagnostic tool or clinical decision-support system. It does not verify a practitioner's registration or replace professional judgement. The issuing practitioner remains responsible for the clinical assessment, certificate content and decision to issue.

## Product principles

- **Offline-first:** Core workflows are designed to operate locally without an Internet connection.
- **Local data ownership:** Patient, practitioner, institute and certificate information is stored on the device.
- **No mandatory account:** No sign-up, phone verification, email registration or cloud account is required.
- **No advertising or subscriptions:** No ads, paid tiers, subscriptions or in-app purchases.
- **No analytics or tracking SDKs:** No analytics, telemetry or advertising SDKs are included in the current application.
- **Data minimisation:** Do not collect Aadhaar or unrelated government identifiers.
- **Historical integrity:** Issued certificate identity and wording are preserved as snapshots; historical records must not be silently rewritten by later profile or template changes.
- **FOSS direction:** Runtime dependencies are selected with free/open-source distribution requirements in mind.

## Certificate workflows

The product scope contains nine distinct certificate types. Each has its own typed payload, fields, validation and wording branches; they are not intended to be one generic form.

| # | Certificate | Workflow focus |
|---:|---|---|
| 1 | Medical Leave / Sick Leave | Examination, treatment basis, leave period and return-to-duty information |
| 2 | Medical Fitness | Explicit fitness decision, restrictions, review and validity |
| 3 | Medical Fitness for Job Joining | Employer, designation, examination and role-related decision |
| 4 | Medical Leave Extension | Link to earlier leave, reassessment and extension period |
| 5 | General Medical Certificate | Stated purpose, clinical findings and doctor's opinion |
| 6 | Hospital Admission | Admission details and explicit currently-admitted/discharged status |
| 7 | Medical Attendance | One or more individual attendance dates |
| 8 | Travel Fitness | Travel mode, route, period, decision and precautions |
| 9 | School / College Medical | Student, institution and absence / fitness / missed-exam purpose |

## Implemented development foundation

The following capabilities are present in the current source tree. These are implementation milestones, not a claim that the application is production-ready.

### Organisation and people
- Institute / clinic / hospital profile management.
- Optional institute-scoped department management.
- Doctor profiles, institute associations and department assignment.
- Offline searchable Indian modern-medicine medical council directory.
- Patient registration, validation, search, details and certificate history.
- Active institute and doctor context with association checks.

### Certificate workflow
- Nine typed certificate payloads and dedicated draft forms.
- Draft auto-save, review state, archive / restore and safe draft deletion.
- Certificate-specific validation and conditional fields.
- Versioned template registry and wording renderer.
- Diagnosis disclosure defaults to off; neutral pronouns are supported.
- Certificate issue flow with numbering allocation and immutable identity snapshots.
- Certificate history, void / replacement workflow and PDF preservation.

### PDF and output
- Android PdfDocument-based PDF generation.
- A4, A5 and Legal page-size support in the implementation.
- Selectable text, page continuation and certificate identity details.
- Android Print Framework and user-initiated sharing integration.

> [!WARNING]
> Certificate wording in [CERTIFICATE_TEMPLATES.md](docs/certificates/CERTIFICATE_TEMPLATES.md) is explicitly marked **Proposed — requires practising doctor review**. PDF generation being implemented does not mean the current wording or layout has been clinically approved. Physical-device review remains essential.

## Current development boundary

The current implementation does **not** constitute a completed v1.0 release. The `v0.1.0-dev` GitHub pre-release is a debug build for development evaluation only, not a production installation. The following product areas remain future work or require further verification:

- Practitioner-reviewed and approved final wording for all nine certificate types.
- Physical-device acceptance of every certificate PDF layout and print result.
- Production-ready signature workflows and any cryptographic PDF-signing capability.
- Encrypted portable .certqbackup export / restore and recovery verification.
- QR authenticity / offline verification, including its trust model.
- Optional application lock and biometric security.
- Release signing, release automation, distribution-channel submissions and public release artifacts.

A planned feature is not represented as an implemented feature. Consult the roadmap and decision register for the current approved scope.

## Architecture overview

\`\`\`text
app/
├── core/
│   ├── data/          # Room entities, DAOs, migrations, repositories
│   ├── designsystem/  # Compose components, theme, spacing and motion
│   ├── domain/        # Models, validation, wording and ports
│   ├── di/            # Dependency injection
│   └── pdf/           # PDF generation, print and share
├── feature/
│   ├── onboarding/
│   ├── organization/
│   ├── doctors/
│   ├── patients/
│   ├── certificates/
│   └── main/
└── navigation/        # Application navigation

docs/
├── product/
├── architecture/
├── certificates/
├── decisions/
├── design/
├── engineering/
├── quality-testing/
├── release-distribution/
├── security-privacy/
└── website/
\`\`\`

## Build from source

### Requirements

- Windows, macOS or Linux.
- JDK 17.
- Android SDK with platform 36 and the required Android build tools.
- Git.

The repository includes the Gradle Wrapper. Use it instead of relying on a globally installed Gradle version.

### Windows

\`\`\`powershell
git clone https://github.com/Dr-SuBZeRo/CertQ.git
cd CertQ
.\gradlew.bat assembleDebug --no-daemon --max-workers=1
\`\`\`

Run the local JVM unit-test suite:

\`\`\`powershell
.\gradlew.bat testDebugUnitTest --no-daemon --max-workers=1
\`\`\`

Run Android Lint:

\`\`\`powershell
.\gradlew.bat lintDebug --no-daemon --max-workers=1
\`\`\`

The debug APK is generated at:

\`\`\`text
app/build/outputs/apk/debug/app-debug.apk
\`\`\`

This is a development build, not a production-signed release. Do not distribute it as a finished clinical product.

## Documentation

| Area | Documents |
|---|---|
| Product | [PRD](docs/product/PRD.md) · [Roadmap](docs/product/ROADMAP.md) |
| Architecture | [Architecture](docs/architecture/ARCHITECTURE.md) · [Database schema](docs/architecture/DATABASE_SCHEMA.md) |
| Certificate workflows | [Certificate specifications](docs/certificates/CERTIFICATE_SPECIFICATIONS.md) · [Field matrix](docs/certificates/CERTIFICATE_FIELD_MATRIX.md) · [Validation matrix](docs/certificates/CERTIFICATE_VALIDATION_MATRIX.md) |
| Wording and PDF | [Template specification](docs/certificates/CERTIFICATE_TEMPLATES.md) · [Wording templates](docs/certificates/CERTIFICATE_WORDING_TEMPLATES.md) · [PDF layout](docs/certificates/CERTIFICATE_PDF_LAYOUT_SPECIFICATION.md) |
| Design | [Design system](docs/design/DESIGN_SYSTEM.md) · [Screen specifications](docs/design/SCREEN_SPECIFICATIONS.md) |
| Engineering | [Implementation checklist](docs/engineering/IMPLEMENTATION_CHECKLIST.md) · [Dependency register](docs/engineering/DEPENDENCY_REGISTER.md) · [Toolchain](docs/engineering/TOOLCHAIN_SETUP.md) |
| Quality | [Testing strategy](docs/quality-testing/TESTING.md) |
| Security and privacy | [Security policy](SECURITY.md) · [Privacy commitments](PRIVACY.md) |
| Release | [Distribution strategy](docs/release-distribution/DISTRIBUTION_STRATEGY.md) · [Signing custody](docs/release-distribution/SIGNING_KEY_CUSTODY.md) |
| Website | [Website plan](docs/website/WEBSITE_PLAN.md) · [Website content specification](docs/website/WEBSITE_CONTENT_SPECIFICATION.md) |

## Security and privacy

- Review [PRIVACY.md](PRIVACY.md) for the current privacy commitments.
- Review [SECURITY.md](SECURITY.md) for vulnerability reporting.
- The current Android manifest does not request the INTERNET permission.
- Data export or sharing must be initiated by the user.
- Do not submit real patient data, private keys, signing material or production credentials in GitHub issues.

Security reports should follow the instructions in [SECURITY.md](SECURITY.md).

## Project status and releases

**Current status:** Active development · pre-release · current `main` includes the Certificate Experience and Global Clinical Bento UI updates.

The development/debug pre-release **v0.1.0-dev** is available for evaluation: [GitHub release and APK](https://github.com/Dr-SuBZeRo/CertQ/releases/tag/v0.1.0-dev). The release includes a SHA-256 checksum asset. This is not a production-signed release and must not be used with real patient data. Production signing, clinical wording approval, physical-device PDF acceptance, encrypted portable backup, QR verification and optional app-lock enforcement remain incomplete or subject to further verification.

## Contributing

This is an independently maintained project. Before proposing a change:

1. Read the relevant product and architecture documents.
2. Check the open and approved decisions in docs/decisions/PRODUCT_DECISIONS.md.
3. Keep changes within the documented product scope.
4. Include tests for domain logic, validation and database migrations where applicable.
5. Never include patient information, signing keys or private credentials in commits or issue reports.

See [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).

## License

CertQ is licensed under the [Apache License 2.0](LICENSE).

---

<div align="center">

**CertQ** · Medical Certificates, Made Simple.

Built with care by [SuBZeRo](https://github.com/Dr-SuBZeRo) · [Developer website](https://dr-subzero.github.io/)

</div>

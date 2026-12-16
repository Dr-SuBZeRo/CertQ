# Product Requirements Document (PRD) — CertQ

- **Document Version:** 1.0.0-draft
- **Product Name:** CertQ
- **Tagline:** Medical Certificates, Made Simple.
- **Owner:** SuBZeRo
- **Target Market:** India
- **Proposed Application ID:** `com.certq`
- **License:** Apache License 2.0
- **Status:** Approved Baseline (Planning & Documentation Milestone)

---

## 1. Product Vision & Scope

CertQ is an offline-first Android application for registered medical practitioners to create, issue, sign, print, share, verify, and manage professional medical certificates.

### 1.1 Target Users
- Individual doctors
- Solo practitioners
- Private clinics
- Multi-doctor clinics
- Hospitals
- Authorized administrative staff

### 1.2 Explicit Non-Goals (Out of Scope)
CertQ is strictly a **certificate management application**. It is **NOT**:
- A Hospital Management System (HMS)
- An Electronic Medical Record (EMR) system
- A clinical diagnostic or laboratory system
- A cloud-first SaaS platform

---

## 2. Mandatory Product & Developer Constraints

CertQ **must** adhere to the following non-negotiable constraints:
1. **Completely free** — no paid tiers, no subscriptions, no in-app purchases.
2. **Advertisement-free** — zero ad SDKs or promotional placements.
3. **Privacy-focused & offline-first** — core workflows must function without an Internet connection.
4. **No mandatory accounts** — usable without registration, phone verification, email sign-up, or cloud accounts.
5. **Local-first storage** — all operational data stored locally on the device by default.
6. **Minimal permissions** — free from unnecessary Android permissions.
7. **Zero tracking** — free from analytics, telemetry, crash-tracking, or advertising SDKs.
8. **No unapproved commercial/third-party services** — no SDKs requiring recurring subscriptions or external cloud sync.

---

## 3. Branding & Identity Requirements

- **Product Name:** CertQ
- **Tagline:** Medical Certificates, Made Simple.
- **Official Assets:**
  - Square App Icon: [`assets/branding/icon/icon.png`](../../assets/branding/icon/icon.png)
  - Horizontal Logo: [`assets/branding/logo/logo.png`](../../assets/branding/logo/logo.png)
- **Color Identity:** Preserve the original blue and cyan branding.
- **Splash Screen Attribution:** `by ❤️ SuBZeRo`
- **Prohibited Naming:** Never mention "Q Apps" anywhere inside the CertQ application. Do not introduce alternative branding without explicit developer approval.

---

## 4. Organizational Structure

CertQ uses an **institute-centric organization model**:

```text
Institute / Clinic / Hospital
├── Institute profile
├── Departments (optional)
│     ├── Department A
│     ├── Department B
│     └── Department C
├── Doctors
│     ├── Doctor 1
│     ├── Doctor 2
│     └── Doctor 3
└── Institute branding and configuration
```

### 4.1 Organizational Rules
- Every doctor must belong to an institute.
- One institute can have multiple doctors.
- **Departments are OPTIONAL:**
  - A solo practitioner must be able to operate without creating a department.
  - A clinic may have multiple doctors without departments.
  - Hospitals may create departments and assign doctors to them.
- Support doctor-to-department assignment.
- Allow doctors to be added later (post-onboarding).
- Support multiple institutes.
- Support editing and deleting institutes and doctors.
- **Historical Integrity:** Deletion must preserve the historical identity and integrity of previously issued certificates. Where historical records exist, use controlled archival or deactivation rather than destructive deletion.

---

## 5. Supported Certificate Types (Initial Release — 9 Workflows)

The initial release (v1.0) must support **nine dedicated certificate workflows**. Different certificate types **must not** be combined into one generic form.

1. Medical Leave / Sick Leave Certificate
2. Medical Fitness Certificate
3. Medical Fitness Certificate for Job Joining
4. Medical Leave Extension Certificate
5. General Medical Certificate
6. Hospital Admission Certificate
7. Medical Attendance Certificate
8. Travel Fitness Certificate
9. School/College Medical Certificate

### 5.1 Per-Certificate Requirements
Each of the 9 certificate types must have:
- Dedicated form
- Certificate-specific fields
- Validation rules
- Approved wording configuration
- Dedicated PDF layout
- Signature placement
- Certificate numbering
- Historical record

---

## 6. Functional Requirements

### 6.1 Doctor Management
- Add, view, edit, and delete (archive/deactivate when historical records exist) doctors.
- Assign doctor to an institute and optionally to a department.
- Fields:
  - Doctor name
  - Qualification
  - Specialization
  - Medical council selection (recognized Indian medical registration authorities, with searchable dropdown and custom entry support)
  - Registration number
  - Optional HPR ID (Healthcare Professionals Registry)
  - Optional contact details
  - Individual signature configuration
- Active doctor selection (switching the issuing doctor context).

### 6.2 Institute Management
- Add, view, edit, and delete (archive/deactivate when historical records exist) institutes.
- Fields & configuration:
  - Institute name
  - Full address
  - Contact number
  - Optional HFR ID (Health Facility Registry)
  - Optional CEA registration number (Clinical Establishments Act)
  - Optional email and website
  - Logo upload
  - Automatic institute monogram generation
  - Five predefined letterhead designs
  - Custom header image upload
  - Department management (optional)
  - Doctor associations

### 6.3 Patient Management
- Add, view, edit, delete (with historical certificate protection), and search patients.
- View patient certificate history.
- **Mandatory Patient Fields:**
  - Title (dropdown: `Mr.`, `Mrs.`, `Ms.`, `Miss`, `Master`, `Dr.`, `Prof.`, `Other`; `M/s.` may be supported for organizational records, not treated as an ordinary individual title)
  - Patient name
  - Date of birth or age
  - Primary contact number
  - Identification mark 1
  - Identification mark 2
- **Optional / Certificate-Dependent Fields:** Gender, address, alternate contact details.
- **Privacy Guardrail:** Do not require Aadhaar or unnecessary government identifiers.
- **Historical Protection:** Previously issued certificate records must remain intact when patient deletion is requested.

### 6.4 Certificate Engine
- Nine dedicated certificate workflows.
- Automatic draft saving.
- Certificate-specific validation and date validation.
- Doctor and institute association.
- Unique certificate numbering.
- Extension certificate relationships (linking a Medical Leave Extension Certificate to an original leave certificate).
- Review screen before issue + explicit issue confirmation.
- Immutable issued documents (no silent post-issue editing).
- Replacement and void workflows.

### 6.5 PDF Engine
- **Initial Paper Sizes:** A4, A5, Legal (custom width/height reserved for a future release).
- **Requirements:**
  - Professional PDF design with institution letterhead
  - Selectable text (vector/text rendering, not rasterized images)
  - Unicode font support (for Indian names, symbols, and formatting)
  - Doctor details, patient details, and signature placement
  - Optional QR code
  - System printing support (Android Print Framework)
  - PDF sharing (via Android Share Sheet / `FileProvider`)
  - Historical PDF preservation (re-viewing/re-printing an issued certificate reproduces the exact issued document)

### 6.6 Signature
- **Version 1.0:**
  - Draw signature on canvas
  - Import signature image
  - Manual print-and-sign option
- **Future Releases:**
  - Cryptographic PDF signatures
  - Certificate-based signing
  - Signature integrity verification
- **Integrity Rule:** Never represent a visual signature image as a cryptographic digital signature.

### 6.7 Templates
- **Version 1.0:**
  - Five predefined letterhead designs
  - Logo and custom header upload
  - Automatic institute monogram
  - Built-in certificate templates for all 9 types
  - Editable approved certificate wording
- **Future Releases:**
  - Self-made template designer
  - Drag-and-drop sections
  - Custom positioning and typography
  - Template import/export

### 6.8 Security and Backup
- Local-first data storage.
- Optional application password/PIN.
- Optional biometric lock.
- Encrypted backup requiring a backup password.
- Backup integrity verification.
- Restore from welcome screen (before onboarding setup).
- Successful restore opens directly to the dashboard, bypassing onboarding.
- No cloud account requirement.

### 6.9 Onboarding Flow
Strict sequence:
1. Splash (`by ❤️ SuBZeRo`)
2. Welcome (Get Started or Restore from Backup)
3. Doctor profile
4. Institute profile
5. Signature configuration
6. Certificate numbering
7. Security and backup
8. Review
9. Dashboard

**Onboarding Rules:**
- Optional fields can be skipped.
- Setup progress saves automatically; interrupted setup can resume.
- Multiple doctors can be added later.
- Mandatory doctor and institute details are required before certificate issuance.
- Successful restoration bypasses onboarding and opens the dashboard.

---

## 7. Visual & UX Direction Summary

- **Design Philosophy:** Premium, professionally art-directed healthcare interface. Strictly no generic AI-looking UI, no excessive rounded cards, no random gradients, no emoji-based navigation, no artificial statistics.
- **Color Direction (Proposed Tokens):** Midnight Medical Blue, Clinical Blue, Aqua Cyan, Ice Surface, Graphite, Clinical Green.
- **Bottom Navigation:** Floating island-style pill navigation bar with 5 destinations:
  1. Home
  2. Patients
  3. New Certificate
  4. History
  5. More
- **Loading Indicator:** Custom animated CertQ `Q` indicator for genuinely long operations (PDF generation, backup, restore), respecting reduced-motion accessibility settings.

---

## 8. Open-Source Distribution & Website Scope

- **Distribution Channels:** CertQ is planned for synchronized distribution on **GitHub Releases**, **Google Play Store**, **F-Droid**, **IzzyOnDroid**, **Obtainium**, and the **Official CertQ Website** (`https://dr-subzero.github.io/certq/`).
- **FOSS Compatibility:** Runtime dependencies must remain 100% FOSS and Apache-2.0 compatible (no Google Play Services, no Firebase, no analytics/ads). See [FOSS_COMPLIANCE.md](../release-distribution/FOSS_COMPLIANCE.md) and [DISTRIBUTION_STRATEGY.md](../release-distribution/DISTRIBUTION_STRATEGY.md).
- **Official Product Website:** Static, zero-tracking product page at `https://dr-subzero.github.io/certq/` preserving the existing `https://dr-subzero.github.io/` site. See [WEBSITE_PLAN.md](../website/WEBSITE_PLAN.md).
- **Approved Platform Targets (`OD-001`):** `minSdk = 26` (Android 8.0), `compileSdk = 36` (Android 16), `targetSdk = 36` (Android 16). See [ADR-001-SDK-TARGETS.md](../decisions/ADR-001-SDK-TARGETS.md).

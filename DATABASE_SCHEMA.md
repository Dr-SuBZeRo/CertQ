# Database Schema Outline — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Initial Structure (Entity Model Outlined; Exact Columns & Types `OPEN`)

---

## 1. Design Principles

- **Engine:** Room (SQLite), local-first.
- **Institute-Centric Hierarchy:** Institutes own optional Departments and Doctors.
- **Non-Destructive Archival:** Institutes, Departments, Doctors, and Patients with linked issued certificates use `isArchived` / `isActive` flags instead of destructive deletion.
- **Immutable Certificate Snapshots:** Issued certificates store an immutable snapshot of institute, doctor, patient, wording, and form payload at the moment of issuance so later profile edits never mutate historical certificates.

---

## 2. Planned Core Entities

| Entity | Role | Key Relationships & Rules |
| :--- | :--- | :--- |
| **`InstituteEntity`** | Clinic/Hospital/Practice profile & branding config | Primary org unit. Holds name, address, contact, optional HFR/CEA/email/web, logo/header paths, monogram config, letterhead design ID, `isArchived`. |
| **`DepartmentEntity`** | Optional organizational unit within an institute | `instituteId` (FK -> `InstituteEntity`). Optional; solo practitioners & simple clinics need zero departments. |
| **`DoctorEntity`** | Registered medical practitioner profile | `instituteId` (FK -> `InstituteEntity`, required), `departmentId` (FK -> `DepartmentEntity`, nullable). Holds name, qualification, specialization, council, reg no., optional HPR ID, contact, signature path/mode, `isActive`, `isArchived`. |
| **`PatientEntity`** | Patient demographic & identification record | Holds title (`Mr.`..`Other`, or org `M/s.`), name, DOB/age, primary contact, ID mark 1, ID mark 2, optional gender/address/alt contact, `isArchived`. |
| **`CertificateTemplateEntity`** | Editable approved wording & layout prefs per type | Keyed by certificate type (1..9) and optional institute scope. |
| **`CertificateEntity`** | Draft, Issued, Voided, or Replaced certificate | `certificateNumber` (unique when issued), `type` (1..9), `status` (`DRAFT`, `ISSUED`, `VOID`, `REPLACED`), `parentCertificateId` (for Leave Extensions), `replacedByCertificateId` (for replacements), `instituteId`, `doctorId`, `patientId`, JSON/structured type-specific payload, immutable issued snapshot, preserved PDF path, timestamps. |
| **`NumberingSequenceEntity`** | Certificate numbering counters & prefix rules | Tracks sequence per institute/scope (`OD-004` `OPEN`). |

---

## 3. Open Schema Items (Milestone 1)
- Exact SQLite column types, indices, FTS4/FTS5 search tables for Patients & History, and Room TypeConverters.
- Encryption-at-rest strategy (`SQLCipher` vs. standard Room + encrypted backup).
- Migration testing strategy from v1 onward.

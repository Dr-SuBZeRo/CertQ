# Certificate Rules & Workflows — CertQ

- **Document Version:** 0.2.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review` (9 Types & Immutability `Approved`; Exact Field Schemas, Leave Thresholds & Wording `Requires developer/doctor review`)

---

## 1. Core Certificate Engine Rules

```mermaid
flowchart LR
  Pick["Select 1 of 9 Types"] --> Draft["Dedicated Form<br/>(Auto-Saved Draft)"]
  Draft --> Validate["Certificate & Date<br/>Validation"]
  Validate --> Review["Review Screen &<br/>Explicit Confirmation"]
  Review --> Issued["Issued Certificate<br/>(Immutable Snapshot + PDF)"]
  Issued -->|Correction needed| VoidReplace["Void or Replacement<br/>Workflow"]
  Issued -->|Leave extension| Extend["Medical Leave Extension<br/>(Linked Parent ID)"]
```

1. **Nine Dedicated Workflows (`Approved` — `PD-007`):** Each certificate type has its own dedicated form, validation rules, wording configuration, PDF layout, signature placement, certificate numbering, and historical record. Types must **never** be combined into one generic form.
2. **Automatic Draft Saving (`Implemented` in M3A):** In-progress certificates save automatically as drafts in Room without allocating a certificate number.
3. **Validation (`Requires developer/doctor review`):** Certificate-specific field validation + date validation + mandatory active doctor, institute, and patient verification.
   - *Medical Leave Duration Policy (`Proposed`):* No 30-day hard maximum; when initial leave exceeds 30 calendar days (`> 30`), display a non-blocking review notice requiring explicit doctor acknowledgement (not shown for `<= 30` days).
4. **Review & Explicit Confirmation (`Requires developer/doctor review`):** Every certificate requires a Review step, doctor confirmation declaration, and explicit Issue Confirmation before finalization.
5. **Immutability (`Approved` — `PD-006`):** Once issued, a certificate is immutable. Post-issue edits are prohibited.
6. **Void & Replacement Workflows (`OPEN` — `OD-007`):** Mistakes after issuance are handled via explicit Void or Replacement workflows (preserving the original record, PDF, and audit trail).
7. **Extension Relationships:** A *Medical Leave Extension Certificate* links explicitly to a prior CertQ-issued certificate (`originalCertificateId`) when available, or records an external textual reference (`originalCertificateReference`), without modifying the original certificate. Extension boundary continuity (`same day` vs `+1 day`, overlap/gap wording) remains `Requires developer/doctor review`.

---

## 2. Supported Certificate Types (v1.0)

| # | Certificate Type | Dedicated Scope / Key Relationship | Detailed Specification |
| :--- | :--- | :--- | :--- |
| 1 | **Medical Leave / Sick Leave Certificate** | Recommends rest/leave for a defined date range; no 30-day hard cap (`> 30`-day review notice `Proposed`). | [CERTIFICATE_SPECIFICATIONS.md](CERTIFICATE_SPECIFICATIONS.md#type-1--medical-leave--sick-leave-certificate) |
| 2 | **Medical Fitness Certificate** | Explicit doctor-selected fitness decision (`Fit`, `Fit with Restrictions`, `Temporarily Unfit`, `Unfit`); no default. | [CERTIFICATE_SPECIFICATIONS.md](CERTIFICATE_SPECIFICATIONS.md#type-2--medical-fitness-certificate) |
| 3 | **Medical Fitness Certificate for Job Joining** | Employer, designation, occupational assessment, explicit fitness decision. | [CERTIFICATE_SPECIFICATIONS.md](CERTIFICATE_SPECIFICATIONS.md#type-3--medical-fitness-certificate-for-job-joining) |
| 4 | **Medical Leave Extension Certificate** | Separate certificate linked to original CertQ or external certificate; continuity rule `OPEN`. | [CERTIFICATE_SPECIFICATIONS.md](CERTIFICATE_SPECIFICATIONS.md#type-4--medical-leave-extension-certificate) |
| 5 | **General Medical Certificate** | Structured general medical certification with distinct purpose and clinical findings. | [CERTIFICATE_SPECIFICATIONS.md](CERTIFICATE_SPECIFICATIONS.md#type-5--general-medical-certificate) |
| 6 | **Hospital Admission Certificate** | Inpatient admission date, purpose, optional ward/IPD details; discharge date only when discharged (`admissionStatus` `Proposed`). | [CERTIFICATE_SPECIFICATIONS.md](CERTIFICATE_SPECIFICATIONS.md#type-6--hospital-admission-certificate) |
| 7 | **Medical Attendance Certificate** | Outpatient/clinic attendance on a single date or date range; distinct from admission or leave. | [CERTIFICATE_SPECIFICATIONS.md](CERTIFICATE_SPECIFICATIONS.md#type-7--medical-attendance-certificate) |
| 8 | **Travel Fitness Certificate** | Intended travel date/period, travel mode, assessment, restrictions (`travelDecision` & mode choices `Proposed`). | [CERTIFICATE_SPECIFICATIONS.md](CERTIFICATE_SPECIFICATIONS.md#type-8--travel-fitness-certificate) |
| 9 | **School/College Medical Certificate** | Institution, optional class/course, exam date, optional paired absence dates (`certificateSubPurpose` `Proposed`). | [CERTIFICATE_SPECIFICATIONS.md](CERTIFICATE_SPECIFICATIONS.md#type-9--schoolcollege-medical-certificate) |

---

## 3. Numbering & Wording Configuration

- **Certificate Numbering:** Unique per issued certificate (`OD-004` `OPEN`). Drafts never consume a number.
- **Wording Configuration:** Each of the 9 types provides editable wording templates ([CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md)) awaiting practitioner/developer review. Optional empty fields are omitted cleanly and unresolved placeholders are never printed.

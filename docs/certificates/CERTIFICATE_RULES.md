# Certificate Rules & Workflows — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Initial Structure (9 Types & Lifecycle Rules Approved; Exact Field Schemas `OPEN`)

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

1. **Nine Dedicated Workflows:** Each certificate type has its own dedicated form, validation rules, approved wording configuration, PDF layout, signature placement, certificate numbering, and historical record. Types must **never** be combined into one generic form.
2. **Automatic Draft Saving:** In-progress certificates save automatically as drafts so work is never lost.
3. **Validation:** Certificate-specific field validation + date validation (e.g., end date >= start date, logical examination/admission dates) + mandatory active doctor and institute verification.
4. **Review & Explicit Confirmation:** Every certificate requires a Review step and explicit Issue Confirmation before finalization.
5. **Immutability:** Once issued, a certificate is immutable. Post-issue edits are prohibited.
6. **Void & Replacement Workflows:** Mistakes after issuance are handled via explicit Void or Replacement workflows (preserving the original record and audit trail; exact watermark/audit fields `OPEN` per `OD-007`).
7. **Extension Relationships:** A *Medical Leave Extension Certificate* links explicitly to a prior *Medical Leave / Sick Leave Certificate* (or previous extension).

---

## 2. Supported Certificate Types (v1.0)

| # | Certificate Type | Dedicated Scope / Key Relationship | Detailed Field Matrix |
| :--- | :--- | :--- | :--- |
| 1 | **Medical Leave / Sick Leave Certificate** | Recommends rest/leave for a defined date range due to illness/injury. | `OPEN` (M1) |
| 2 | **Medical Fitness Certificate** | Certifies general medical fitness after examination or recovery. | `OPEN` (M1) |
| 3 | **Medical Fitness Certificate for Job Joining** | Certifies fitness specifically for employment / job joining. | `OPEN` (M1) |
| 4 | **Medical Leave Extension Certificate** | Extends an existing Medical Leave certificate; links to parent certificate ID. | `OPEN` (M1) |
| 5 | **General Medical Certificate** | Structured general medical certification with dedicated clinical/purpose fields. | `OPEN` (M1) |
| 6 | **Hospital Admission Certificate** | Certifies inpatient admission details (admission date, ward/department, status). | `OPEN` (M1) |
| 7 | **Medical Attendance Certificate** | Certifies patient attendance/consultation at clinic/hospital on specific date(s). | `OPEN` (M1) |
| 8 | **Travel Fitness Certificate** | Certifies fitness to travel (mode/dates/precautions). | `OPEN` (M1) |
| 9 | **School/College Medical Certificate** | Certifies medical leave/fitness for students & academic institutions. | `OPEN` (M1) |

---

## 3. Numbering & Wording Configuration

- **Certificate Numbering:** Unique per issued certificate. Default format and annual/per-institute reset policy are `OPEN` (`OD-004`).
- **Wording Configuration:** Each of the 9 types ships with built-in approved wording that practitioners can customize/edit within the Templates section.

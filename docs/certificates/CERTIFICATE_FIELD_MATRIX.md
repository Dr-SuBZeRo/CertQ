# Certificate Field Matrix — CertQ

- **Document Version:** 1.0.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review`
- **Classifications:**
  - `M` = Mandatory
  - `CM` = Conditionally Mandatory
  - `O` = Optional
  - `AC` = Automatically Calculated (never overwrites doctor-entered dates)
  - `SG` = System-Generated at Issuance (not allocated for drafts)

---

## Common Metadata & Issuance Fields (All 9 Types)

| Field | Classification | Purpose / Rationale | M3A Status |
| :--- | :--- | :--- | :--- |
| Certificate ID | `SG` | Internal Room primary key | Implemented |
| Certificate Type | `M` | Discriminator selecting dedicated workflow | Implemented |
| Patient ID & Identity | `M` | Links validated active patient; snapshotted at issuance | Implemented |
| Institute ID & Identity | `M` | Active institute; snapshotted at issuance | Implemented |
| Doctor ID & Identity | `M` | Associated active doctor; snapshotted at issuance | Implemented |
| Department ID & Identity | `O` | Optional per doctor-institute association | Implemented |
| Certificate Number | `SG` | Unique sequential number allocated only at issuance | Deferred to M3B |
| Issue Date & Timestamp | `SG` | Recorded only at explicit issue confirmation | Deferred to M3B |
| Place | `CM` / `O` | City/town printed with Issue Date | Pending M3B review |
| Signature Mode & Asset | `M` (mode) / `O` (asset) | Practitioner visual signature config | Deferred to M3B PDF |

---

## Type 1 — Medical Leave / Sick Leave Certificate

| Field | Class | Purpose | M3A Status |
| :--- | :--- | :--- | :--- |
| `examinationDate` | `M` | Date patient was clinically examined | Implemented |
| `clinicalFindings` | `M` | Doctor-entered clinical findings / medical reason | Implemented |
| `restStartDate` | `M` | First day of recommended medical rest | Implemented |
| `restEndDate` | `M` | Last day of recommended medical rest | Implemented |
| `calculatedRestDays` | `AC` | Inclusive day count (`end - start + 1`) | Implemented |
| `additionalRemarks` | `O` | Follow-up or non-rest clinical notes | Implemented |

## Type 2 — Medical Fitness Certificate

| Field | Class | Purpose | M3A Status |
| :--- | :--- | :--- | :--- |
| `examinationDate` | `M` | Date of clinical fitness examination | Implemented |
| `examinationPurpose` | `M` | Stated purpose for fitness evaluation | Implemented |
| `fitnessAssessment` | `M` | Doctor's clinical assessment narrative | Implemented |
| `fitnessDecision` | `M` | Explicit decision (`Fit`, `Fit with Restrictions`, `Temporarily Unfit`, `Unfit`); no default | Implemented |
| `remarksOrRestrictions` | `CM` | Mandatory if `Fit with Restrictions` or `Temporarily Unfit`; otherwise optional | Optional in M3A (`CM` pending) |

## Type 3 — Medical Fitness Certificate for Job Joining

| Field | Class | Purpose | M3A Status |
| :--- | :--- | :--- | :--- |
| `examinationDate` | `M` | Date of pre-employment medical examination | Implemented |
| `employerName` | `M` | Employer or organisation name | Implemented |
| `designation` | `M` | Role / job title being assessed | Implemented |
| `fitnessAssessment` | `M` | Doctor's occupational fitness assessment | Implemented |
| `fitnessDecision` | `M` | Explicit occupational fitness decision | Implemented |
| `remarksOrRestrictions` | `CM` | Mandatory if restricted or temporarily unfit; otherwise optional | Optional in M3A (`CM` pending) |

## Type 4 — Medical Leave Extension Certificate

| Field | Class | Purpose | M3A Status |
| :--- | :--- | :--- | :--- |
| `originalCertificateId` | `CM` | Internal FK to prior issued certificate when issued in CertQ | Implemented |
| `originalCertificateReference` | `M` | Certificate number/reference of original leave certificate | Implemented |
| `originalLeaveStartDate` | `M` | Original leave start date (preserved visible) | Implemented |
| `originalLeaveEndDate` | `M` | Original leave end date (preserved visible) | Implemented |
| `extensionExaminationDate` | `M` | Date of re-examination for extension | Implemented |
| `extendedLeaveStartDate` | `M` | Start date of extended leave | Implemented |
| `extendedLeaveEndDate` | `M` | End date of extended leave | Implemented |
| `calculatedExtendedDays` | `AC` | Inclusive extended day count | Implemented |
| `extensionReason` | `M` | Clinical reason requiring extension | Implemented |
| `additionalRemarks` | `O` | Additional notes | Implemented |

## Type 5 — General Medical Certificate

| Field | Class | Purpose | M3A Status |
| :--- | :--- | :--- | :--- |
| `examinationDate` | `M` | Date of clinical examination | Implemented |
| `certificatePurpose` | `M` | Stated purpose of certification | Implemented |
| `clinicalFindings` | `M` | Doctor-entered findings / medical information | Implemented |
| `doctorRemarks` | `O` | Practitioner remarks | Implemented |
| `additionalInfo` | `O` | Any supplementary non-diagnostic details | Implemented |

## Type 6 — Hospital Admission Certificate

| Field | Class | Purpose | M3A Status |
| :--- | :--- | :--- | :--- |
| `instituteId` (Hospital) | `M` | Admitting hospital/institute identity | Implemented |
| `admissionDate` | `M` | Date of inpatient admission | Implemented |
| `admissionPurpose` | `M` | Clinical reason/purpose for admission | Implemented |
| `hospitalDetails` | `O` | Ward, unit, bed, or IPD reference | Implemented |
| `dischargeDate` | `O` | Date of discharge (only when discharged) | Implemented |
| `additionalRemarks` | `O` | Additional remarks | Implemented |

## Type 7 — Medical Attendance Certificate

| Field | Class | Purpose | M3A Status |
| :--- | :--- | :--- | :--- |
| `attendanceStartDate` | `M` | Attendance date (or start of range) | Implemented |
| `attendanceEndDate` | `O` | End date when spanning multiple days | Implemented |
| `calculatedAttendanceDays` | `AC` | Inclusive attendance day span | Implemented |
| `attendancePurpose` | `M` | Consultation / attendance purpose | Implemented |
| `attendanceDetails` | `O` | Clinic/OPD attendance notes | Implemented |
| `additionalRemarks` | `O` | Additional remarks | Implemented |

## Type 8 — Travel Fitness Certificate

| Field | Class | Purpose | M3A Status |
| :--- | :--- | :--- | :--- |
| `examinationDate` | `M` | Date of clinical examination | Implemented |
| `travelStartDate` | `M` | Intended travel date (or start of period) | Implemented |
| `travelEndDate` | `O` | End of travel period if multi-day | Implemented |
| `travelMode` | `O` | Specific mode (`Air`, `Rail`, `Road`, `Sea`, `Other`) | Implemented (free text) |
| `fitnessAssessment` | `M` | Clinical assessment for specified travel | Implemented |
| `travelRestrictions` | `O` / `CM` | Precautions/restrictions for travel | Implemented |
| `additionalRemarks` | `O` | Additional remarks | Implemented |

## Type 9 — School/College Medical Certificate

| Field | Class | Purpose | M3A Status |
| :--- | :--- | :--- | :--- |
| `institutionName` | `M` | School or college name | Implemented |
| `classOrCourse` | `O` | Class, grade, or course | Implemented |
| `examinationDate` | `M` | Date of clinical examination | Implemented |
| `absenceStartDate` | `CM` | Start of absence period (mandatory if end date entered) | Implemented |
| `absenceEndDate` | `CM` | End of absence period (mandatory if start date entered) | Implemented |
| `calculatedAbsenceDays` | `AC` | Inclusive absence days | Implemented |
| `medicalAssessment` | `M` | Doctor's assessment for school/college | Implemented |
| `additionalRemarks` | `O` | Additional remarks | Implemented |

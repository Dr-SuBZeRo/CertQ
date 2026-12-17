# Certificate Field Matrix — CertQ

- **Document Version:** 1.1.0-review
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

| Field | Class | Purpose / Fallback Rules | Status |
| :--- | :--- | :--- | :--- |
| Certificate ID | `SG` | Internal Room primary key | `Implemented` |
| Certificate Type | `M` | Discriminator selecting dedicated workflow | `Implemented` |
| Patient ID & Identity Snapshot | `M` | Active patient + Title, Name, DOB/Age, Contact, Marks 1 & 2 | `Implemented` (draft link); Snapshot `Deferred` to M3B |
| Institute ID & Identity Snapshot | `M` | Active institute + Name, Address, Contact, optional HFR/CEA | `Implemented` (draft link); Snapshot `Deferred` to M3B |
| Doctor ID & Identity Snapshot | `M` | Associated active doctor + Name, Qualification, Council, Reg No., optional HPR | `Implemented` (draft link); Snapshot `Deferred` to M3B |
| Department ID & Snapshot | `O` | Optional per doctor-institute association | `Implemented` (draft link); Snapshot `Deferred` to M3B |
| Certificate Number | `SG` | Unique sequential number allocated only at issuance (`OD-004`) | `Deferred` to M3B |
| Issue Date & Timestamp | `SG` | System-recorded only at explicit issue confirmation | `Deferred` to M3B |
| Place | `O` | *Proposed:* Derived from Institute address/city with explicit doctor edit, or omitted cleanly if blank. Never universally mandatory. | `Proposed` |
| Signature Mode & Visual Asset | `M` (mode) / `O` (asset) | `Draw`, `Import Image`, `Manual Print & Sign`, `None`. Image is **not** mandatory for `Manual Print & Sign`. | `Approved` (`PD-010`) |
| Doctor Confirmation Declaration | `M` (at issuance) | Explicit doctor confirmation before issuance | `Requires developer/doctor review` |

---

## Type 1 — Medical Leave / Sick Leave Certificate

| Field | Class | Purpose | Status |
| :--- | :--- | :--- | :--- |
| `examinationDate` | `M` | Date patient was clinically examined | `Implemented` |
| `clinicalFindings` | `M` | Doctor-entered clinical findings / medical reason | `Implemented` |
| `restStartDate` | `M` | First day of recommended medical rest | `Implemented` |
| `restEndDate` | `M` | Last day of recommended medical rest (no 30-day hard cap) | `Implemented` |
| `calculatedRestDays` | `AC` | Inclusive day count (`end - start + 1`) | `Implemented` |
| `over30DaysAcknowledged` | `CM` | Mandatory non-blocking acknowledgement only when `calculatedRestDays > 30` | `Proposed` |
| `additionalRemarks` | `O` | Optional follow-up or clinical notes | `Implemented` |

## Type 2 — Medical Fitness Certificate

| Field | Class | Purpose | Status |
| :--- | :--- | :--- | :--- |
| `examinationDate` | `M` | Date of clinical fitness examination | `Implemented` |
| `examinationPurpose` | `M` | Stated purpose for fitness evaluation | `Implemented` |
| `fitnessAssessment` | `M` | Doctor's clinical assessment narrative (separate from decision) | `Implemented` |
| `fitnessDecision` | `M` | Explicit decision (`Fit`, `Fit with Restrictions`, `Temporarily Unfit`, `Unfit`); no default | `Implemented` |
| `remarksOrRestrictions` | `CM` | Mandatory when `Fit with Restrictions` or `Temporarily Unfit`; otherwise `O` | `Requires developer/doctor review` (`O` in M3A) |

## Type 3 — Medical Fitness Certificate for Job Joining

| Field | Class | Purpose | Status |
| :--- | :--- | :--- | :--- |
| `examinationDate` | `M` | Date of pre-employment medical examination | `Implemented` |
| `employerName` | `M` | Employer or organisation name | `Implemented` |
| `designation` | `M` | Role / job title being assessed | `Implemented` |
| `fitnessAssessment` | `M` | Doctor's occupational fitness assessment | `Implemented` |
| `fitnessDecision` | `M` | Explicit occupational fitness decision; no default | `Implemented` |
| `remarksOrRestrictions` | `CM` | Mandatory when restricted or temporarily unfit; otherwise `O` | `Requires developer/doctor review` (`O` in M3A) |

## Type 4 — Medical Leave Extension Certificate

| Field | Class | Purpose | Status |
| :--- | :--- | :--- | :--- |
| `originalCertificateId` | `CM` | Internal FK to prior CertQ-issued certificate when available | `Implemented` |
| `originalCertificateReference` | `M` | Certificate number/reference (auto-filled from `originalCertificateId` or entered for external certificates) | `Implemented` |
| `originalLeaveStartDate` | `M` | Original leave start date (preserved visible) | `Implemented` |
| `originalLeaveEndDate` | `M` | Original leave end date (preserved visible) | `Implemented` |
| `extensionExaminationDate` | `M` | Date of re-examination for extension | `Implemented` |
| `extendedLeaveStartDate` | `M` | Start date of extended leave (continuity rule `Requires developer/doctor review`) | `Implemented` |
| `extendedLeaveEndDate` | `M` | End date of extended leave | `Implemented` |
| `calculatedExtendedDays` | `AC` | Inclusive extended day count | `Implemented` |
| `extensionReason` | `M` | Clinical reason requiring extension | `Implemented` |
| `additionalRemarks` | `O` | Additional notes | `Implemented` |

## Type 5 — General Medical Certificate

| Field | Class | Purpose | Status |
| :--- | :--- | :--- | :--- |
| `examinationDate` | `M` | Date of clinical examination | `Implemented` |
| `certificatePurpose` | `M` | Stated purpose of certification | `Implemented` |
| `clinicalFindings` | `M` | Doctor-entered findings / medical information | `Implemented` |
| `doctorRemarks` | `O` | Practitioner remarks | `Implemented` |
| `additionalInfo` | `O` | Supplementary non-diagnostic details | `Implemented` |

## Type 6 — Hospital Admission Certificate

| Field | Class | Purpose | Status |
| :--- | :--- | :--- | :--- |
| `instituteId` (Hospital) | `M` | Admitting hospital/institute identity | `Implemented` |
| `admissionDate` | `M` | Date of inpatient admission | `Implemented` |
| `admissionPurpose` | `M` | Clinical reason/purpose for admission | `Implemented` |
| `hospitalDetails` | `O` | Ward, unit, bed, or general hospital details | `Implemented` |
| `admissionStatus` | `CM` | Explicit `Currently Admitted` / `Discharged` status (prevents inferring status from blank discharge date) | `Proposed` |
| `ipdNumber` | `O` | Hospital IPD / inpatient registration number | `Proposed` |
| `dischargeDate` | `CM` | Entered only when discharged (`admissionStatus == Discharged`) | `Implemented` (`O` in M3A) |
| `additionalRemarks` | `O` | Additional remarks | `Implemented` |

## Type 7 — Medical Attendance Certificate

| Field | Class | Purpose | Status |
| :--- | :--- | :--- | :--- |
| `attendanceStartDate` | `M` | Attendance date (or start of range) | `Implemented` |
| `attendanceEndDate` | `O` | End date when spanning multiple days | `Implemented` |
| `calculatedAttendanceDays` | `AC` | Inclusive attendance day span | `Implemented` |
| `attendancePurpose` | `M` | Consultation / attendance purpose | `Implemented` |
| `attendanceDetails` | `O` | Clinic/OPD attendance notes | `Implemented` |
| `additionalRemarks` | `O` | Additional remarks | `Implemented` |

## Type 8 — Travel Fitness Certificate

| Field | Class | Purpose | Status |
| :--- | :--- | :--- | :--- |
| `examinationDate` | `M` | Date of clinical examination | `Implemented` |
| `travelStartDate` | `M` | Intended travel date (or start of period) | `Implemented` |
| `travelEndDate` | `O` | End of travel period if multi-day | `Implemented` |
| `travelMode` | `O` | Structured selector (`Air`, `Rail`, `Road`, `Sea`, `Other`) | `Proposed` (free text in M3A) |
| `fitnessAssessment` | `M` | Clinical assessment for specified travel | `Implemented` |
| `travelDecision` | `M` | Explicit decision (`Fit for specified travel`, `Fit with restrictions`, `Unfit for specified travel`) | `Proposed` |
| `travelRestrictions` | `CM` | Mandatory when `Fit with restrictions`; otherwise `O` | `Implemented` (`O` in M3A) |
| `additionalRemarks` | `O` | Additional remarks | `Implemented` |

## Type 9 — School/College Medical Certificate

| Field | Class | Purpose | Status |
| :--- | :--- | :--- | :--- |
| `institutionName` | `M` | School or college name | `Implemented` |
| `classOrCourse` | `O` | Class, grade, or course | `Implemented` |
| `certificateSubPurpose` | `M` | `Medical absence/leave`, `Fitness to resume classes`, or `Activity/exam medical exemption` | `Proposed` |
| `examinationDate` | `M` | Date of clinical examination | `Implemented` |
| `absenceStartDate` | `CM` | Start of absence period (mandatory if end date entered) | `Implemented` |
| `absenceEndDate` | `CM` | End of absence period (mandatory if start date entered) | `Implemented` |
| `calculatedAbsenceDays` | `AC` | Inclusive absence days | `Implemented` |
| `medicalAssessment` | `M` | Doctor's medical assessment (distinct from school administrative decisions) | `Implemented` |
| `additionalRemarks` | `O` | Additional remarks | `Implemented` |

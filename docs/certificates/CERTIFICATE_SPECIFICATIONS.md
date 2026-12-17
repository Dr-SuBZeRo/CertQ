# Master Certificate Specifications (9 Workflows) — CertQ

- **Document Version:** 1.1.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review` (Authoritative approved baselines are labeled `Approved`; new clinical rules, thresholds, and wording are `Proposed` or `Requires developer/doctor review`)
- **Scope:** Authoritative pre-issuance specification for all nine CertQ v1.0 medical certificate workflows, bridging Milestone 3A (`Implemented` locally) and Milestone 3B (`Deferred` until specification sign-off).

---

## 1. Common Certificate Standards (All 9 Types)

| Standard | Specification | Status |
| :--- | :--- | :--- |
| **Patient Identity** | Title (excluding `M/s.`), Full Name, DOB or Age at Registration (never overwritten), Primary Contact, Identification Mark 1, Identification Mark 2; optional Gender, Address, Alternate Contact. Snapshotted at issuance. | `Approved` (`PD-008`, `PD-009`) |
| **Doctor Identity** | Full Registered Name, Qualification, Specialization (optional), Medical Council / Registration Authority, Registration Number (verbatim), optional ABDM HPR ID (never represented as verified). Snapshotted at issuance. | `Approved` (`PD-005`) |
| **Institute Identity** | Institute / Clinic / Hospital Name, Full Address, Primary Contact, optional Department (when doctor-institute association specifies one), optional HFR ID (never represented as verified), CEA Number, Email, Website. Snapshotted at issuance. | `Approved` (`PD-005`) |
| **Examination Date vs. Issue Date** | **Examination Date** is the clinical date entered by the doctor; **Issue Date** is system-recorded only when the doctor explicitly confirms issuance. Current date must **never** substitute for Examination Date. | `Requires developer/doctor review` |
| **Place** | Optional/derived issuance place (proposed: derived from Institute city/address with explicit doctor edit/override, or omitted cleanly if blank). Not universally mandatory. | `Proposed` |
| **Certificate Number** | Unique sequential number allocated **only** at final issuance (`OD-004` `OPEN`). Drafts must display `Draft — Not Issued` and never consume or fabricate a number. | `Approved` (`CERTIFICATE_RULES.md`) |
| **Signature** | v1.0 visual signature (`Manual Print & Sign`, `Draw Signature`, `Import Signature Image`, or `None`). A signature image is **not** mandatory for `Manual Print & Sign`. Must **never** be represented as a cryptographic digital signature. | `Approved` (`PD-010`) |
| **Optional QR Verification** | Future offline verification QR placeholder (`OD-006` `OPEN`). Disabled/omitted until dedicated implementation. | `Deferred` (`OD-006`) |
| **Doctor Declaration** | Proposed pre-issue confirmation: *"I confirm that I have reviewed the information and clinical details in this certificate, and that the contents accurately reflect my assessment and professional judgement."* Does not claim registration verification or cryptographic signing. | `Requires developer/doctor review` |
| **Correction & Replacement Policy** | Issued certificates are immutable. Post-issue errors require Void or Replacement workflows (`OD-007` `OPEN`), preserving original snapshots and audit trail. | `Approved` (`PD-006`) |
| **Historical Record Preservation** | Issued records snapshot Patient, Doctor, Institute, Department, Wording, and Layout at issuance; subsequent profile edits affect future certificates only. | `Approved` (`PD-006`) |

---

## 2. Medical and Legal Safeguards

CertQ is an offline-first **documentation utility**, not an EMR, hospital management system, or clinical decision-support tool:
- **Doctor Responsibility:** The registered modern-medicine practitioner is solely responsible for clinical examination, assessment, diagnosis/findings, fitness decisions, and final wording.
- **Prohibited Automation:** CertQ must never auto-generate diagnoses, auto-declare a patient fit, infer occupational/travel fitness from demographics, auto-backdate records, or fabricate clinical findings.
- **Non-Verification Notice:** CertQ does not verify medical council registration numbers, HPR IDs, or HFR IDs against external registries.
- **Regulatory Review Note:** Any legal or statutory wording (e.g., employer-specific formats, state clinical establishment rules, medico-legal retention periods) requires practitioner/legal review rather than being assumed as established law.

---

## 3. Medical Leave Duration Policy (`Proposed` — `Requires developer/doctor review`)

1. **Initial Leave Certificate (Type 1):**
   - The doctor enters `examinationDate`, `restStartDate`, and `restEndDate`. CertQ calculates the inclusive number of days (`restEndDate - restStartDate + 1`).
   - CertQ must **not** impose a hard maximum of 30 days, must **not** reject a certificate solely because leave exceeds 30 days, must **not** automatically shorten the leave period, and must **not** automatically generate an extension certificate.
2. **Thirty-Day Review Threshold (`Proposed` workflow rule, not a legal limit):**
   - When the initial leave period is **strictly greater than 30 calendar days** (`> 30` days), display a non-blocking review notice:
     > *"The recommended leave period exceeds 30 days. Please review the clinical justification and any applicable employer or institutional requirements before issuing."*
   - For a period of **30 days or fewer** (`<= 30` days, including exactly 30 days), do **not** display the notice.
   - The doctor must explicitly acknowledge the notice before proceeding; acknowledgement is proposed to be recorded in the issuance audit trail (`Requires developer/doctor review`), does not replace clinical judgement or institutional requirements, and allows the doctor to proceed with the entered duration.
3. **Leave Extension Certificate (Type 4):**
   - Must be a separate certificate linked to the original CertQ-issued certificate (`originalCertificateId`) whenever available, or using a textual reference (`originalCertificateReference`) for certificates originally issued outside CertQ.
   - Preserves original certificate number, original dates, and original PDF; records a new `extensionExaminationDate`, `extensionReason`, and independent `extendedLeaveStartDate` / `extendedLeaveEndDate` with independent day count calculation.
4. **Date Continuity (`Requires developer/doctor review` — Unresolved):**
   - Enforce `extendedLeaveEndDate >= extendedLeaveStartDate` and `originalLeaveEndDate >= originalLeaveStartDate`.
   - Do **not** impose an arbitrary continuity rule between `originalLeaveEndDate` and `extendedLeaveStartDate`. The following remain unresolved for clinical/product review:
     - Whether an extension must begin on `originalLeaveEndDate` or `originalLeaveEndDate + 1` calendar day.
     - Whether overlap is permitted in specific clinical/administrative situations.
     - How wording should describe any overlap or gap.

---

## 4. Detailed Specifications for All Nine Certificate Types

### Type 1 — Medical Leave / Sick Leave Certificate
- **Review Status:** `Requires developer/doctor review` (`Implemented` in M3A draft form; duration policy update pending M3B)
- **A. Purpose & Scope:** Certifies that a patient was examined and requires medical rest/leave for a defined period. Typical recipients: employers, HR, offices, institutions. Must **not** imply fitness to resume duty at the end of leave or permanent disability.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-1--medical-leave--sick-leave-certificate).
- **C. Clinical Information:** Doctor enters clinical findings / medical reason (distinguishing patient-reported history from clinical examination findings where relevant) and optional remarks. Inclusive rest days are automatically calculated.
- **D. Date & Duration Rules:** Mandatory `examinationDate`, `restStartDate`, `restEndDate`; `restEndDate >= restStartDate`. No 30-day hard cap; no `examinationDate - 30 days` restriction. `> 30`-day non-blocking review threshold (`Proposed`).
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#1-medical-leave--sick-leave-certificate).
- **F. Form Layout:** Draft Context -> Clinical & Leave Details (`examinationDate`, `clinicalFindings`, `restStartDate`, `restEndDate`, calculated duration banner, `> 30`-day non-blocking notice when applicable, `additionalRemarks`).
- **G. PDF Layout:** A4 default (A5/Legal compatible); letterhead, patient block + Identification Marks 1 & 2, leave period summary, clinical wording, signature block.

### Type 2 — Medical Fitness Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:** Certifies general medical fitness after clinical examination or recovery. Must **not** pre-select or automatically determine fitness.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-2--medical-fitness-certificate).
- **C. Clinical Information:** `examinationPurpose`, `fitnessAssessment` (separate from decision), explicit `fitnessDecision` (`UNSELECTED` default: `Fit`, `Fit with Restrictions`, `Temporarily Unfit`, `Unfit`), and `remarksOrRestrictions` (conditionally mandatory when `Fit with Restrictions` or `Temporarily Unfit`).
- **D. Date & Duration Rules:** Mandatory `examinationDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#2-medical-fitness-certificate).
- **F. Form Layout:** Draft Context -> Fitness Assessment (`examinationDate`, `examinationPurpose`, `fitnessAssessment`, `fitnessDecision` dropdown, `remarksOrRestrictions`).
- **G. PDF Layout:** Letterhead, patient block + Marks 1 & 2, explicit Fitness Decision callout, assessment & restrictions, signature block.

### Type 3 — Medical Fitness Certificate for Job Joining
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:** Certifies medical fitness for joining a specific employment role/designation. Must **not** infer occupational fitness from demographics or imply CertQ applies employer medical standards automatically.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-3--medical-fitness-certificate-for-job-joining).
- **C. Clinical Information:** Mandatory `employerName`, `designation`, `fitnessAssessment` (occupational assessment separate from general fitness), explicit `fitnessDecision` (`UNSELECTED` default), and `remarksOrRestrictions` (conditionally mandatory when restricted/temporarily unfit).
- **D. Date & Duration Rules:** Mandatory `examinationDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#3-medical-fitness-certificate-for-job-joining).
- **F. Form Layout:** Draft Context -> Employment Fitness Details (`examinationDate`, `employerName`, `designation`, `fitnessAssessment`, `fitnessDecision` dropdown, `remarksOrRestrictions`).
- **G. PDF Layout:** Letterhead, patient block + Marks 1 & 2, Employer/Designation sub-block, explicit Fitness Decision, restrictions, signature block.

### Type 4 — Medical Leave Extension Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:** Extends an existing Medical Leave certificate (internal CertQ `originalCertificateId` or external `originalCertificateReference`) without altering the original certificate, dates, or PDF.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-4--medical-leave-extension-certificate).
- **C. Clinical Information:** Original reference, original leave dates, `extensionExaminationDate`, `extendedLeaveStartDate`, `extendedLeaveEndDate`, calculated extension days, `extensionReason`, `additionalRemarks`.
- **D. Date & Duration Rules:** `originalLeaveEndDate >= originalLeaveStartDate`, `extendedLeaveEndDate >= extendedLeaveStartDate`. Date-continuity boundary (`originalLeaveEndDate` vs `+1 day`, overlap/gap wording) remains `Requires developer/doctor review`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#4-medical-leave-extension-certificate).
- **F. Form Layout:** Draft Context -> Original Certificate & Extension (issued certificate picker + external reference field, original dates, extension exam date, extended dates, calculated days, reason, remarks).
- **G. PDF Layout:** Letterhead, continuation reference header, original vs. extended date summary, reason, signature block.

### Type 5 — General Medical Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:** Structured general medical certification. Keeps `certificatePurpose` and `clinicalFindings` distinct; avoids implied diagnoses or unapproved statutory claims; wording remains editable.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-5--general-medical-certificate).
- **C. Clinical Information:** `certificatePurpose`, `clinicalFindings`, optional `doctorRemarks` and `additionalInfo`.
- **D. Date & Duration Rules:** Mandatory `examinationDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#5-general-medical-certificate).
- **F. Form Layout:** Draft Context -> General Medical Details (`examinationDate`, `certificatePurpose`, `clinicalFindings`, `doctorRemarks`, `additionalInfo`).
- **G. PDF Layout:** Letterhead, patient block + Marks 1 & 2, Purpose line, editable clinical narrative, signature block.

### Type 6 — Hospital Admission Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:** Certifies inpatient admission at the issuing hospital/institute. Does **not** replace a hospital discharge summary/EMR, and a blank `dischargeDate` must **not** imply confirmed current admission without explicit `admissionStatus` (`Proposed`) or doctor confirmation.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-6--hospital-admission-certificate).
- **C. Clinical Information:** `admissionDate`, `admissionPurpose`, optional `hospitalDetails` (ward/unit/IPD ref). Proposed fields requiring review: `admissionStatus` (`Currently Admitted` / `Discharged`) and optional `ipdNumber`. `dischargeDate` entered only when discharged.
- **D. Date & Duration Rules:** Mandatory `admissionDate`; if `dischargeDate` entered, `dischargeDate >= admissionDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#6-hospital-admission-certificate).
- **F. Form Layout:** Draft Context -> Hospital Admission Details (read-only institute, `admissionDate`, `admissionPurpose`, `hospitalDetails`, proposed `admissionStatus`/`ipdNumber`, `dischargeDate`, `additionalRemarks`).
- **G. PDF Layout:** Letterhead, patient block, admission/status/discharge summary, purpose & ward details, signature block.

### Type 7 — Medical Attendance Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:** Certifies clinic/hospital attendance for consultation/examination on a single date or date range. Distinct from inpatient admission; must **not** imply bed rest or leave unless separately certified.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-7--medical-attendance-certificate).
- **C. Clinical Information:** `attendanceStartDate`, optional `attendanceEndDate` (blank = single day), calculated attendance span, `attendancePurpose`, `attendanceDetails`, `additionalRemarks`.
- **D. Date & Duration Rules:** Mandatory `attendanceStartDate`; if `attendanceEndDate` entered, `attendanceEndDate >= attendanceStartDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#7-medical-attendance-certificate).
- **F. Form Layout:** Draft Context -> Attendance Details (`attendanceStartDate`, `attendanceEndDate`, calculated span banner, `attendancePurpose`, `attendanceDetails`, `additionalRemarks`).
- **G. PDF Layout:** Letterhead, patient block, attendance date/range highlight, purpose & details, signature block.

### Type 8 — Travel Fitness Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:** Certifies medical fitness for a specific intended travel date/period and mode. Must **not** imply universal or indefinite travel fitness.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-8--travel-fitness-certificate).
- **C. Clinical Information:** Keeps `examinationDate`, `travelStartDate`/`travelEndDate`, `travelMode`, `fitnessAssessment`, and `travelRestrictions` distinct. Proposes (`Requires developer/doctor review`): structured `travelDecision` (`Fit for specified travel`, `Fit with restrictions`, `Unfit for specified travel`) and structured `travelMode` (`Air`, `Rail`, `Road`, `Sea`, `Other`).
- **D. Date & Duration Rules:** Mandatory `examinationDate` and `travelStartDate`; if `travelEndDate` entered, `travelEndDate >= travelStartDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#8-travel-fitness-certificate).
- **F. Form Layout:** Draft Context -> Travel Fitness Details (`examinationDate`, `travelStartDate`, `travelEndDate`, `travelMode`, `fitnessAssessment`, proposed `travelDecision`, `travelRestrictions`, `additionalRemarks`).
- **G. PDF Layout:** Letterhead, patient block + Marks 1 & 2, travel dates & mode block, explicit travel decision & restrictions, signature block.

### Type 9 — School/College Medical Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:** Certifies medical examination, medical absence/leave, or fitness to resume classes for a student. Keeps medical assessment separate from administrative academic/attendance policy (which belongs to the institution).
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-9--schoolcollege-medical-certificate).
- **C. Clinical Information:** `institutionName`, optional `classOrCourse`, `examinationDate`, optional absence period (both dates required if either entered), `medicalAssessment`, `additionalRemarks`. Proposes (`Requires developer/doctor review`): `certificateSubPurpose` (`Medical absence/leave`, `Fitness to resume classes`, `Activity or examination-related medical exemption`).
- **D. Date & Duration Rules:** Mandatory `examinationDate`; if either `absenceStartDate` or `absenceEndDate` is entered, both are required and `absenceEndDate >= absenceStartDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#9-schoolcollege-medical-certificate).
- **F. Form Layout:** Draft Context -> School / College Details (`institutionName`, `classOrCourse`, proposed `certificateSubPurpose`, `examinationDate`, `absenceStartDate`, `absenceEndDate`, calculated absence banner, `medicalAssessment`, `additionalRemarks`).
- **G. PDF Layout:** Letterhead, student/patient block + Marks 1 & 2, institution/class header, assessment & optional absence period, signature block.

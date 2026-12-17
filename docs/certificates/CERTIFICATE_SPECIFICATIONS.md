# Master Certificate Specifications (9 Workflows) — CertQ

- **Document Version:** 1.0.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review` (No new clinical wording or policy is marked `Approved` until explicit sign-off)
- **Scope:** Authoritative pre-issuance specification for all nine CertQ v1.0 medical certificate workflows, bridging Milestone 3A (Draft Foundation) and Milestone 3B (Issuance Engine).

---

## 1. Common Certificate Standards (All 9 Types)

| Standard | Specification | Status |
| :--- | :--- | :--- |
| **Patient Identity** | Title (excluding `M/s.`), Full Name, DOB or Age at Registration (never overwritten), Primary Contact, Identification Mark 1, Identification Mark 2; optional Gender, Address, Alternate Contact. | `Approved` (`PD-008`, `PD-009`) |
| **Doctor Identity** | Full Registered Name, Qualification, Specialization (optional), Medical Council / Registration Authority, Registration Number (verbatim), optional ABDM HPR ID. | `Approved` (`PD-005`) |
| **Institute Identity** | Institute / Clinic / Hospital Name, Full Address, Primary Contact, optional Department (when doctor-institute association specifies one), optional HFR ID, CEA Number, Email, Website. | `Approved` (`PD-005`) |
| **Examination Date vs. Issue Date** | **Examination Date** is the clinical date entered by the doctor; **Issue Date** is system-recorded when the doctor explicitly confirms issuance. Current date must **never** substitute for Examination Date. | `Requires developer/doctor review` |
| **Place** | Derived from Institute city/address or explicit short Place field (`OPEN` for M3B) printed beside Issue Date. | `Requires developer/doctor review` |
| **Certificate Number** | Unique sequential number allocated **only** at final issuance (`OD-004`). Drafts must display `Draft — Not Issued` and never consume or fabricate a number. | `Approved` (`CERTIFICATE_RULES.md`) |
| **Signature** | v1.0 visual signature (`Manual Print & Sign`, `Draw Signature`, `Import Signature Image`, or `None`). Must **never** be represented as a cryptographic digital signature. | `Approved` (`PD-010`) |
| **Optional QR Verification** | Future offline verification QR placeholder (`OD-006`). Disabled/omitted until M3B/PDF milestone. | `Deferred` (`OD-006`) |
| **Clinical Declarations** | Doctor confirms that clinical examination, assessment, and wording are accurate and issued in good faith. | `Requires developer/doctor review` |
| **Correction & Replacement Policy** | Issued certificates are immutable. Post-issue errors require Void or Replacement workflows (`OD-007`), preserving original snapshots and audit trail. | `Approved` (`PD-006`) |
| **Historical Record Preservation** | Issued records snapshot Patient, Doctor, Institute, Department, Wording, and Layout at issuance; subsequent profile edits affect future certificates only. | `Approved` (`PD-006`) |

---

## 2. Medical and Legal Safeguards

CertQ is an offline-first **documentation utility**, not an EMR, hospital management system, or clinical decision-support tool:
- **Doctor Responsibility:** The registered modern-medicine practitioner is solely responsible for clinical examination, assessment, diagnosis/findings, fitness decisions, and final wording.
- **Prohibited Automation:** CertQ must never auto-generate diagnoses, auto-declare a patient fit, infer occupational/travel fitness from demographics, auto-backdate records, or fabricate clinical findings.
- **Non-Verification Notice:** CertQ does not verify medical council registration numbers or HPR/HFR IDs against external registries.
- **Regulatory Review Note:** Any legal or statutory wording (e.g., Form 1A/employer-specific formats, state clinical establishment rules, medico-legal retention periods) requires practitioner/legal review before treating as established law.

---

## 3. Detailed Specifications for All Nine Certificate Types

### Type 1 — Medical Leave / Sick Leave Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:**
  - *Intended use:* Certifies that a patient was examined and requires medical rest/leave from work or duties for a defined period.
  - *Typical recipient:* Employers, HR departments, government offices, institutions.
  - *Establishes:* Clinical examination date, medical reason/findings as entered by the doctor, and recommended rest start/end dates.
  - *Must not claim:* Automatic fitness to resume duty at the end of leave (unless separately assessed), or permanent disability.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-1--medical-leave--sick-leave-certificate).
- **C. Clinical Information:** Doctor enters clinical findings / medical reason (distinguishing patient-reported history from objective examination findings where desired) and optional additional remarks. Total rest days is automatically calculated (`restEndDate - restStartDate + 1`) and clearly labeled as calculated.
- **D. Date & Duration Rules:** Mandatory `examinationDate`, `restStartDate`, `restEndDate`; `restEndDate >= restStartDate`. See [CERTIFICATE_VALIDATION_MATRIX.md](CERTIFICATE_VALIDATION_MATRIX.md).
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#1-medical-leave--sick-leave-certificate).
- **F. Form Layout:** Section 1: Draft Context (read-only); Section 2: Clinical & Leave Details (`examinationDate` DatePicker, `clinicalFindings` multiline, `restStartDate` DatePicker, `restEndDate` DatePicker, calculated duration banner, `additionalRemarks` multiline).
- **G. PDF Layout:** A4 default (A5/Legal compatible); standard letterhead, patient block with Identification Marks 1 & 2, leave period summary box, clinical wording body, doctor signature block.

---

### Type 2 — Medical Fitness Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:**
  - *Intended use:* Certifies a patient's general medical fitness following clinical examination or recovery from illness.
  - *Typical recipient:* General institutions, sports/activity organizers, licensing/administrative bodies, employers (non-joining general fitness).
  - *Establishes:* Explicit fitness decision (`Fit`, `Fit with Restrictions`, `Temporarily Unfit`, `Unfit`) and clinical assessment as of `examinationDate`.
  - *Must not claim:* Pre-selected or automatic fitness without explicit doctor selection.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-2--medical-fitness-certificate).
- **C. Clinical Information:** Doctor enters `examinationPurpose`, `fitnessAssessment`, selects `fitnessDecision` (mandatory explicit choice, defaults to `UNSELECTED`), and `remarksOrRestrictions` (conditionally mandatory when `FIT_WITH_RESTRICTIONS` or `TEMPORARILY_UNFIT`).
- **D. Date & Duration Rules:** Mandatory `examinationDate`; no inferred validity end date unless entered in remarks.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#2-medical-fitness-certificate).
- **F. Form Layout:** Section 1: Draft Context; Section 2: Fitness Assessment (`examinationDate` DatePicker, `examinationPurpose`, `fitnessAssessment` multiline, `fitnessDecision` ExposedDropdownMenu, `remarksOrRestrictions` multiline).
- **G. PDF Layout:** Standard letterhead, patient block with Identification Marks 1 & 2, highlighted Fitness Decision line, assessment & restrictions body, signature block.

---

### Type 3 — Medical Fitness Certificate for Job Joining
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:**
  - *Intended use:* Certifies medical fitness of a candidate for joining a specific employment role/designation.
  - *Typical recipient:* Prospective employers, public/private HR departments.
  - *Establishes:* Employer name, designation/job role, examination date, explicit occupational fitness decision, and any job-specific restrictions.
  - *Must not claim:* Occupational fitness inferred from age, gender, or general appearance.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-3--medical-fitness-certificate-for-job-joining).
- **C. Clinical Information:** `employerName`, `designation`, `fitnessAssessment`, explicit `fitnessDecision` dropdown, and `remarksOrRestrictions` (conditionally mandatory for restricted/unfit decisions).
- **D. Date & Duration Rules:** Mandatory `examinationDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#3-medical-fitness-certificate-for-job-joining).
- **F. Form Layout:** Section 1: Draft Context; Section 2: Employment Fitness Details (`examinationDate`, `employerName`, `designation`, `fitnessAssessment`, `fitnessDecision`, `remarksOrRestrictions`).
- **G. PDF Layout:** Standard letterhead, patient block + Identification Marks 1 & 2, Employer/Designation sub-block, explicit Fitness Decision, restrictions, signature block.

---

### Type 4 — Medical Leave Extension Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:**
  - *Intended use:* Extends an existing Medical Leave / Sick Leave Certificate when continued rest is clinically indicated.
  - *Typical recipient:* Employers, HR departments, institutions holding the original leave certificate.
  - *Establishes:* Explicit link to original certificate (internal `originalCertificateId` when available, or text reference for prior/external certificates), original leave dates, new examination date, extended leave dates, and clinical reason for extension.
  - *Must not claim:* Must never be treated as an unrelated new leave certificate or overwrite the original certificate's dates/number.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-4--medical-leave-extension-certificate).
- **C. Clinical Information:** Original reference, original leave dates, extension examination date, extended leave dates, calculated extension days, `extensionReason`, `additionalRemarks`.
- **D. Date & Duration Rules:** `originalLeaveEndDate >= originalLeaveStartDate`, `extendedLeaveEndDate >= extendedLeaveStartDate`, `extendedLeaveStartDate >= originalLeaveEndDate` (exact boundary overlap vs `+1 day` continuity `OPEN` for doctor review).
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#4-medical-leave-extension-certificate).
- **F. Form Layout:** Section 1: Draft Context; Section 2: Original Certificate & Extension (issued certificate dropdown if available + reference text field, original dates, extension exam date, extended dates, calculated extension days, reason, remarks).
- **G. PDF Layout:** Standard letterhead, explicit "In continuation of Certificate No. ..." reference header, original vs. extended leave comparison table, reason, signature block.

---

### Type 5 — General Medical Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:**
  - *Intended use:* Structured general-purpose medical certification for clinical statements not covered by leave, fitness, admission, attendance, travel, or school/college types.
  - *Typical recipient:* Authorities, insurers, administrative offices, or individuals.
  - *Establishes:* Examination date, stated purpose, doctor-entered clinical findings/information, and remarks.
  - *Must not claim:* Automatic diagnosis generation or unstated legal/statutory status.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-5--general-medical-certificate).
- **C. Clinical Information:** `certificatePurpose`, `clinicalFindings`, optional `doctorRemarks` and `additionalInfo`.
- **D. Date & Duration Rules:** Mandatory `examinationDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#5-general-medical-certificate).
- **F. Form Layout:** Section 1: Draft Context; Section 2: General Medical Details (`examinationDate`, `certificatePurpose`, `clinicalFindings`, `doctorRemarks`, `additionalInfo`).
- **G. PDF Layout:** Standard letterhead, patient block + Identification Marks 1 & 2, Purpose line, structured clinical narrative, signature block.

---

### Type 6 — Hospital Admission Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:**
  - *Intended use:* Certifies that a patient was/is admitted as an inpatient at the issuing hospital/institute.
  - *Typical recipient:* Employers, insurers, family/administrative authorities.
  - *Establishes:* Admitting hospital/institute identity (from active institute), `admissionDate`, `admissionPurpose`, `hospitalDetails` (ward/unit/IPD ref), and optional `dischargeDate` (only when discharged).
  - *Must not claim:* Discharge status when `dischargeDate` is blank; never replaces a full hospital discharge summary/EMR.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-6--hospital-admission-certificate).
- **C. Clinical Information:** `admissionPurpose`, `hospitalDetails` (ward/unit/IPD number), optional `dischargeDate`, optional `additionalRemarks`. Admission status (`Currently Admitted` vs `Discharged`) proposed for M3B enhancement (`Requires developer/doctor review`).
- **D. Date & Duration Rules:** Mandatory `admissionDate`; if `dischargeDate` is provided, `dischargeDate >= admissionDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#6-hospital-admission-certificate).
- **F. Form Layout:** Section 1: Draft Context; Section 2: Hospital Admission Details (read-only admitting institute panel, `admissionDate`, `admissionPurpose`, `hospitalDetails`, `dischargeDate`, `additionalRemarks`).
- **G. PDF Layout:** Standard letterhead, patient block, admission/discharge dates summary, purpose & ward details, signature block.

---

### Type 7 — Medical Attendance Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:**
  - *Intended use:* Certifies that a patient attended the clinic/hospital for medical consultation, examination, or outpatient treatment on a specific date or date range.
  - *Typical recipient:* Employers, courts/offices, schools, administrative bodies.
  - *Establishes:* Attendance date (single day) or attendance date range, purpose of attendance, and attendance details.
  - *Must not claim:* Inpatient admission or recommended bed rest unless separately certified.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-7--medical-attendance-certificate).
- **C. Clinical Information:** `attendanceStartDate`, optional `attendanceEndDate` (blank = single day), calculated attendance span, `attendancePurpose`, `attendanceDetails`, `additionalRemarks`.
- **D. Date & Duration Rules:** Mandatory `attendanceStartDate`; if `attendanceEndDate` is provided, `attendanceEndDate >= attendanceStartDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#7-medical-attendance-certificate).
- **F. Form Layout:** Section 1: Draft Context; Section 2: Attendance Details (`attendanceStartDate`, `attendanceEndDate`, calculated span panel, `attendancePurpose`, `attendanceDetails`, `additionalRemarks`).
- **G. PDF Layout:** Standard letterhead, patient block, attendance date/range highlight, purpose & details, signature block.

---

### Type 8 — Travel Fitness Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:**
  - *Intended use:* Certifies a patient's medical fitness for a specific intended travel date/period and travel mode (when specified).
  - *Typical recipient:* Airlines, railways, travel operators, tour organizers, immigration/travel authorities.
  - *Establishes:* Examination date, intended travel date/period, travel mode (optional), explicit clinical fitness assessment, and travel-specific restrictions/precautions.
  - *Must not claim:* Universal fitness for all modes of travel or indefinite future travel.
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-8--travel-fitness-certificate).
- **C. Clinical Information:** `travelStartDate`, optional `travelEndDate`, optional `travelMode`, `fitnessAssessment`, `travelRestrictions`, `additionalRemarks`. Explicit travel fitness decision dropdown proposed for M3B (`Requires developer/doctor review`).
- **D. Date & Duration Rules:** Mandatory `examinationDate` and `travelStartDate`; if `travelEndDate` is provided, `travelEndDate >= travelStartDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#8-travel-fitness-certificate).
- **F. Form Layout:** Section 1: Draft Context; Section 2: Travel Fitness Details (`examinationDate`, `travelStartDate`, `travelEndDate`, `travelMode`, `fitnessAssessment`, `travelRestrictions`, `additionalRemarks`).
- **G. PDF Layout:** Standard letterhead, patient block + Identification Marks 1 & 2, travel dates & mode block, assessment & restrictions, signature block.

---

### Type 9 — School/College Medical Certificate
- **Review Status:** `Requires developer/doctor review`
- **A. Purpose & Scope:**
  - *Intended use:* Certifies medical examination, medical absence/leave, or fitness to resume classes for a student.
  - *Typical recipient:* Schools, colleges, universities, examination boards.
  - *Establishes:* School/college name, optional class/course, examination date, optional absence/leave period, and doctor's medical assessment.
  - *Must not claim:* Academic exemption decisions (which belong to the educational institution).
- **B. Required Information:** See [CERTIFICATE_FIELD_MATRIX.md](CERTIFICATE_FIELD_MATRIX.md#type-9--schoolcollege-medical-certificate).
- **C. Clinical Information:** `institutionName`, optional `classOrCourse`, `examinationDate`, optional `absenceStartDate` & `absenceEndDate`, `medicalAssessment`, `additionalRemarks`. Certificate sub-purpose (`Absence/Leave`, `Fitness to Resume`, `Activity Exemption`) proposed for M3B review.
- **D. Date & Duration Rules:** Mandatory `examinationDate`; if either `absenceStartDate` or `absenceEndDate` is entered, both are required and `absenceEndDate >= absenceStartDate`.
- **E. Certificate Wording:** See [CERTIFICATE_WORDING_TEMPLATES.md](CERTIFICATE_WORDING_TEMPLATES.md#9-schoolcollege-medical-certificate).
- **F. Form Layout:** Section 1: Draft Context; Section 2: School / College Certificate Details (`institutionName`, `classOrCourse`, `examinationDate`, `absenceStartDate`, `absenceEndDate`, calculated absence panel, `medicalAssessment`, `additionalRemarks`).
- **G. PDF Layout:** Standard letterhead, student/patient block + Identification Marks 1 & 2, school/class header, assessment & absence period, signature block.

---

## 4. Milestone 3A vs. Final Specification Gap Summary

| Area | Current Milestone 3A State | Gap / Action for M3B Review | Status |
| :--- | :--- | :--- | :--- |
| **Common Metadata** | Patient, Doctor, Institute, Department, Exam Date captured. | Add explicit **Place** field (or derive from Institute) and **Doctor Declaration** confirmation at issuance; show **Identification Marks 1 & 2** and **DOB/Age** on Review screen. | `Requires developer/doctor review` |
| **Fitness & Job Joining (Types 2 & 3)** | `remarksOrRestrictions` is always optional. | Make `remarksOrRestrictions` **conditionally mandatory** when `fitnessDecision` is `FIT_WITH_RESTRICTIONS` or `TEMPORARILY_UNFIT`. | `Requires developer/doctor review` |
| **Leave Extension (Type 4)** | Allows `extendedLeaveStartDate >= originalLeaveEndDate`. | Confirm whether `extendedLeaveStartDate` should allow overlap with `originalLeaveEndDate` or require `originalLeaveEndDate + 1 day` (or show warning). | `Requires developer/doctor review` |
| **Hospital Admission (Type 6)** | `hospitalDetails` is a single optional text field. | Confirm whether to add structured `admissionStatus` (`Admitted` / `Discharged`) and optional `ipdNumber`. | `Requires developer/doctor review` |
| **Travel Fitness (Type 8)** | Uses `fitnessAssessment` text + free-text `travelMode`; no explicit `FitnessDecision` dropdown. | Add explicit travel fitness decision (`Fit for specified travel`, `Fit with restrictions`, `Unfit`) and structured travel mode selector (`Air`, `Rail`, `Road`, `Sea`, `Other`). | `Requires developer/doctor review` |
| **School/College (Type 9)** | Single `medicalAssessment` field. | Confirm whether to add explicit sub-purpose (`Medical Leave`, `Fitness to Resume`, `Exam/PT Exemption`) and optional student roll/ID. | `Requires developer/doctor review` |

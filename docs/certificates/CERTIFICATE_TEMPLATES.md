# CertQ — Certificate Templates & Clinical Wording Specification

> **Clinical Review Status:** `Proposed — requires practising doctor review`  
> **Milestone:** 3C — Versioned Certificate Template Engine & Clinical Wording Reconstruction  
> **Scope:** Authoritative wording, field mapping, conditional clauses, privacy controls, and versioning rules for all nine CertQ medical certificate types.

---

## 1. Template Versioning Policy

1. Every certificate template has a stable `templateId` (e.g., `certq_medical_leave_v1`) and an explicit integer `templateVersion` (starting at `1`).
2. Issued certificates store `templateId`, `templateVersion`, `includeDiagnosis`, `doctorReviewConfirmed`, and the final approved `wordingText` (plus structured `keyFacts` in `configSnapshotJson`) permanently in the `certificates` table.
3. **Immutable History Rule:** Historical issued, voided, and replaced certificates **never** re-render their wording from newer template versions. Opening, previewing, printing, or sharing a historical certificate always reproduces its stored `wordingText` and identity snapshots.
4. Any future material change to a template's wording increments `templateVersion` while preserving previous versions' stored snapshots.

---

## 2. Universal Writing & Formatting Rules

All nine templates must satisfy these deterministic rules:

1. **Opening Phrase:** Every certificate body opens with `"This is to certify that"`.
2. **Voice & Clarity:** Active voice; sentences kept concise (`<= 25` words where practical). Doctor identity belongs in the institute letterhead and signature block, not repeated inside every paragraph.
3. **Banned Words / Phrases:** Output must never contain:
   - `hereby`
   - `undersigned`
   - `aforementioned`
   - `restoration of health`
   - `the specified period`
   - `day(s)`
4. **Long-Form Date Formatting:** All dates render in `dd MMMM yyyy` format (e.g., `12 December 2026`).
5. **Number-to-Words Duration Formatting (`1–99`):**
   - Single day: `1 (one) day`
   - Multiple days: `3 (three) days`, `16 (sixteen) days`, `36 (thirty-six) days`
   - Inclusive date ranges append `, both days inclusive` (or `both days inclusive`).
   - Durations `>= 100` use numeric formatting with proper singular/plural (`100 days`).
6. **No Empty Labels or Placeholders:** Optional fields that are blank (such as `addressee`, `additionalRemarks`, `wardOrDepartment`, `gestationWeeks`, etc.) are omitted cleanly without printing empty labels, brackets, or `N/A`.
7. **No Duplicated Clinical Data:** Patient details appear once in the patient identification block (name, age/DOB, gender when present, identification marks). Clinical wording does not repeat full patient address/contact or duplicate key-facts tables inside the prose.

---

## 3. Pronoun & Addressee Rules

### 3.1 Pronoun Selection (`PronounChoice`)
- **`NEUTRAL` (Default):** Uses `"the patient"` / `"the patient's"`. Never infers pronouns from absent, unspecified, or ambiguous gender.
- **`HE_HIM`:** Uses `he` / `him` / `his` (capitalized when starting a sentence).
- **`SHE_HER`:** Uses `she` / `her` / `hers` (capitalized when starting a sentence).
- **`THEY_THEM`:** Uses `they` / `them` / `their` (capitalized when starting a sentence).

### 3.2 Addressee (`addressee`)
- Optional recipient line rendered above the salutation/opening (e.g., `"To Whom It May Concern"`, `"The Principal, ABC School"`, `"The HR Manager, XYZ Ltd."`).
- If blank, omitted or defaulted cleanly according to PDF layout without empty placeholders.

---

## 4. Diagnosis Disclosure Behaviour (`includeDiagnosis`)

- **Default:** `includeDiagnosis = false` on all certificate types.
- **When `includeDiagnosis = false` (Privacy-Preserving Default):**
  - Specific diagnosis or clinical findings are **not** disclosed in the certificate wording.
  - Templates use neutral medical phrasing such as `"on medical grounds"` or `"for a medical condition requiring rest and treatment"`.
- **When `includeDiagnosis = true`:**
  - The doctor must enter the relevant clinical findings / medical reason and explicitly review and confirm disclosure in the final review screen before issuance.

---

## 5. Nine Certificate Templates

### Type 1 — Medical Leave / Sick Leave Certificate
- **Template ID:** `certq_medical_leave_v1` (`version = 1`)
- **PDF Title:** `MEDICAL CERTIFICATE FOR LEAVE`
- **Key Fields:**
  - `examinationDate` (Mandatory)
  - `basis` (`EXAMINATION_ON_DATE` | `UNDER_TREATMENT_SINCE`, Mandatory)
  - `treatmentStartDate` (Conditionally mandatory when `basis == UNDER_TREATMENT_SINCE`)
  - `restStartDate`, `restEndDate` (Mandatory; inclusive days calculated automatically)
  - `includeDiagnosis` (Boolean, default `false`)
  - `clinicalFindings` (Mandatory when `includeDiagnosis == true`; optional/retained in draft otherwise)
  - `addressee`, `pronounChoice`, `additionalRemarks` (Optional)
- **Proposed Wording:**
  - Opening: `"This is to certify that [Patient Title & Full Name] was clinically examined on [Examination Date]."` (or when `UNDER_TREATMENT_SINCE`: `"...has been under medical care since [Treatment Start Date] and was examined on [Examination Date]."`)
  - Clinical clause:
    - If `includeDiagnosis == true`: `"[Pronoun/The patient] is suffering from [Clinical Findings] and requires medical rest."`
    - If `includeDiagnosis == false`: `"[Pronoun/The patient] requires medical rest on medical grounds."`
  - Leave period clause: `"A period of absence from duty for [N (words) day/days] from [Rest Start Date] to [Rest End Date], both days inclusive, is recommended for recovery."`
  - Optional remarks: `"[Additional Remarks]"`
- **Key-Facts Strip:** `Examination Date`, `Leave Period`, `Total Duration`.
- **30-Day Review Notice:** Non-blocking notice when calculated leave > 30 days.

---

### Type 2 — Medical Fitness Certificate
- **Template ID:** `certq_medical_fitness_v1` (`version = 1`)
- **PDF Title:** `MEDICAL FITNESS CERTIFICATE`
- **Key Fields:**
  - `examinationDate` (Mandatory)
  - `examinationPurpose` (Mandatory)
  - `recoveredFrom` (Optional)
  - `fitnessAssessment` (Mandatory)
  - `fitnessDecision` (`FIT` | `FIT_WITH_RESTRICTIONS` | `TEMPORARILY_UNFIT` | `UNFIT`, Mandatory — never auto-selected)
  - `reviewDate` (Optional, relevant for `TEMPORARILY_UNFIT` / `FIT_WITH_RESTRICTIONS`)
  - `validUntil` (Optional)
  - `noInfectiousSigns` (Boolean, optional)
  - `includeDiagnosis` (Boolean, default `false`)
  - `remarksOrRestrictions`, `addressee`, `pronounChoice` (Optional)
- **Proposed Wording:**
  - Opening: `"This is to certify that [Patient Title & Full Name] was clinically examined on [Examination Date] for [Examination Purpose]."`
  - Recovery clause (if `recoveredFrom` present & `includeDiagnosis == true`): `"[Pronoun/The patient] has recovered from [Recovered From]."`
  - Assessment & Decision clause:
    - `FIT`: `"Based on the clinical assessment, [pronoun/the patient] is medically fit."`
    - `FIT_WITH_RESTRICTIONS`: `"Based on the clinical assessment, [pronoun/the patient] is medically fit subject to the stated restrictions."`
    - `TEMPORARILY_UNFIT`: `"Based on the clinical assessment, [pronoun/the patient] is temporarily unfit."`
    - `UNFIT`: `"Based on the clinical assessment, [pronoun/the patient] is medically unfit."`
  - Optional clauses: `noInfectiousSigns` (`"No clinical signs of infectious or communicable disease were observed at examination."`), `reviewDate`, `validUntil`, `remarksOrRestrictions`.
- **Key-Facts Strip:** `Examination Date`, `Purpose`, `Fitness Decision`, optional `Valid Until` / `Review Date`.

---

### Type 3 — Medical Fitness Certificate for Job Joining
- **Template ID:** `certq_job_joining_fitness_v1` (`version = 1`)
- **PDF Title:** `MEDICAL FITNESS CERTIFICATE FOR JOB JOINING`
- **Key Fields:**
  - `examinationDate` (Mandatory)
  - `employerName` (Mandatory)
  - `designation` (Mandatory)
  - `jobNature` (Optional, e.g., sedentary, fieldwork, shift duty)
  - `basicExamination` (Optional summary of general clinical exam)
  - `doctorOpinion` (Optional / structured assessment)
  - `fitnessAssessment` (Mandatory)
  - `fitnessDecision` (Mandatory)
  - `includeDiagnosis` (Boolean, default `false`)
  - `remarksOrRestrictions`, `addressee`, `pronounChoice` (Optional)
- **Proposed Wording:**
  - Opening: `"This is to certify that [Patient Title & Full Name] was clinically examined on [Examination Date] for joining duty as [Designation] at [Employer Name]."`
  - Optional job nature / basic examination summary.
  - Decision clause matching `fitnessDecision` (`FIT`, `FIT_WITH_RESTRICTIONS`, `TEMPORARILY_UNFIT`, `UNFIT`) for the stated role, never inferred from age or gender.
  - Optional `remarksOrRestrictions`.
- **Key-Facts Strip:** `Examination Date`, `Employer`, `Designation`, `Fitness Decision`.

---

### Type 4 — Medical Leave Extension Certificate
- **Template ID:** `certq_medical_leave_extension_v1` (`version = 1`)
- **PDF Title:** `MEDICAL LEAVE EXTENSION CERTIFICATE`
- **Key Fields:**
  - `originalCertificateId` (Optional Long — linked CertQ certificate)
  - `originalCertificateReference` (Mandatory if `originalCertificateId == null`)
  - `originalLeaveStartDate`, `originalLeaveEndDate` (Mandatory)
  - `extensionExaminationDate` (Mandatory)
  - `extendedLeaveStartDate`, `extendedLeaveEndDate` (Mandatory; `extendedLeaveStartDate >= originalLeaveEndDate`)
  - `includeDiagnosis` (Boolean, default `false`)
  - `extensionReason` (Mandatory when `includeDiagnosis == true`)
  - `additionalRemarks`, `addressee`, `pronounChoice` (Optional)
- **Cumulative Leave Chain Rule:** When linked to an original CertQ certificate (or chain of extensions), cumulative leave days are computed across the chain without double-counting overlapping boundary dates.
- **Proposed Wording:**
  - Opening: `"This is to certify that [Patient Title & Full Name], previously granted medical leave from [Original Start] to [Original End] (Reference: [Original Reference]), was re-examined on [Extension Examination Date]."`
  - Clinical clause: If `includeDiagnosis == true`, includes `extensionReason`; otherwise `"Continued medical rest is required on medical grounds."`
  - Extension clause: `"An extension of leave for [N (words) day/days] from [Extended Start] to [Extended End], both days inclusive, is recommended."`
- **Key-Facts Strip:** `Original Reference`, `Re-examination Date`, `Extended Period`, `Extension Duration`.

---

### Type 5 — General Medical Certificate
- **Template ID:** `certq_general_medical_v1` (`version = 1`)
- **PDF Title:** `GENERAL MEDICAL CERTIFICATE`
- **Key Fields:**
  - `examinationDate` (Mandatory)
  - `certificatePurpose` (Mandatory)
  - `includeDiagnosis` (Boolean, default `false`)
  - `clinicalFindings` (Mandatory when `includeDiagnosis == true`)
  - `doctorRemarks`, `additionalInfo`, `addressee`, `pronounChoice` (Optional)
- **Proposed Wording:**
  - Opening: `"This is to certify that [Patient Title & Full Name] was clinically examined on [Examination Date] in connection with [Certificate Purpose]."`
  - Clinical clause: If `includeDiagnosis == true`, states `clinicalFindings`; otherwise `"Relevant clinical evaluation was completed on medical grounds."`
  - Optional `doctorRemarks` and `additionalInfo`.
- **Key-Facts Strip:** `Examination Date`, `Purpose`.

---

### Type 6 — Hospital Admission Certificate
- **Template ID:** `certq_hospital_admission_v1` (`version = 1`)
- **PDF Title:** `HOSPITAL ADMISSION CERTIFICATE`
- **Key Fields:**
  - `admissionDate` (Mandatory)
  - `admissionTime` (Optional)
  - `admissionNumber` (Optional)
  - `wardOrDepartment` (Optional)
  - `admissionStatus` (`CURRENTLY_ADMITTED` | `DISCHARGED`, Mandatory)
  - `admissionPurpose` (Mandatory)
  - `hospitalDetails` (Optional)
  - `dischargeDate` (Conditionally mandatory/used when `admissionStatus == DISCHARGED`)
  - `includeDiagnosis` (Boolean, default `false`)
  - `additionalRemarks`, `addressee`, `pronounChoice` (Optional)
- **Proposed Wording:**
  - Opening: `"This is to certify that [Patient Title & Full Name] was admitted to this facility on [Admission Date][at Admission Time]"` (with optional `admissionNumber` / `wardOrDepartment`).
  - Status clause:
    - `CURRENTLY_ADMITTED`: `"[Pronoun/The patient] remains under inpatient care as of the issue date."`
    - `DISCHARGED`: `"[Pronoun/The patient] was discharged on [Discharge Date]."`
  - Clinical clause: If `includeDiagnosis == true`, includes `admissionPurpose`; otherwise `"Inpatient care was provided on medical grounds."`
- **Key-Facts Strip:** `Admission Date`, `Status`, optional `Admission No.`, optional `Discharge Date`.

---

### Type 7 — Medical Attendance Certificate
- **Template ID:** `certq_medical_attendance_v1` (`version = 1`)
- **PDF Title:** `MEDICAL ATTENDANCE CERTIFICATE`
- **Key Fields:**
  - `visitDates` (List of ISO dates — non-empty, no future dates, no duplicates)
  - `attendanceStartDate`, `attendanceEndDate` (Derived/synced for compatibility or range mode)
  - `attendanceTimeFrom`, `attendanceTimeTo` (Optional; `attendanceTimeTo >= attendanceTimeFrom` when both set)
  - `attendancePurpose` (Mandatory)
  - `attendanceDetails` (Optional)
  - `includeDiagnosis` (Boolean, default `false`)
  - `additionalRemarks`, `addressee`, `pronounChoice` (Optional)
- **Proposed Wording:**
  - Opening: `"This is to certify that [Patient Title & Full Name] attended this clinic on [Formatted Visit Dates][between Time From and Time To] for [Attendance Purpose]."`
  - Supports both single/range dates and non-consecutive discrete visit dates (`10 December 2026, 12 December 2026, and 15 December 2026`).
  - Optional `attendanceDetails` (if `includeDiagnosis == true`) and `additionalRemarks`.
- **Key-Facts Strip:** `Attendance Date(s)`, `Total Visits`, optional `Time`, `Purpose`.

---

### Type 8 — Travel Fitness Certificate
- **Template ID:** `certq_travel_fitness_v1` (`version = 1`)
- **PDF Title:** `TRAVEL FITNESS CERTIFICATE`
- **Key Fields:**
  - `examinationDate` (Mandatory)
  - `travelStartDate` (Mandatory)
  - `travelEndDate` (Optional)
  - `travelFrom`, `travelTo` (Optional)
  - `travelMode` (Optional, e.g., Air, Rail, Road)
  - `travelDecision` (`FIT_TO_TRAVEL` | `FIT_WITH_PRECAUTIONS` | `NOT_FIT_TO_TRAVEL`, Mandatory)
  - `gestationWeeks` (Optional integer/text when applicable)
  - `specialAssistance` (Optional, e.g., wheelchair, oxygen)
  - `fitnessAssessment` (Mandatory)
  - `travelRestrictions` (Optional)
  - `includeDiagnosis` (Boolean, default `false`)
  - `additionalRemarks`, `addressee`, `pronounChoice` (Optional)
- **Proposed Wording:**
  - Opening: `"This is to certify that [Patient Title & Full Name] was clinically examined on [Examination Date] regarding fitness to travel[from Origin to Destination][by Mode] starting on [Travel Start Date]."`
  - Decision clause matching `travelDecision` (`FIT_TO_TRAVEL`, `FIT_WITH_PRECAUTIONS`, `NOT_FIT_TO_TRAVEL`).
  - Optional `gestationWeeks`, `specialAssistance`, `travelRestrictions`, and `additionalRemarks`.
- **Key-Facts Strip:** `Examination Date`, `Travel Date(s)`, `Travel Mode`, `Travel Decision`.

---

### Type 9 — School / College Medical Certificate
- **Template ID:** `certq_school_college_medical_v1` (`version = 1`)
- **PDF Title:** `SCHOOL / COLLEGE MEDICAL CERTIFICATE`
- **Key Fields:**
  - `institutionName` (Mandatory)
  - `classOrCourse` (Optional)
  - `rollOrAdmissionNo` (Optional)
  - `guardianName`, `guardianRelation` (Optional)
  - `schoolPurpose` (`MEDICAL_LEAVE` | `FITNESS_TO_RESUME` | `SPORTS_OR_ACTIVITY` | `EXAM_EXEMPTION`, Mandatory)
  - `examinationDate` (Mandatory)
  - `absenceStartDate`, `absenceEndDate` (Conditionally mandatory for `MEDICAL_LEAVE` / `EXAM_EXEMPTION`)
  - `affectedExamDates` (Optional/relevant for `EXAM_EXEMPTION`)
  - `includeDiagnosis` (Boolean, default `false`)
  - `medicalAssessment` (Mandatory when `includeDiagnosis == true` or `FITNESS_TO_RESUME`/`SPORTS_OR_ACTIVITY`)
  - `additionalRemarks`, `addressee`, `pronounChoice` (Optional)
- **Proposed Wording:**
  - Opening: `"This is to certify that [Patient Title & Full Name][, Class/Course][, Roll/Admission No.][of Institution Name] was clinically examined on [Examination Date]."`
  - Purpose-specific clause:
    - `MEDICAL_LEAVE`: Recommends absence from `[Absence Start]` to `[Absence End]`, both days inclusive (`N (words) days`).
    - `FITNESS_TO_RESUME`: States medical fitness to resume classes/academic activities.
    - `SPORTS_OR_ACTIVITY`: States medical fitness for school/college sports or physical activities.
    - `EXAM_EXEMPTION`: Certifies medical inability to attend examination(s) on `[Affected Exam Dates]` / absence period.
  - Optional guardian note and `additionalRemarks`.
- **Key-Facts Strip:** `Institution`, `Purpose`, `Examination Date`, optional `Absence Period` / `Exam Dates`.

---

## 6. Validation & Clinical Safeguards

1. **Examination Date vs. Issue Date:** `examinationDate` (and `extensionExaminationDate`) must not be later than the certificate's issue date (`<= issueDate`).
2. **Retrospective Leave (`UNDER_TREATMENT_SINCE`):** Requires `treatmentStartDate` and `treatmentStartDate <= examinationDate`.
3. **Attendance Visit Dates:** `visitDates` must be non-empty, contain no future dates, and contain no duplicate dates. If `attendanceTimeFrom` and `attendanceTimeTo` are both provided, `attendanceTimeTo` must not precede `attendanceTimeFrom`.
4. **Diagnosis Disclosure Guard:** When `includeDiagnosis == true`, clinical findings/reason cannot be blank.
5. **Non-Blocking Legal/Administrative Caution:** If certificate text or purpose references medico-legal (`MLC`), disability percentage, or insurance claim keywords, display a **non-blocking** advisory banner reminding the doctor to verify statutory/institutional format requirements.
6. **Doctor Review Confirmation:** `doctorReviewConfirmed` must be explicitly checked on the review screen before issuing.

# Certificate Validation Matrix — CertQ

- **Document Version:** 1.0.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review`
- **Authority:** Deterministic unit-testable rules shared across draft review and future issuance gating (`CertificateValidator`).

---

## 1. Common Association & Metadata Rules (All 9 Types)

| Rule ID | Condition | Error Message |
| :--- | :--- | :--- |
| `VAL-ASSOC-01` | `patientId == null \|\| patientId <= 0` or patient archived | *"A valid patient must be associated with this draft."* |
| `VAL-ASSOC-02` | `instituteId == null \|\| instituteId <= 0` or institute archived | *"A valid institute must be associated with this draft."* |
| `VAL-ASSOC-03` | `doctorId == null \|\| doctorId <= 0` or inactive/archived or unassociated with `instituteId` | *"A valid doctor must be associated with this draft."* |
| `VAL-TEXT-01` | Short text fields (`> 200` chars) | *"Must be 200 characters or fewer."* |
| `VAL-TEXT-02` | Long text fields (`> 2000` chars) | *"Must be 2000 characters or fewer."* |
| `VAL-DATE-01` | Non-empty date not in ISO-8601 `YYYY-MM-DD` | *"Use YYYY-MM-DD date format."* |

---

## 2. Type-Specific Validation & Date Rules

| Type | Mandatory Fields | Date Ordering & Range Rules | Conditional / Special Rules |
| :--- | :--- | :--- | :--- |
| **1. Medical Leave** | `examinationDate`, `clinicalFindings`, `restStartDate`, `restEndDate` | `restEndDate >= restStartDate`; `restStartDate >= examinationDate - 30 days` | Duration = `restEndDate - restStartDate + 1` (never alters dates). |
| **2. Medical Fitness** | `examinationDate`, `examinationPurpose`, `fitnessAssessment`, `fitnessDecision != UNSELECTED` | Valid `examinationDate` | *Proposed:* `remarksOrRestrictions` mandatory when `fitnessDecision` is `FIT_WITH_RESTRICTIONS` or `TEMPORARILY_UNFIT`. |
| **3. Job Joining Fitness** | `examinationDate`, `employerName`, `designation`, `fitnessAssessment`, `fitnessDecision != UNSELECTED` | Valid `examinationDate` | *Proposed:* `remarksOrRestrictions` mandatory when restricted/temporarily unfit. |
| **4. Leave Extension** | `originalCertificateReference` (or `originalCertificateId`), `originalLeaveStartDate`, `originalLeaveEndDate`, `extensionExaminationDate`, `extendedLeaveStartDate`, `extendedLeaveEndDate`, `extensionReason` | `originalLeaveEndDate >= originalLeaveStartDate`; `extendedLeaveEndDate >= extendedLeaveStartDate`; `extendedLeaveStartDate >= originalLeaveEndDate` | Continuity (`+1 day` vs boundary overlap) marked `Requires developer/doctor review`. |
| **5. General Medical** | `examinationDate`, `certificatePurpose`, `clinicalFindings` | Valid `examinationDate` | `doctorRemarks` and `additionalInfo` optional. |
| **6. Hospital Admission** | `admissionDate`, `admissionPurpose` | If `dischargeDate` non-empty: `dischargeDate >= admissionDate` | `dischargeDate` omitted when patient is still admitted. |
| **7. Medical Attendance** | `attendanceStartDate`, `attendancePurpose` | If `attendanceEndDate` non-empty: `attendanceEndDate >= attendanceStartDate` | Blank `attendanceEndDate` represents single-day attendance. |
| **8. Travel Fitness** | `examinationDate`, `travelStartDate`, `fitnessAssessment` | If `travelEndDate` non-empty: `travelEndDate >= travelStartDate` | *Proposed:* Explicit travel fitness decision & mode selector (`Requires developer/doctor review`). |
| **9. School / College** | `institutionName`, `examinationDate`, `medicalAssessment` | If either `absenceStartDate` or `absenceEndDate` entered, both required and `absenceEndDate >= absenceStartDate` | `classOrCourse` optional. |

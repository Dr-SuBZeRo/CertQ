# Certificate Validation Matrix — CertQ

- **Document Version:** 1.1.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review`
- **Authority:** Deterministic unit-testable rules shared across draft review and future issuance gating (`CertificateValidator`).

---

## 1. Common Association & Metadata Rules (All 9 Types)

| Rule ID | Condition | Error / Notice | Status |
| :--- | :--- | :--- | :--- |
| `VAL-ASSOC-01` | `patientId == null \|\| patientId <= 0` or patient archived | *"A valid patient must be associated with this draft."* | `Implemented` |
| `VAL-ASSOC-02` | `instituteId == null \|\| instituteId <= 0` or institute archived | *"A valid institute must be associated with this draft."* | `Implemented` |
| `VAL-ASSOC-03` | `doctorId == null \|\| doctorId <= 0` or inactive/archived or unassociated with `instituteId` | *"A valid doctor must be associated with this draft."* | `Implemented` |
| `VAL-TEXT-01` | Short text fields (`> 200` chars) | *"Must be 200 characters or fewer."* | `Implemented` |
| `VAL-TEXT-02` | Long text fields (`> 2000` chars) | *"Must be 2000 characters or fewer."* | `Implemented` |
| `VAL-DATE-01` | Non-empty date not in ISO-8601 `YYYY-MM-DD` | *"Use YYYY-MM-DD date format."* | `Implemented` |
| `VAL-DECL-01` | Doctor confirmation declaration unchecked at issuance | *"Confirm that you have reviewed the certificate details before issuing."* | `Requires developer/doctor review` |

---

## 2. Type-Specific Validation & Date Rules

| Type | Mandatory Fields | Date Ordering & Duration Rules | Conditional / Special Rules |
| :--- | :--- | :--- | :--- |
| **1. Medical Leave** | `examinationDate`, `clinicalFindings`, `restStartDate`, `restEndDate` | `restEndDate >= restStartDate`. **No hard 30-day maximum** and no arbitrary `examinationDate - 30 days` restriction. | **30-Day Review Threshold (`Proposed`):** If `calculatedRestDays > 30` (never for `<= 30`), show non-blocking notice requiring explicit doctor acknowledgement; record acknowledgement in audit trail (`Requires developer/doctor review`). |
| **2. Medical Fitness** | `examinationDate`, `examinationPurpose`, `fitnessAssessment`, `fitnessDecision != UNSELECTED` | Valid `examinationDate`. | *Proposed:* `remarksOrRestrictions` mandatory when `fitnessDecision` is `FIT_WITH_RESTRICTIONS` or `TEMPORARILY_UNFIT`. |
| **3. Job Joining Fitness** | `examinationDate`, `employerName`, `designation`, `fitnessAssessment`, `fitnessDecision != UNSELECTED` | Valid `examinationDate`. | *Proposed:* `remarksOrRestrictions` mandatory when `fitnessDecision` is `FIT_WITH_RESTRICTIONS` or `TEMPORARILY_UNFIT`. |
| **4. Leave Extension** | `originalCertificateReference` (or `originalCertificateId`), `originalLeaveStartDate`, `originalLeaveEndDate`, `extensionExaminationDate`, `extendedLeaveStartDate`, `extendedLeaveEndDate`, `extensionReason` | `originalLeaveEndDate >= originalLeaveStartDate`; `extendedLeaveEndDate >= extendedLeaveStartDate`. | **Unresolved (`Requires developer/doctor review`):** Do not impose an arbitrary continuity rule between `originalLeaveEndDate` and `extendedLeaveStartDate` (`same day` vs `+1 day`, overlap/gap wording pending review). |
| **5. General Medical** | `examinationDate`, `certificatePurpose`, `clinicalFindings` | Valid `examinationDate`. | `doctorRemarks` and `additionalInfo` optional. |
| **6. Hospital Admission** | `admissionDate`, `admissionPurpose` | If `dischargeDate` non-empty: `dischargeDate >= admissionDate`. | *Proposed:* Require explicit `admissionStatus` (`Currently Admitted` / `Discharged`) so blank `dischargeDate` does not implicitly assert active admission. |
| **7. Medical Attendance** | `attendanceStartDate`, `attendancePurpose` | If `attendanceEndDate` non-empty: `attendanceEndDate >= attendanceStartDate`. | Blank `attendanceEndDate` represents single-day attendance. |
| **8. Travel Fitness** | `examinationDate`, `travelStartDate`, `fitnessAssessment` *(+ `travelDecision` if approved)* | If `travelEndDate` non-empty: `travelEndDate >= travelStartDate`. | *Proposed:* Explicit `travelDecision` (`UNSELECTED` default) and `travelRestrictions` mandatory when `Fit with restrictions`. |
| **9. School / College** | `institutionName`, `examinationDate`, `medicalAssessment` *(+ `certificateSubPurpose` if approved)* | If either `absenceStartDate` or `absenceEndDate` entered, both required and `absenceEndDate >= absenceStartDate`. | `classOrCourse` optional. |

> [!NOTE]
> **M3A Code Alignment Note:** `CertificateValidation.kt` currently contains `start.isBefore(examDate.minusDays(30))` for Type 1 and does not yet enforce the `> 30`-day non-blocking review threshold or proposed conditional rules. Those code updates are deferred to Milestone 3B after specification approval.

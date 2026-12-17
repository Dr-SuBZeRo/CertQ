# Certificate Specification Review Checklist — CertQ

- **Document Version:** 1.0.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review`
- **Purpose:** Sign-off gate before beginning **Milestone 3B (Certificate Issuance Engine & PDF Generation)**.

---

## 1. Per-Certificate Clinical & Product Sign-Off

| # | Certificate Type | Fields Reviewed | Wording Reviewed | Date/Validation Rules Reviewed | PDF Layout Reviewed | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | Medical Leave / Sick Leave | [ ] | [ ] | [ ] | [ ] | `Requires developer/doctor review` |
| 2 | Medical Fitness | [ ] | [ ] | [ ] | [ ] | `Requires developer/doctor review` |
| 3 | Medical Fitness for Job Joining | [ ] | [ ] | [ ] | [ ] | `Requires developer/doctor review` |
| 4 | Medical Leave Extension | [ ] | [ ] | [ ] | [ ] | `Requires developer/doctor review` |
| 5 | General Medical | [ ] | [ ] | [ ] | [ ] | `Requires developer/doctor review` |
| 6 | Hospital Admission | [ ] | [ ] | [ ] | [ ] | `Requires developer/doctor review` |
| 7 | Medical Attendance | [ ] | [ ] | [ ] | [ ] | `Requires developer/doctor review` |
| 8 | Travel Fitness | [ ] | [ ] | [ ] | [ ] | `Requires developer/doctor review` |
| 9 | School / College Medical | [ ] | [ ] | [ ] | [ ] | `Requires developer/doctor review` |

---

## 2. Unresolved Decisions Requiring Developer / Doctor Approval

1. **Conditional Restrictions Mandate (Types 2 & 3):** Confirm that `remarksOrRestrictions` must be mandatory when `fitnessDecision` is `FIT_WITH_RESTRICTIONS` or `TEMPORARILY_UNFIT`.
2. **Leave Extension Date Continuity (Type 4):** Confirm whether `extendedLeaveStartDate` must strictly follow `originalLeaveEndDate + 1 day`, or if same-day boundary (`>= originalLeaveEndDate`) is permitted.
3. **Travel Fitness Decision & Mode (Type 8):** Confirm adding an explicit `FitnessDecision` dropdown and structured travel mode selector (`Air`, `Rail`, `Road`, `Sea`, `Other`) in M3B.
4. **Hospital Admission Status & IPD Ref (Type 6):** Confirm adding explicit `admissionStatus` (`Currently Admitted` / `Discharged`) and optional `ipdNumber`.
5. **School/College Sub-Purpose (Type 9):** Confirm whether to add sub-purpose (`Medical Leave`, `Fitness to Resume`, `Activity/Exam Exemption`).
6. **Common `Place` & Doctor Declaration:** Confirm how `Place` is sourced (institute city vs. explicit field) and exact wording of the pre-issue doctor confirmation declaration.
7. **Certificate Numbering (`OD-004`) & Void/Replace (`OD-007`):** Confirm default format (`CERTQ-{INST_CODE}-{YYYY}-{SEQ:05d}`) and void/replacement watermark rules before M3B.

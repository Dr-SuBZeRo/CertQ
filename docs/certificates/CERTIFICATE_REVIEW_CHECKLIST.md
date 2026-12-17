# Certificate Specification Review Checklist — CertQ

- **Document Version:** 1.1.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review`
- **Purpose:** Explicit sign-off gate before **Milestone 3B (Certificate Issuance Engine & PDF Generation)**.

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

1. **Medical Leave 30-Day Review Threshold (Type 1):** Confirm the `> 30` calendar days non-blocking notice wording, explicit doctor acknowledgement requirement, and recording of that acknowledgement in the issuance audit trail (with no 30-day hard cap and no notice at `<= 30` days).
2. **Leave Extension Date Continuity (Type 4):** Decide whether `extendedLeaveStartDate` must begin on `originalLeaveEndDate` or `originalLeaveEndDate + 1` calendar day, whether overlap is permitted in specific cases, and how wording should describe any overlap or gap.
3. **Conditional Restrictions Mandate (Types 2, 3 & 8):** Confirm making `remarksOrRestrictions` / `travelRestrictions` mandatory when `Fit with Restrictions` or `Temporarily Unfit` is selected.
4. **Travel Fitness Decision & Mode (Type 8):** Confirm adding explicit `travelDecision` (`Fit for specified travel`, `Fit with restrictions`, `Unfit for specified travel`) and structured `travelMode` (`Air`, `Rail`, `Road`, `Sea`, `Other`).
5. **Hospital Admission Status & IPD Ref (Type 6):** Confirm adding explicit `admissionStatus` (`Currently Admitted` / `Discharged`) and optional `ipdNumber`.
6. **School/College Sub-Purpose (Type 9):** Confirm adding `certificateSubPurpose` (`Medical absence/leave`, `Fitness to resume classes`, `Activity or examination-related medical exemption`).
7. **Common `Place` & Doctor Declaration:** Confirm `Place` derivation/override rules and approve the pre-issue confirmation wording: *"I confirm that I have reviewed the information and clinical details in this certificate, and that the contents accurately reflect my assessment and professional judgement."*
8. **PDF Coordinate Grids & Typography (`OD-003` / PDF Spec):** Confirm exact margins, font sizes, and letterhead layouts for A4, A5, and Legal.
9. **Numbering (`OD-004`) & Void/Replace (`OD-007`):** Confirm default numbering format and void/replacement watermark rules before M3B.

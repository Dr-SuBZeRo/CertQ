# Certificate Wording Templates — CertQ

- **Document Version:** 1.1.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review` (Draft templates awaiting explicit practitioner/developer review before M3B)
- **Rendering Rules (Mandatory for M3B):**
  1. Neutral, formal medical-document language; no automatic diagnoses or clinical decisions.
  2. Never imply that an unselected decision is a positive decision.
  3. **Omit optional paragraphs/clauses cleanly when their fields are empty** — never print unresolved `{{...}}` placeholders or blank labels.
  4. Keep doctor-entered clinical findings distinct from patient-reported history wherever relevant.
  5. Clearly distinguish `{{examination_date}}` from `{{issue_date}}`.
  6. Templates remain editable by the doctor; CertQ does not claim any template is legally prescribed or universally accepted without practitioner/institutional review.

---

## Common Header & Footer Placeholders

- **Institute Block:** `{{institute_name}}`, `{{institute_address}}`, `{{institute_contact}}`, optional `{{department_name}}`, optional `{{institute_hfr_id}}`, optional `{{institute_cea_number}}`
- **Issuance Metadata (Issuance Only):** `Certificate No.: {{certificate_number}}`, `Issue Date: {{issue_date}}`, optional `Place: {{issue_place}}` *(omitted if blank)*
- **Patient Identity:** `{{patient_title}} {{patient_full_name}}` (`{{patient_dob_or_age}}`), `Identification Marks: (1) {{id_mark_1}}; (2) {{id_mark_2}}`
- **Doctor Signature Block:** `{{doctor_name}}`, `{{doctor_qualification}}`, optional `{{doctor_specialization}}`, `{{doctor_medical_council}} — Reg. No.: {{doctor_reg_no}}`, optional `HPR ID: {{doctor_hpr_id}}`, `{{signature_block}}`

---

## 1. Medical Leave / Sick Leave Certificate (`Requires developer/doctor review`)

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was clinically examined on **{{examination_date}}**.
>
> **Clinical Findings / Medical Reason:** {{clinical_findings}}
>
> Based on the clinical examination, medical rest / leave of absence is recommended from **{{rest_start_date}}** to **{{rest_end_date}}** (**{{calculated_rest_days}} day(s)**, inclusive).
>
> *(Include only if `additional_remarks` is non-empty:)*
> **Additional Remarks:** {{additional_remarks}}

*Note: Does not imply automatic fitness to resume duty after `{{rest_end_date}}`.*

---

## 2. Medical Fitness Certificate (`Requires developer/doctor review`)

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was clinically examined on **{{examination_date}}** for **{{examination_purpose}}**.
>
> **Clinical Assessment:** {{fitness_assessment}}
>
> **Fitness Decision:** **{{fitness_decision}}** *(explicitly selected by doctor)*
>
> *(Include only if `remarks_or_restrictions` is non-empty:)*
> **Remarks / Restrictions:** {{remarks_or_restrictions}}

---

## 3. Medical Fitness Certificate for Job Joining (`Requires developer/doctor review`)

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was clinically examined on **{{examination_date}}** in connection with joining **{{employer_name}}** as **{{designation}}**.
>
> **Occupational Fitness Assessment:** {{fitness_assessment}}
>
> **Fitness Decision:** **{{fitness_decision}}** *(explicitly selected by doctor)*
>
> *(Include only if `remarks_or_restrictions` is non-empty:)*
> **Restrictions / Remarks:** {{remarks_or_restrictions}}

---

## 4. Medical Leave Extension Certificate (`Requires developer/doctor review`)

> In continuation of Medical Leave Certificate reference **{{original_certificate_reference}}** (original leave period: **{{original_leave_start_date}}** to **{{original_leave_end_date}}**), **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was re-examined on **{{extension_examination_date}}**.
>
> **Clinical Reason for Extension:** {{extension_reason}}
>
> Extended medical rest / leave is recommended from **{{extended_leave_start_date}}** to **{{extended_leave_end_date}}** (**{{calculated_extended_days}} day(s)**, inclusive).
>
> *(Include only if `additional_remarks` is non-empty:)*
> **Additional Remarks:** {{additional_remarks}}

---

## 5. General Medical Certificate (`Requires developer/doctor review`)

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was clinically examined on **{{examination_date}}** for **{{certificate_purpose}}**.
>
> **Clinical Findings / Medical Information:** {{clinical_findings}}
>
> *(Include only if `doctor_remarks` is non-empty:)*
> **Doctor's Remarks:** {{doctor_remarks}}
>
> *(Include only if `additional_info` is non-empty:)*
> **Additional Information:** {{additional_info}}

---

## 6. Hospital Admission Certificate (`Requires developer/doctor review`)

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was admitted to **{{institute_name}}** on **{{admission_date}}**.
>
> **Admission Purpose / Reason:** {{admission_purpose}}
>
> *(Include only if `hospital_details` or `ipd_number` is non-empty:)*
> **Hospital / Ward Details:** {{hospital_details}}
>
> *(Include only if `admission_status` is approved and selected:)*
> **Admission Status:** {{admission_status}}
>
> *(Include only if `discharge_date` is non-empty:)*
> **Discharge Date:** {{discharge_date}}
>
> *(Include only if `additional_remarks` is non-empty:)*
> **Additional Remarks:** {{additional_remarks}}

---

## 7. Medical Attendance Certificate (`Requires developer/doctor review`)

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, attended **{{institute_name}}** on **{{attendance_date_or_range}}** (**{{calculated_attendance_days}} day(s)**) for **{{attendance_purpose}}**.
>
> *(Include only if `attendance_details` is non-empty:)*
> **Attendance Details:** {{attendance_details}}
>
> *(Include only if `additional_remarks` is non-empty:)*
> **Additional Remarks:** {{additional_remarks}}

*Note: Certifies outpatient/clinic attendance only; does not imply inpatient admission or recommended bed rest unless separately certified.*

---

## 8. Travel Fitness Certificate (`Requires developer/doctor review`)

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was clinically examined on **{{examination_date}}** for intended travel on **{{travel_date_or_period}}**.
>
> *(Include only if `travel_mode` is non-empty:)*
> **Intended Mode of Travel:** {{travel_mode}}
>
> **Clinical Travel Assessment:** {{fitness_assessment}}
>
> *(Include when proposed `travel_decision` is adopted & selected:)*
> **Travel Fitness Decision:** **{{travel_decision}}** *(applies only to the specified travel period and mode)*
>
> *(Include only if `travel_restrictions` is non-empty:)*
> **Travel Restrictions / Precautions:** {{travel_restrictions}}
>
> *(Include only if `additional_remarks` is non-empty:)*
> **Additional Remarks:** {{additional_remarks}}

---

## 9. School/College Medical Certificate (`Requires developer/doctor review`)

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, of **{{institution_name}}** *(include `, {{class_or_course}}` only if non-empty)*, was clinically examined on **{{examination_date}}**.
>
> *(Include when proposed `certificate_sub_purpose` is adopted & selected:)*
> **Certificate Purpose:** {{certificate_sub_purpose}}
>
> **Medical Assessment:** {{medical_assessment}}
>
> *(Include only if both `absence_start_date` and `absence_end_date` are non-empty:)*
> **Absence / Leave Period:** {{absence_start_date}} to {{absence_end_date}} (**{{calculated_absence_days}} day(s)**, inclusive)
>
> *(Include only if `additional_remarks` is non-empty:)*
> **Additional Remarks:** {{additional_remarks}}

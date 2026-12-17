# Certificate Wording Templates — CertQ

- **Document Version:** 1.0.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review` (Draft templates awaiting practitioner review before M3B)
- **Rules:** Formal medical-document language; no automatic diagnosis generation; no automatic fitness declaration; no implication that CertQ verifies medical registration; editable by the practitioner in Templates/Certificate workflows.

---

## Common Header & Footer Placeholders

- **Institute Block:** `{{institute_name}}`, `{{institute_address}}`, `{{institute_contact}}`, optional `{{institute_hfr_id}}`, `{{institute_cea_number}}`
- **Document Metadata (Issuance Only):** `Certificate No.: {{certificate_number}}`, `Issue Date: {{issue_date}}`, `Place: {{issue_place}}`
- **Patient Identity:** `{{patient_title}} {{patient_full_name}}`, `{{patient_dob_or_age}}`, `Identification Marks: (1) {{id_mark_1}}; (2) {{id_mark_2}}`
- **Doctor Signature Block:** `{{doctor_name}}`, `{{doctor_qualification}}`, `{{doctor_specialization}}`, `{{doctor_medical_council}} — Reg. No.: {{doctor_reg_no}}`, optional `HPR ID: {{doctor_hpr_id}}`, `{{signature_block}}`

---

## 1. Medical Leave / Sick Leave Certificate
- **Status:** `Requires developer/doctor review`

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was clinically examined by me on **{{examination_date}}**.
>
> **Clinical Findings / Medical Reason:** {{clinical_findings}} *(doctor-entered)*
>
> Based on the clinical examination, I recommend medical rest / leave of absence from **{{rest_start_date}}** to **{{rest_end_date}}** (**{{calculated_rest_days}} day(s)**, inclusive).
>
> **Additional Remarks:** {{additional_remarks}} *(optional)*

---

## 2. Medical Fitness Certificate
- **Status:** `Requires developer/doctor review`

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was clinically examined by me on **{{examination_date}}** for the purpose of **{{examination_purpose}}**.
>
> **Clinical Fitness Assessment:** {{fitness_assessment}} *(doctor-entered)*
>
> **Fitness Decision:** **{{fitness_decision}}** *(explicitly selected by doctor: Fit / Fit with Restrictions / Temporarily Unfit / Unfit)*
>
> **Remarks / Restrictions:** {{remarks_or_restrictions}} *(mandatory when restricted or temporarily unfit)*

---

## 3. Medical Fitness Certificate for Job Joining
- **Status:** `Requires developer/doctor review`

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was clinically examined by me on **{{examination_date}}** in connection with joining employment at **{{employer_name}}** for the designation/role of **{{designation}}**.
>
> **Occupational Fitness Assessment:** {{fitness_assessment}} *(doctor-entered)*
>
> **Fitness Decision:** **{{fitness_decision}}** *(explicitly selected by doctor)*
>
> **Restrictions / Remarks:** {{remarks_or_restrictions}} *(mandatory when restricted or temporarily unfit)*

---

## 4. Medical Leave Extension Certificate
- **Status:** `Requires developer/doctor review`

> In continuation of Medical Leave Certificate reference **{{original_certificate_reference}}** (original leave period: **{{original_leave_start_date}}** to **{{original_leave_end_date}}**), this is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was re-examined by me on **{{extension_examination_date}}**.
>
> **Clinical Reason for Extension:** {{extension_reason}} *(doctor-entered)*
>
> I recommend an extension of medical rest / leave from **{{extended_leave_start_date}}** to **{{extended_leave_end_date}}** (**{{calculated_extended_days}} day(s)**, inclusive).
>
> **Additional Remarks:** {{additional_remarks}} *(optional)*

---

## 5. General Medical Certificate
- **Status:** `Requires developer/doctor review`

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was clinically examined by me on **{{examination_date}}** for the purpose of **{{certificate_purpose}}**.
>
> **Relevant Clinical Findings / Medical Information:** {{clinical_findings}} *(doctor-entered)*
>
> **Doctor's Remarks:** {{doctor_remarks}} *(optional)*
>
> **Additional Information:** {{additional_info}} *(optional)*

---

## 6. Hospital Admission Certificate
- **Status:** `Requires developer/doctor review`

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was admitted to **{{institute_name}}** on **{{admission_date}}**.
>
> **Admission Purpose / Reason:** {{admission_purpose}} *(doctor-entered)*
>
> **Hospital / Ward Details:** {{hospital_details}} *(optional)*
>
> **Discharge Date:** {{discharge_date}} *(included only when discharged; otherwise omitted or stated as currently under inpatient care per doctor confirmation)*
>
> **Additional Remarks:** {{additional_remarks}} *(optional)*

---

## 7. Medical Attendance Certificate
- **Status:** `Requires developer/doctor review`

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, attended **{{institute_name}}** on **{{attendance_date_or_range}}** (**{{calculated_attendance_days}} day(s)**) for **{{attendance_purpose}}**.
>
> **Attendance Details:** {{attendance_details}} *(optional)*
>
> **Additional Remarks:** {{additional_remarks}} *(optional)*

---

## 8. Travel Fitness Certificate
- **Status:** `Requires developer/doctor review`

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, was clinically examined by me on **{{examination_date}}** regarding intended travel on **{{travel_date_or_period}}** (Mode of travel: **{{travel_mode}}**).
>
> **Travel Fitness Assessment:** {{fitness_assessment}} *(doctor-entered; applies only to the specified travel period and mode)*
>
> **Travel Restrictions / Precautions:** {{travel_restrictions}} *(optional / conditionally mandatory if restricted)*
>
> **Additional Remarks:** {{additional_remarks}} *(optional)*

---

## 9. School/College Medical Certificate
- **Status:** `Requires developer/doctor review`

> This is to certify that **{{patient_title}} {{patient_full_name}}** ({{patient_dob_or_age}}), bearing identification marks **(1) {{id_mark_1}}** and **(2) {{id_mark_2}}**, a student of **{{institution_name}}** ({{class_or_course}}), was clinically examined by me on **{{examination_date}}**.
>
> **Medical Assessment:** {{medical_assessment}} *(doctor-entered)*
>
> **Absence / Leave Period:** {{absence_start_date}} to {{absence_end_date}} (**{{calculated_absence_days}} day(s)**) *(included when applicable)*
>
> **Additional Remarks:** {{additional_remarks}} *(optional)*

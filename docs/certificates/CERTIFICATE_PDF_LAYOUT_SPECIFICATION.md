# Certificate PDF Layout Specification — CertQ

- **Document Version:** 1.0.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review` (Design lock prior to Milestone 3B / PDF Engine; no PDF generation implemented in this task)
- **Alignment:** [PDF_SPECIFICATION.md](PDF_SPECIFICATION.md), `PD-010`, `PD-011`, `PD-012`

---

## 1. Supported Page Sizes & Margins

| Paper Size | Dimensions | Points @ 72 DPI | Recommended Margins | Status |
| :--- | :--- | :--- | :--- | :--- |
| **A4 (Default)** | 210 × 297 mm | 595 × 842 pt | 36 pt (left/right/top/bottom) | `Approved` (`PD-011`) |
| **A5** | 148 × 210 mm | 420 × 595 pt | 24 pt (compact scale) | `Approved` (`PD-011`) |
| **Legal** | 215.9 × 355.6 mm | 612 × 1008 pt | 36 pt (extra vertical breathing room) | `Approved` (`PD-011`) |

All text must be rendered via Android `PdfDocument` canvas text drawing (selectable vector text, Unicode font support — never rasterized bitmaps).

---

## 2. Vertical Page Structure (Top to Bottom)

1. **Header & Letterhead Zone (5 predefined designs + Custom Header / Logo / Monogram)**
   - **Institute Name**, **Full Address**, **Primary Contact**, optional **Department**, optional **Email / Website**, optional **HFR ID** & **CEA Registration No.**
   - **Doctor Identity Block:** Doctor Name, Qualification, Specialization (if set), Medical Council Name & Registration Number, optional ABDM HPR ID.
2. **Document Title & Metadata Bar**
   - Centered certificate title (e.g., `MEDICAL LEAVE CERTIFICATE`).
   - Left: `Certificate No.: {{certificate_number}}` (for drafts, never rendered as an official PDF; issuance only).
   - Right: `Issue Date: {{issue_date}}` and `Place: {{issue_place}}`.
3. **Patient Identification Block**
   - `Name: {{patient_title}} {{patient_full_name}}` | `DOB / Age: {{patient_dob_or_age}}` | `Contact: {{patient_primary_contact}}`
   - `Identification Mark 1: {{id_mark_1}}`
   - `Identification Mark 2: {{id_mark_2}}`
   - Optional Gender / Address (only when entered and relevant).
4. **Certificate-Specific Body Zone**
   - Editable wording template populated with validated fields and structured summary callouts (e.g., leave dates & calculated days, fitness decision highlight, original certificate reference for extensions, admission/discharge dates).
5. **Signature, Date/Place & Verification Zone**
   - Left: `Place & Issue Date` + future **QR Verification Placeholder** (`OD-006`, omitted until enabled).
   - Right: Visual signature (`Draw`, `Import Image`, or blank space for `Manual Print & Sign`) + Doctor Name, Qualification, Registration Authority & Number. Never labeled as a cryptographic digital signature.
6. **Footer & Page Numbering**
   - Subtle divider + non-verification disclaimer if configured + `Page X of Y` (for multi-page Legal/A5 overflows).
   - Voided re-exports must carry a clear `VOIDED` / `REPLACED` watermark per `OD-007` (`OPEN`).

---

## 3. Type-Specific PDF Highlights

- **Type 1 (Medical Leave):** Highlighted leave period (`From` – `To`, `X day(s)`).
- **Type 2 (Medical Fitness):** Bold explicit `Fitness Decision` row + Restrictions block.
- **Type 3 (Job Joining):** Employer & Designation block + explicit `Fitness Decision`.
- **Type 4 (Leave Extension):** Reference banner (`In continuation of Certificate No. ...`) + Original vs. Extended date comparison.
- **Type 5 (General Medical):** Purpose header + structured clinical narrative.
- **Type 6 (Hospital Admission):** Admitting institute + Admission Date + Ward/IPD details + Discharge Date (only when discharged).
- **Type 7 (Medical Attendance):** Single date or date range + span + attendance purpose.
- **Type 8 (Travel Fitness):** Travel period + mode + explicit restrictions/precautions.
- **Type 9 (School/College):** School/College name + Class/Course + optional absence period.

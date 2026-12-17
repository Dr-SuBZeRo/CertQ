# Certificate PDF Layout Specification — CertQ

- **Document Version:** 1.1.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review` (Design lock prior to Milestone 3B / PDF Engine; no PDF generation implemented in this task; exact coordinate grids and font sizes remain unresolved for review)
- **Alignment:** [PDF_SPECIFICATION.md](PDF_SPECIFICATION.md), `PD-010`, `PD-011`, `PD-012`

---

## 1. Supported Page Sizes & Rendering Guarantees

| Paper Size | Dimensions | Points @ 72 DPI | Support Status |
| :--- | :--- | :--- | :--- |
| **A4 (Default)** | 210 × 297 mm | 595 × 842 pt | `Approved` (`PD-011`) |
| **A5** | 148 × 210 mm | 420 × 595 pt | `Approved` (`PD-011`) |
| **Legal** | 215.9 × 355.6 mm | 612 × 1008 pt | `Approved` (`PD-011`) |
| **Custom** | User-defined W × H | — | `Deferred` (Future Release) |

### Core Rendering Rules
- **Vector Selectable Text:** All text must be drawn via Android `PdfDocument` canvas text APIs with Unicode font support so text remains selectable and searchable. Never rasterize the entire certificate.
- **No Unresolved Placeholders or Empty Labels:** Optional fields that are blank must be cleanly omitted; unresolved `{{...}}` placeholders must never appear in a generated PDF.
- **Historical PDF Preservation:** Issued PDF bytes and their underlying snapshots are immutable once issued.
- **Exact Margins, Font Sizes & Coordinate Grids:** `Requires developer/doctor review` (not invented in this specification).

---

## 2. Vertical Page Structure

1. **Header & Letterhead Zone (5 predefined designs + Custom Header / Logo / Monogram)**
   - **Institute Identity:** Institute Name, Full Address, Primary Contact, optional Department, optional Email/Website, optional HFR ID & CEA Registration No.
   - **Doctor Identity:** Doctor Name, Qualification, Specialization (if set), Medical Council Name & Registration Number, optional ABDM HPR ID.
2. **Document Title & Issuance Metadata Bar**
   - Centered certificate title (e.g., `MEDICAL LEAVE CERTIFICATE`).
   - `Certificate No.: {{certificate_number}}` (allocated only at issuance; drafts are never issued as official PDFs).
   - `Issue Date: {{issue_date}}` and optional `Place: {{issue_place}}` (omitted if blank).
3. **Patient Identification Block**
   - `Name: {{patient_title}} {{patient_full_name}}`, `DOB / Age: {{patient_dob_or_age}}`, `Contact: {{patient_primary_contact}}`
   - `Identification Mark 1: {{id_mark_1}}`
   - `Identification Mark 2: {{id_mark_2}}`
   - Optional Gender / Address (omitted cleanly when blank).
4. **Certificate-Specific Content Zone**
   - Editable wording template populated with validated fields and structured summary highlights for each of the 9 types.
5. **Signature, Date/Place & Verification Zone**
   - `Place` (when present) and `Issue Date` + future **QR Verification Placeholder** (`OD-006` `OPEN`, omitted until implemented).
   - Visual signature (`Draw`, `Import Image`, or blank space for `Manual Print & Sign`) + Doctor Name, Qualification, Registration Authority & Number. Never labeled as a cryptographic digital signature.
6. **Footer & Page Numbering**
   - Subtle divider + `Page X of Y` when multi-page.
   - Voided/replaced re-exports must carry a clear `VOIDED` / `REPLACED` watermark per `OD-007` (`OPEN`).

---

## 3. Pagination & Overflow Requirements (`Requires developer/doctor review`)

1. **Prevent Text Clipping:** Measure all text blocks against printable bounds (`A4`, `A5`, `Legal`) so no text is clipped or drawn outside page margins.
2. **Multi-Page Support:** Automatically flow long clinical findings, remarks, or compact `A5` layouts onto subsequent pages.
3. **Continuation Header:** Repeat appropriate institute/certificate header information (Institute Name, Certificate No., Patient Name) on subsequent pages.
4. **Keep Headings with Content:** Never leave a section heading orphaned at the bottom of a page without its following content.
5. **Signature Block Integrity:**
   - Never split a signature block across two pages.
   - Never place a signature block alone on a new page without relevant certificate context preceding it (pull the preceding closing paragraph/summary with the signature block if needed).

---

## 4. Type-Specific PDF Highlights

- **Type 1 (Medical Leave):** Highlighted leave period (`From` – `To`, `X day(s)`).
- **Type 2 (Medical Fitness):** Bold explicit `Fitness Decision` row + conditional Restrictions block.
- **Type 3 (Job Joining):** Employer & Designation block + explicit `Fitness Decision`.
- **Type 4 (Leave Extension):** Continuation banner (`In continuation of Certificate No. ...`) + Original vs. Extended date comparison.
- **Type 5 (General Medical):** Purpose header + structured clinical narrative.
- **Type 6 (Hospital Admission):** Admitting institute + Admission Date + optional Ward/IPD details + optional Status/Discharge Date.
- **Type 7 (Medical Attendance):** Single date or date range + span + attendance purpose.
- **Type 8 (Travel Fitness):** Travel period + optional mode + explicit travel decision & restrictions.
- **Type 9 (School/College):** Institution name + optional Class/Course + optional absence period.

# PDF Specification — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Initial Structure (Paper Sizes & Capabilities Approved; Coordinate Grids `OPEN`)

---

## 1. Supported Paper Sizes

| Paper Size | Dimensions (mm) | Dimensions (PostScript Points @ 72 DPI) | v1.0 Status |
| :--- | :--- | :--- | :--- |
| **A4** | 210 × 297 mm | 595 × 842 pt | Supported (v1.0) |
| **A5** | 148 × 210 mm | 420 × 595 pt | Supported (v1.0) |
| **Legal** | 215.9 × 355.6 mm | 612 × 1008 pt | Supported (v1.0) |
| **Custom** | User-defined W × H | — | Reserved for Future Release |

---

## 2. Core Rendering Requirements

- **Engine:** Android `PdfDocument`.
- **Selectable Text:** All certificate text, headers, doctor/patient details, and numbers must be rendered as real vector text (selectable/searchable), **not** flattened bitmaps.
- **Unicode Font Support:** Embed/use Unicode-capable fonts to cleanly render Indian names, titles, symbols, and punctuation.
- **Institution Letterhead:**
  - Support 5 predefined letterhead designs (`OPEN` exact layouts in Milestone 1).
  - Support uploaded institute logo, automatic institute monogram fallback, or custom header image upload (`OD-008` `OPEN`).
- **Required Content Blocks:**
  - Institution letterhead (name, address, contact, optional HFR ID / CEA reg, optional email/website)
  - Certificate title & unique certificate number + issue date
  - Patient details (Title, Name, DOB/Age, Contact, Identification Marks 1 & 2, optional fields as applicable)
  - Certificate-specific body (approved editable wording + structured fields)
  - Doctor details (Name, Qualification, Specialization, Medical Council & Reg No., optional HPR ID)
  - Signature block (drawn image, imported image, or manual print-and-sign space)
  - Optional QR code (`OD-006` `OPEN`)

---

## 3. Printing, Sharing & Historical Preservation

- **Printing:** Native integration with Android Print Framework (`PrintManager`).
- **Sharing:** Secure local PDF sharing via `FileProvider` and Android Share Sheet.
- **Historical PDF Preservation:** Issued certificates must preserve their exact issued state (snapshot of institute, doctor, patient, wording, signature, and layout at time of issue) so re-viewing or re-printing later reproduces the exact historical document.
- **Voided Certificates:** Watermark/overlay specification for re-exported voided certificates is `OPEN` (`OD-007`).

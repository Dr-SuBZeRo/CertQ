# PDF Specification — CertQ

- **Document Version:** 0.2.0-review
- **Owner:** SuBZeRo
- **Status:** `Requires developer/doctor review` (Paper Sizes & Capabilities `Approved`; Coordinate Grids & Pagination Rules `Requires developer/doctor review`)
- **Detailed Layout Spec:** See [CERTIFICATE_PDF_LAYOUT_SPECIFICATION.md](CERTIFICATE_PDF_LAYOUT_SPECIFICATION.md).

---

## 1. Supported Paper Sizes (`Approved` — `PD-011`)

| Paper Size | Dimensions (mm) | Dimensions (PostScript Points @ 72 DPI) | v1.0 Status |
| :--- | :--- | :--- | :--- |
| **A4 (Default)** | 210 × 297 mm | 595 × 842 pt | `Approved` (v1.0) |
| **A5** | 148 × 210 mm | 420 × 595 pt | `Approved` (v1.0) |
| **Legal** | 215.9 × 355.6 mm | 612 × 1008 pt | `Approved` (v1.0) |
| **Custom** | User-defined W × H | — | `Deferred` (Future Release) |

---

## 2. Core Rendering & Pagination Requirements

- **Engine:** Android `PdfDocument`.
- **Selectable Vector Text:** All certificate text, headers, doctor/patient details, and numbers must be rendered as real selectable/searchable text, **never** rasterized as a full-page bitmap.
- **Unicode Font Support:** Render Indian names, titles, symbols, and punctuation cleanly.
- **No Unresolved Placeholders:** Empty optional fields must be omitted cleanly without printing blank labels or raw `{{...}}` tokens.
- **Pagination (`Requires developer/doctor review`):**
  - Prevent text clipping and content overflow outside printable bounds across `A4`, `A5`, and `Legal`.
  - Support multi-page certificates with repeated continuation header context.
  - Keep related headings with their content; never split a signature block across pages or orphan a signature block alone on a new page without context.
- **Institution Letterhead (`PD-012`):**
  - Support 5 predefined letterhead designs (`OPEN` exact layouts), uploaded institute logo, automatic institute monogram fallback, or custom header image upload (`OD-008` `OPEN`).
- **Required Content Blocks:**
  - Institution letterhead & Doctor identity (including Medical Council & Registration No., optional HPR/HFR/CEA)
  - Certificate title, unique certificate number (`OD-004` `OPEN`), issue date, and optional place
  - Patient details (Title, Name, DOB/Age, Contact, Identification Marks 1 & 2)
  - Certificate-specific body (editable wording + structured fields)
  - Visual signature block (`Manual Print & Sign` requires no signature image; never labeled cryptographic per `PD-010`)
  - Optional QR code (`OD-006` `OPEN` / `Deferred`)

---

## 3. Printing, Sharing & Historical Preservation

- **Printing:** Native integration with Android Print Framework (`PrintManager`).
- **Sharing:** Secure local PDF sharing via `FileProvider` and Android Share Sheet.
- **Historical PDF Preservation:** Issued certificates must preserve their exact issued PDF bytes and snapshot state so re-viewing or re-printing later reproduces the exact historical document.
- **Voided / Replaced Certificates:** Watermark/overlay specification for re-exported voided/replaced certificates is `OPEN` (`OD-007`).

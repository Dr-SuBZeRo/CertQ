# Design System — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Initial Structure (Visual Direction Approved; Exact Tokens `OPEN`)

---

## 1. Brand Identity & Authoritative References

- **Square App Icon:** [`assets/branding/icon/icon.png`](../../assets/branding/icon/icon.png)
  - Medical certificate with caduceus emblem, signature line, and scalloped verification seal, framed by a blue/silver stethoscope above a deep blue/cyan wave band with the `CertQ` wordmark and cyan ECG pulse line.
- **Horizontal Logo:** [`assets/branding/logo/logo.png`](../../assets/branding/logo/logo.png)
  - Certificate + stethoscope emblem, vertical divider, `CertQ` wordmark (deep medical blue `Cert`, bright cyan-to-blue `Q`), cyan ECG pulse line, and italic tagline *"Medical Certificates, Made Simple."*
- **Splash Screen Attribution:** `by ❤️ SuBZeRo`
- **Prohibited Branding:** Never mention "Q Apps" anywhere in the application.

---

## 2. Art Direction Principles

CertQ must have a **premium, professionally art-directed healthcare interface**.

### Strictly Avoid
- Generic AI-looking dashboard templates
- Excessive rounded cards and repetitive card grids
- Random gradients or decorative fluff
- Generic stock illustrations
- Emoji-based navigation
- Inconsistent iconography
- Excessive animation or artificial statistics

### Must Use
- Professional typography and restrained hierarchy
- Carefully balanced whitespace
- Custom design tokens rooted in CertQ's blue/cyan identity
- Crisp, consistent professional healthcare/system iconography
- Meaningful micro-interactions and restrained elevation

---

## 3. Proposed Color Direction

> [!NOTE]
> These are approved **proposed design tokens**; exact hex values and Light/Dark Material 3 mappings are **OPEN** (`OD-003`) pending Milestone 1.

| Token Name | Role (Proposed) | Hex Value |
| :--- | :--- | :--- |
| **Midnight Medical Blue** | Deep primary / headers / high-emphasis brand anchor | `OPEN` |
| **Clinical Blue** | Primary interactive actions & key brand accents | `OPEN` |
| **Aqua Cyan** | Secondary accent, active `Q` highlight, ECG pulse accent | `OPEN` |
| **Ice Surface** | Clean clinical background / elevated surface tint | `OPEN` |
| **Graphite** | Primary/secondary readable body text & neutral borders | `OPEN` |
| **Clinical Green** | Verified / issued / valid status feedback | `OPEN` |

---

## 4. Bottom Navigation — Floating Island Bar

- **Style:** Floating pill / island-style bottom navigation bar with restrained elevation and premium blue/cyan treatment.
- **Destinations (5):**
  1. `Home`
  2. `Patients`
  3. `New Certificate`
  4. `History`
  5. `More`
- **Interaction & Accessibility:**
  - Selected destination expands elastically with a smooth spring animation.
  - Selected icon highlight + contextual label.
  - Use icons instead of text wherever icons provide clearer navigation.
  - Full Android gesture navigation compatibility (proper window insets).
  - Reduced-motion accessibility support (disable/simplify spring expansion when system reduced-motion is enabled).

---

## 5. Custom Loading Indicator (`CertQ Q`)

- **Design:** Custom animated CertQ `Q` indicator inspired by the brand's cyan `Q` and ECG pulse motif.
- **Usage:** Reserved for genuinely long operations:
  - PDF generation
  - Encrypted backup creation
  - Backup restoration
  - Other heavy I/O operations
- **Accessibility:** Must respect system reduced-motion settings (static or subtle opacity pulse when reduced motion is active).

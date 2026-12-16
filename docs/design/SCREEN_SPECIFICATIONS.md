# Screen Specifications — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Initial Structure (Onboarding & Navigation Baseline Approved; Detailed Wireframes `OPEN`)

---

## 1. Onboarding Flow (Strict Order)

```mermaid
flowchart LR
  Splash["1. Splash<br/>(by ❤️ SuBZeRo)"] --> Welcome["2. Welcome"]
  Welcome -->|Get Started| Doc["3. Doctor Profile"]
  Welcome -->|Restore from Backup| Restore["Select .certqbackup &<br/>Verify Password"]
  Doc --> Inst["4. Institute Profile"]
  Inst --> Sig["5. Signature Config"]
  Sig --> Num["6. Cert Numbering"]
  Num --> Sec["7. Security & Backup"]
  Sec --> Rev["8. Review"]
  Rev --> Dash["9. Dashboard"]
  Restore -->|Success| Dash
```

Onboarding supports automatic progress saving and resumption if interrupted. Optional fields may be skipped, but mandatory doctor and institute details are required before issuing certificates.

1. **Splash Screen** — Official CertQ branding + attribution `by ❤️ SuBZeRo`. Checks app lock / onboarding state.
2. **Welcome Screen** — Presents **Get Started** or **Restore from Backup**.
   - *Restore Path:* Selecting **Restore from Backup** -> select `.certqbackup` file -> enter backup password -> verify integrity -> **Dashboard** (bypasses steps 3–8).
3. **Doctor Profile** — Add primary doctor (name, qualification, specialization, medical council searchable dropdown/custom, registration number, optional HPR ID, optional contact).
4. **Institute Profile** — Add primary institute (name, address, contact, optional HFR ID / CEA reg, optional email/website, optional department setup, logo/monogram/letterhead selection).
5. **Signature Configuration** — Draw signature, import signature image, or choose manual print-and-sign.
6. **Certificate Numbering** — Configure initial certificate numbering preferences.
7. **Security & Backup** — Optional PIN/password, optional biometric lock, and backup guidance.
8. **Review** — Summary of configured doctor, institute, signature, and numbering before completing setup.
9. **Dashboard (Home)** — Main application entry point.

---

## 2. Main Application Destinations (Floating Island Nav)

| Tab | Screen | Primary Purpose |
| :--- | :--- | :--- |
| **Home** | Dashboard | Active doctor/institute switcher, quick certificate launch, recent drafts/issued items. |
| **Patients** | Patient Directory | Search patients, add/edit/view patient, view patient certificate history, safe archival. |
| **New Certificate** | Certificate Type Picker -> Dedicated Form | Select one of the 9 dedicated certificate workflows; auto-drafts, validation, review, and explicit issue confirmation. |
| **History** | Certificate History | Filter/search issued, drafted, voided, and replaced certificates; view/print/share/void/replace/extend. |
| **More** | Settings & Management | Institutes, Departments, Doctors, Templates & Wording, Security & App Lock, Encrypted Backup/Restore, About/License. |

---

## 3. Secondary & Modal Flows (Summary)

- **App Lock Screen:** PIN/password and biometric prompt when enabled.
- **Certificate Review & Issue Confirmation:** Full read-only summary before locking an immutable certificate.
- **Certificate PDF Preview:** Vector PDF viewer with Print, Share, and Void/Replace actions.
- **Leave Extension Picker:** Links a new Medical Leave Extension Certificate to an existing Medical Leave certificate.
- **Detail Screen Wireframes & Field Layouts:** `OPEN` (Milestone 1).

# Website Content Specification — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Target URL:** `https://dr-subzero.github.io/certq/`
- **Status:** Planning Baseline

---

## 1. Landing Page Sections

1. **Header & Navigation:**
   - Official horizontal CertQ logo (`logo.png`), links to Features, Certificates, Download, Docs, Privacy, Security.
2. **Hero Section:**
   - Headline: **CertQ — Medical Certificates, Made Simple.**
   - Subheadline: Free, ad-free, offline-first Android app for doctors, clinics, and hospitals in India.
   - Trust badges (text/iconographic, no fake stats): `100% Free & Open Source` · `Works Offline` · `Zero Tracking` · `Apache 2.0`.
   - Primary CTA: **Download CertQ** (links to verified channels only).
3. **Features Section:**
   - Institute-centric organization (multi-institute, optional departments, multiple doctors).
   - Dedicated patient records (mandatory ID marks, no Aadhaar required, historical protection).
   - Vector A4 / A5 / Legal PDFs with Unicode support, 5 letterheads, printing & sharing.
   - Encrypted password-protected local backups & welcome-screen restore.
4. **Supported Certificate Types (9 Cards/List):**
   - Lists all 9 v1.0 certificate workflows clearly.
5. **Screenshots Showcase:**
   - Reserved placeholder until real builds exist. **No mockup/AI-hallucinated UI screenshots.**
6. **Footer:**
   - `CertQ by ❤️ SuBZeRo` · Apache License 2.0 · Links to Privacy, Security, Changelog, Support, and `https://dr-subzero.github.io/`.

---

## 2. Download Section Specification

Each distribution channel is displayed as a distinct, clearly labeled option **only after publication is verified**:
- **Latest Version & Release Date**
- **Supported Android Version** (matches locked `minSdk` in M1)
- **APK File Size & SHA-256 Checksum**
- **Release Notes & Installation/Upgrade Notes** (including signing-key compatibility note between Google Play, F-Droid, and Direct/GitHub/IzzyOnDroid/Obtainium builds)

---

## 3. Privacy, Security, Docs & Support Pages

- **Privacy (`/certq/privacy`):** Mirrors [PRIVACY.md](../../PRIVACY.md) in clear public language; serves as the official Google Play Privacy Policy URL.
- **Security (`/certq/security`):** Mirrors [SECURITY.md](../../SECURITY.md), clearly explaining local-first storage, encrypted backups, and v1.0 visual vs. future cryptographic signatures.
- **Docs (`/certq/docs`):** Step-by-step guides for solo practitioners, clinics, hospitals, and backup restoration.
- **Support (`/certq/support`):** Links to GitHub Issues (once repo is public) and FAQ.

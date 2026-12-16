# Official Website Plan — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Existing Developer Site:** `https://dr-subzero.github.io/` (must remain completely intact)
- **Planned Product Subpath:** `https://dr-subzero.github.io/certq/`
- **Status:** Planning Baseline (No Website Files Modified or Published)

---

## 1. Objectives & Constraints

- Create a dedicated, static product site for CertQ under `https://dr-subzero.github.io/certq/` without altering or redesigning unrelated pages on `https://dr-subzero.github.io/`.
- **Strict Privacy & Simplicity:**
  - Static HTML/CSS/minimal accessible JS only.
  - **No analytics**, **no cookies/tracking**, **no advertising**, **no mandatory registration**.
  - Fast loading, responsive mobile-first layout, WCAG AA+ accessible navigation.
- **Visual Identity:**
  - Official CertQ icon ([`assets/branding/icon/icon.png`](../../assets/branding/icon/icon.png)) and horizontal logo ([`assets/branding/logo/logo.png`](../../assets/branding/logo/logo.png)).
  - Premium blue/cyan healthcare design matching [DESIGN_SYSTEM.md](../design/DESIGN_SYSTEM.md).
  - Attribution: `by ❤️ SuBZeRo`. Never mention "Q Apps".

---

## 2. Planned Information Architecture (`/certq/`)

| Route / Section | Purpose |
| :--- | :--- |
| `/certq/` (Landing) | Hero with horizontal logo, tagline *"Medical Certificates, Made Simple."*, key value props (Free, Offline-First, Privacy-First, India-ready), primary Download CTA. |
| `/certq/#features` | Institute-centric org model, optional departments, 9 certificate workflows, A4/A5/Legal PDFs, encrypted backup. |
| `/certq/#certificates` | Clear breakdown of all 9 dedicated certificate types. |
| `/certq/#screenshots` | Real app screenshots (populated only after UI implementation). |
| `/certq/download` (or `#download`) | Synchronized multi-channel download section (see [WEBSITE_RELEASE_LINKS.md](WEBSITE_RELEASE_LINKS.md)). |
| `/certq/privacy` | Public Privacy Policy URL (required for Google Play & user trust). |
| `/certq/security` | Local storage, PIN/Biometric lock, encrypted `.certqbackup`, v1.0 visual signature honesty. |
| `/certq/docs` | User documentation (onboarding, backup/restore, printing, institute setup). |
| `/certq/changelog` | Version history synced with `CHANGELOG.md`. |
| `/certq/support` | Issue tracker link, FAQ, and contact/support channels. |

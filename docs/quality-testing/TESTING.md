# Testing Strategy — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Initial Structure (No Tests Executed in Milestone 0)

---

## 1. Testing Scope & Responsibilities

- **Automated Unit & Integration Tests (JVM / Host):** Executed during implementation milestones (M2–M8).
- **Physical-Device & Instrumentation Tests:** **Personally executed by the developer (SuBZeRo)** on physical Android hardware. Agents must not run physical-device or connected instrumentation tests.

---

## 2. Planned Test Layers

| Layer | Target Coverage | Tools (Planned) |
| :--- | :--- | :--- |
| **Domain / Unit Tests** | All 9 certificate validation rules, date logic, leave extension linking, unique numbering, title rules (`M/s.` vs. individual), archival guards. | JUnit, Kotlin Test / Coroutines Test |
| **Database Tests** | Room DAOs, foreign keys, non-destructive archival queries, schema migrations, search queries. | Room Testing + JUnit |
| **PDF Engine Tests** | A4/A5/Legal page dimensions, text selection/content checks, Unicode rendering, letterhead/QR placement, immutable snapshot reproduction. | Android `PdfDocument` / JVM & Robolectric (where applicable) |
| **Security & Backup Tests** | PIN hashing, encrypted `.certqbackup` round-trip (export -> tamper check -> wrong password rejection -> valid restore), onboarding bypass on restore. | JUnit + Crypto unit tests |
| **UI & Accessibility Tests** | 9-step onboarding resumption, floating island nav, reduced-motion behavior on `Q` loader & nav, TalkBack content descriptions. | Compose UI Test (host/developer) |

---

## 3. Manual Physical-Device QA Checklist (Developer Scope)
- Real-device print output via Android Print Framework (A4, A5, Legal).
- PDF sharing to external viewers and verifying selectable Unicode text.
- BiometricPrompt behavior on physical fingerprint/face-unlock hardware.
- Gesture navigation insets with the floating island bottom bar.
- System "Remove animations" / reduced-motion toggle verification.
- Offline airplane-mode end-to-end verification across all 9 certificate workflows.
- Google Play pre-launch internal/closed testing track verification (12-tester / 14-day gate if personal developer account).
- Reproducible build & APK size check (<20–30 MB) prior to F-Droid / IzzyOnDroid submission.

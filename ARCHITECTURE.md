# System Architecture — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Initial Structure (Pending Technical Design Lock in Milestone 1)

---

## 1. Architectural Principles

- **Offline-First & Local-Only:** All core workflows operate without network connectivity. No cloud sync, no remote API dependencies, and no analytics/tracking SDKs.
- **FOSS & Reproducible Build Ready:** Zero Google Play Services or Firebase dependencies; Gradle configured with deterministic pinning and `dependenciesInfo` disabled for F-Droid / IzzyOnDroid compatibility (see [FOSS_COMPLIANCE.md](FOSS_COMPLIANCE.md)).
- **Clean Architecture + MVVM:** Clear separation between Presentation (Compose UI + ViewModels), Domain (Use Cases + Validation + Models), and Data (Room + DataStore + File/PDF/Crypto Services).
- **Single-Activity Jetpack Compose:** Modern declarative UI with Material 3 and unidirectional data flow (`StateFlow` / `SharedFlow`).
- **Immutability & Auditability:** Issued certificates are immutable snapshots; historical records are preserved even if doctors, institutes, or patients are archived.

---

## 2. Planned Technology Stack

| Layer / Concern | Planned Technology | Status |
| :--- | :--- | :--- |
| Language | Kotlin | Approved direction (`version OPEN`) |
| UI Framework | Jetpack Compose + Material 3 | Approved direction (`BOM version OPEN`) |
| Presentation Pattern | MVVM + StateFlow | Approved direction |
| Architecture | Clean Architecture (Presentation / Domain / Data) | Approved direction |
| Local Database | Room (SQLite) | Approved direction (`version OPEN`) |
| Preferences / Setup State | Jetpack DataStore | Approved direction (`version OPEN`) |
| Dependency Injection | Hilt | Approved direction (`version OPEN`) |
| Async / Concurrency | Kotlin Coroutines & Flow | Approved direction |
| PDF Generation | Android `PdfDocument` | Approved direction |
| Printing | Android Print Framework | Approved direction |
| Key Management | Android Keystore | Approved direction |
| QR Generation | Maintained offline QR library (e.g., ZXing `core`) | **OPEN** (Exact library selection) |
| Testing | JUnit + AndroidX / Compose / Room test libs | Approved direction (`versions OPEN`) |
| SDK Targets | `minSdk`, `targetSdk`, `compileSdk` | **OPEN** (`OD-001`) |

---

## 3. Logical Layering

```text
app / presentation (Jetpack Compose UI, Navigation, ViewModels, Custom Q Loader, Floating Nav)
        │
        ▼
domain (Use Cases, Certificate Validation Engine, Numbering Rules, Domain Models, Repository Interfaces)
        │
        ▼
data (Room DAOs & Entities, DataStore, File Storage, PdfDocument Engine, Encrypted Backup Engine, Keystore)
```

---

## 4. Planned Feature & Core Modules

> [!NOTE]
> Module boundaries (single-module with clean packages vs. Gradle multi-module) remain **OPEN** for Milestone 1.

Core functional areas:
- `core:designsystem` — Tokens, typography, floating island navigation, custom `Q` indicator.
- `core:database` — Room database, entities, DAOs, migrations.
- `core:security` — App lock (PIN/Biometric), Keystore wrapper, encrypted backup/restore.
- `core:pdf` — `PdfDocument` layout engine (A4/A5/Legal), 5 letterhead renderers, QR renderer, Print/Share adapters.
- `feature:onboarding` — 9-step resumable setup & welcome-screen restore.
- `feature:organization` — Multi-institute, optional departments, Indian medical council directory, doctors.
- `feature:patients` — Patient CRUD, search, mandatory fields, historical protection.
- `feature:certificates` — 9 dedicated certificate workflows, auto-drafts, validation, issue/void/replace.

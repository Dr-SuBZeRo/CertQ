# System Architecture — CertQ

- **Document Version:** 0.2.0
- **Owner:** SuBZeRo
- **Status:** `OD-001` Approved; `OD-002` Pending Developer Review

---

## 1. Architectural Principles

- **Offline-First & Local-Only:** All core workflows operate without network connectivity. No cloud sync, no remote API dependencies, and no analytics/tracking SDKs.
- **FOSS & Reproducible Build Ready:** Zero Google Play Services or Firebase dependencies; Gradle configured with deterministic pinning and `dependenciesInfo` disabled for F-Droid / IzzyOnDroid compatibility (see [FOSS_COMPLIANCE.md](../release-distribution/FOSS_COMPLIANCE.md)).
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
| Dependency Injection | Hilt or Manual DI | **Pending `OD-002`** ([ADR-002](../decisions/ADR-002-DEPENDENCY-POLICY.md)) |
| Async / Concurrency | Kotlin Coroutines & Flow | Approved direction (`version OPEN`) |
| PDF Generation | Android `PdfDocument` | Approved direction |
| Printing | Android Print Framework | Approved direction |
| Key Management | Android Keystore + vetted platform crypto | Approved direction (no custom crypto) |
| QR Generation | Maintained offline QR matrix library | **Pending `OD-002`** (generation only; not authenticity) |
| Testing | JUnit + AndroidX / Compose / Room test libs | Approved direction (`versions OPEN`) |
| SDK Targets | `minSdk = 26` (Android 8.0), `compileSdk = 36`, `targetSdk = 36` (Android 16) | **APPROVED** ([ADR-001](../decisions/ADR-001-SDK-TARGETS.md), 16 Dec 2026) |

---

## 3. Logical Layering

```mermaid
flowchart TB
  UI["Presentation Layer<br/>Jetpack Compose · Material 3 · ViewModels · Floating Nav · Q Loader"]
  Domain["Domain Layer<br/>9 Certificate Workflows · Validation · Numbering · Archival Guards"]
  Data["Data & Platform Layer<br/>Room (SQLite) · DataStore · PdfDocument · PrintManager · Android Keystore"]
  UI --> Domain --> Data
```

---

## 4. Planned Feature & Core Modules

> [!NOTE]
> Module boundaries (single-module with clean packages vs. Gradle multi-module) remain **OPEN** for Milestone 1B.

Core functional areas:
- `core:designsystem` — Tokens, typography, floating island navigation, custom `Q` indicator.
- `core:database` — Room database, entities, DAOs, migrations.
- `core:security` — App lock (PIN/Biometric), Keystore wrapper, encrypted backup/restore.
- `core:pdf` — `PdfDocument` layout engine (A4/A5/Legal), 5 letterhead renderers, QR renderer, Print/Share adapters.
- `feature:onboarding` — 9-step resumable setup & welcome-screen restore.
- `feature:organization` — Multi-institute, optional departments, Indian medical council directory, doctors.
- `feature:patients` — Patient CRUD, search, mandatory fields, historical protection.
- `feature:certificates` — 9 dedicated certificate workflows, auto-drafts, validation, issue/void/replace.

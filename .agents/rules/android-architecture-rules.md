---
trigger: always_on
---

# Android Architecture Rules — CertQ

- **Stack:** Kotlin, Jetpack Compose, Material 3, MVVM, Clean Architecture, Room, DataStore, Hilt, Coroutines & Flow, Android `PdfDocument`, Android Print Framework, Android Keystore.
- **Offline-First Data Flow:** Repositories must read/write local Room and DataStore sources only for core workflows. Never introduce mandatory network calls.
- **FOSS Compliance:** Never add Google Play Services, Firebase, proprietary SDKs, or closed-source analytics/crash libraries. Every runtime dependency must be FOSS-compatible (F-Droid / IzzyOnDroid) and recorded in `DEPENDENCY_REGISTER.md`.
- **Safe Database Migrations:** Never use `fallbackToDestructiveMigration()` in production builds. Every Room schema change must include an explicit tested `Migration`.
- **Immutable Issued Certificates:** Issued certificate records and their preserved PDFs must be immutable; post-issue corrections must go through Void or Replacement workflows.
- **No Unnecessary Permissions:** Do not add `INTERNET`, broad storage permissions, or unrelated device permissions unless explicitly approved.

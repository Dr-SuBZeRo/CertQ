# Dependency Register — CertQ

- **Document Version:** 0.2.0
- **Owner:** SuBZeRo
- **Policy:** Every dependency across Android runtime, build tools, IDE, and CI/CD must be tracked here. Production runtime dependencies must be **stable releases only** (no alpha/beta/RC), **100% FOSS / Apache-2.0 compatible**, and free of proprietary tracking/GMS/Firebase blobs.

---

## 1. Android Runtime & Platform Dependencies (`OD-002` — Pending Approval)

| Library | Purpose | Version | License | Official Source | Maintenance | Compatibility | Decision | Risk |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Kotlin Standard Library & Coroutines** | Core language & async flows | Pending `OD-002` (Stable) | Apache 2.0 | https://kotlinlang.org/ | Active (JetBrains) | API 26–36 | Proposed | Low |
| **Jetpack Compose BOM & Material 3** | Declarative UI & M3 components | Pending `OD-002` (Stable) | Apache 2.0 | https://developer.android.com/jetpack/compose | Active (Google AndroidX) | API 26–36 | Proposed | Low |
| **AndroidX Room** | Local SQLite ORM & migrations | Pending `OD-002` (Stable) | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/room | Active (Google AndroidX) | API 26–36 | Proposed | Low |
| **AndroidX DataStore** | Preferences & onboarding state | Pending `OD-002` (Stable) | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/datastore | Active (Google AndroidX) | API 26–36 | Proposed | Low |
| **Dagger Hilt** *(or Manual DI)* | Dependency injection | Pending DI choice (Stable) | Apache 2.0 | https://dagger.dev/hilt/ | Active (Google) | API 26–36 | **Proposed (Pending Choice)** | KSP/AGP version coupling |
| **Android `PdfDocument` & `PrintManager`** | Vector PDF rendering & printing | Platform SDK (API 26–36) | Apache 2.0 (AOSP) | https://developer.android.com/reference/android/graphics/pdf/PdfDocument | Platform Built-in | API 26–36 | Proposed | Unicode font embedding requires testing |
| **Android Keystore & `BiometricPrompt`** | Key protection & optional biometric lock | Platform + AndroidX Biometric (Stable) | Apache 2.0 | https://developer.android.com/privacy-and-security/keystore | Active (AndroidX / AOSP) | API 26–36 | Proposed | Hardware Keystore varies by OEM |
| **QR Matrix Library** *(e.g., ZXing `core` or Nayuki QR)* | Offline QR matrix generation only | Pending evaluation (Stable) | Apache 2.0 / MIT | https://github.com/zxing/zxing | Pending evaluation | JVM / API 26–36 | **Proposed (Pending Eval)** | Must not be confused with cryptographic authenticity |
| **Google Play Services / Firebase / Analytics** | Proprietary cloud/tracking | — | Proprietary | — | — | — | **Rejected** | Violates FOSS, offline-first & privacy rules |

---

## 2. Build-Tool Dependencies (Pending M1/M2 Lock)

| Library | Purpose | Version | License | Official Source | Maintenance | Compatibility | Decision | Risk |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Android Gradle Plugin (AGP)** | Android build system | Pending `OD-002` (Stable) | Apache 2.0 | https://developer.android.com/build/releases/gradle-plugin | Active (Google) | `compileSdk 36`, JDK 17+ | Proposed | Must match Gradle & Kotlin versions |
| **Gradle Wrapper** | Deterministic build runner | Pending `OD-002` (Stable) | Apache 2.0 | https://gradle.org/ | Active (Gradle Inc.) | Windows / Linux CI | Proposed | Low |

---

## 3. IDE, Agent Tooling & Release Automation

| Library | Purpose | Version | License | Official Source | Maintenance | Compatibility | Decision | Risk |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **`fwcd.kotlin`** | Kotlin language support | `0.2.36` | MIT | VS Marketplace | Active | Antigravity IDE | Installed (Global) | Low |
| **`vscjava.vscode-gradle`** | Gradle IDE support | `3.18.0` | MIT | VS Marketplace | Active | Antigravity IDE | Installed (Global) | Low |
| **`redhat.java`** | JVM language support | `1.59.0` | EPL-2.0 | VS Marketplace | Active | Antigravity IDE | Installed (Global) | Low |
| **`redhat.vscode-yaml` / `redhat.vscode-xml`** | YAML & Android XML support | `2.0.0` / `0.31.0` | EPL-2.0 | VS Marketplace | Active | Antigravity IDE | Installed (Global) | Low |
| **`davidanson.vscode-markdownlint` / `bierner.markdown-mermaid`** | Markdown lint & Mermaid preview | `0.63.1` / `1.32.1` | MIT | VS Marketplace | Active | Antigravity IDE | Installed (Global) | Low |
| **`github.vscode-github-actions`** | GitHub Actions authoring | `0.32.3` | MIT | VS Marketplace | Active | Antigravity IDE | Installed (Global) | Low |
| **`google-developer-knowledge`** | Official Google docs MCP | Plugin-managed | Google Terms | https://developers.google.com/knowledge/mcp | Active (Google) | Antigravity IDE | Installed (Global) | Queries docs only; no project PII |
| **11 Project-Local Agent Skills** | Compose/Arch/Room/M3/Motion/UI guardrails | Verified | Apache-2.0 / MIT | See [SKILLS_AND_EXTENSIONS.md](SKILLS_AND_EXTENSIONS.md) | Active | `.agents/skills/` | **Installed (Project-Local)** | Inspected & safety-scanned |

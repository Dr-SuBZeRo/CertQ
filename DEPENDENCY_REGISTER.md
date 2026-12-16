# Dependency Register — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Policy:** Every dependency across IDE, build-tools, runtime, skills, MCP, and CI/CD must be tracked here. **Zero** commercial dependencies with recurring fees without explicit approval. **Zero** non-FOSS Android runtime dependencies.

---

## 1. Build-Tool Dependencies (Planned — Versions `OPEN`)

| Name | Version | Purpose | Publisher | License | Maintenance | F-Droid Compat | Privacy Impact | Approval |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Android Gradle Plugin (AGP)** | `OPEN` | Android build system | Google | Apache 2.0 | Active | Yes | None (`dependenciesInfo` disabled) | `OPEN` |
| **Kotlin Gradle Plugin** | `OPEN` | Kotlin compilation | JetBrains | Apache 2.0 | Active | Yes | None | `OPEN` |
| **Gradle Wrapper** | `OPEN` | Deterministic build runner | Gradle Inc. | Apache 2.0 | Active | Yes | None | `OPEN` |

---

## 2. Android Runtime Dependencies (Planned — Versions `OPEN`)

| Name | Version | Purpose | Publisher | License | Maintenance | F-Droid Compat | Privacy Impact | Approval |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Jetpack Compose BOM & Material 3** | `OPEN` | Declarative UI & M3 | Google (AndroidX) | Apache 2.0 | Active | Yes | None | `OPEN` |
| **AndroidX Room** | `OPEN` | Local SQLite ORM | Google (AndroidX) | Apache 2.0 | Active | Yes | None (local only) | `OPEN` |
| **AndroidX DataStore** | `OPEN` | Local preferences / onboarding state | Google (AndroidX) | Apache 2.0 | Active | Yes | None (local only) | `OPEN` |
| **Dagger Hilt** | `OPEN` | Dependency injection | Google | Apache 2.0 | Active | Yes | None | `OPEN` |
| **Kotlinx Coroutines** | `OPEN` | Async & Flow | JetBrains | Apache 2.0 | Active | Yes | None | `OPEN` |
| **AndroidX Biometric** | `OPEN` | Optional biometric app lock | Google (AndroidX) | Apache 2.0 | Active | Yes | None (OS-local) | `OPEN` |
| **ZXing `core`** (or equivalent FOSS QR lib) | `OPEN` | Offline QR matrix generation | ZXing Authors | Apache 2.0 | Maintained | Yes | None (offline) | `OPEN` (`OD-002`) |

*Prohibited Runtime Dependencies:* `com.google.android.gms:*`, `com.google.firebase:*`, proprietary ad/analytics/crash SDKs.

---

## 3. IDE & Agent Tooling Dependencies

| Category | Name | Version | Publisher | License | Privacy Impact | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **IDE Ext** | `vscjava.vscode-gradle` | `3.17.3` | Microsoft | MIT | Standard IDE extension | Installed (Global) |
| **IDE Ext** | `redhat.java` | `1.12.0` | Red Hat | EPL-2.0 | Standard IDE extension | Installed (Global) |
| **IDE Ext** | `github.vscode-github-actions` | `0.31.5` | GitHub | MIT | Standard IDE extension | Installed (Global) |
| **MCP / Plugin** | `google-developer-knowledge` | Plugin-managed | Google | Google Terms | Queries official docs only; no project PII | Installed (Global) |
| **Agent Skills** | 7 candidate repos (see `SKILLS_AND_EXTENSIONS.md`) | `OPEN` | Various | To verify | Static markdown instructions | `OPEN` (Not Installed) |

---

## 4. Release Automation Dependencies (Planned for M2+)

| Name | Version | Purpose | Publisher | License | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **GitHub Actions (`actions/checkout`, `actions/setup-java`, `softprops/action-gh-release` or `gh`)** | `OPEN` | CI/CD build, checksums, release publishing | GitHub / OSS | MIT | `OPEN` (Planned) |
| **`ktlint` / `detekt`** | `OPEN` | Kotlin static analysis & formatting | OSS | MIT / Apache 2.0 | `OPEN` (Planned) |

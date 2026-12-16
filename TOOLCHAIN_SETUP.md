# Android Development Environment & Toolchain Audit — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Host OS:** Windows (`10.0.26200`)
- **Workspace:** `G:\SuBZeRo\CertQ`
- **Audit Date:** 2026-12-16
- **Status:** Audited (No Installations or Modifications Performed)

---

## 1. Environment Audit Results

### A. Existing Tools (Verified Installed)

| Tool / Component | Verified Version / Location | Notes |
| :--- | :--- | :--- |
| **JDK** | Eclipse Adoptium OpenJDK `17.0.20.1` (`JAVA_HOME = C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot`) | Suitable for AGP 8.x; verify AGP 9.x JDK requirements if targeting AGP 9+. |
| **Android SDK** | `ANDROID_HOME = %LOCALAPPDATA%\Android\Sdk` | Present and populated. |
| **Android Platform Tools (`adb`)** | `37.0.1-15733141` (`adb.exe` v1.0.41) | Up to date. |
| **Android Build Tools** | `35.0.0`, `36.0.0` | API 35 & 36 build tools installed. |
| **Android Platforms** | `android-35`, `android-36` | Supports Google Play's Android 16 (API 36) target requirement. |
| **Android Licenses** | `android-sdk-license` present in `licenses/` | Base SDK license accepted. |
| **Android CLI** | `1.0.16625370` (`%LOCALAPPDATA%\AndroidCLI`) | Installed. |
| **Git** | `2.53.0.windows.1` | Installed (workspace is not yet a Git repo). |
| **GitHub CLI (`gh`)** | `2.103.2` | Installed. |
| **Python** | `3.14.3` | Installed for scripting/tooling. |
| **Disk Space** | `G:` 415.16 GB free (73.12 GB used); `C:` 40.55 GB free (196.38 GB used) | Ample space on `G:`; keep Gradle caches mindful of `C:` free space. |

### B. Missing Tools (Not Found on PATH / SDK)

| Tool / Component | Purpose | Action Required (Before M2) |
| :--- | :--- | :--- |
| **Android SDK `cmdline-tools`** | `sdkmanager` / `avdmanager` CLI management | Install `cmdline-tools;latest` into `ANDROID_HOME` if CLI SDK management is needed. |
| **System Gradle (`gradle`)** | Standalone Gradle CLI | **Optional** — Android projects should use the **Gradle Wrapper (`./gradlew`)** initialized in M2. |
| **System Kotlin (`kotlinc`)** | Standalone Kotlin compiler | **Optional** — Managed by Kotlin Gradle Plugin in M2. |
| **`ANDROID_SDK_ROOT` env var** | Legacy/secondary SDK env var | Optional; `ANDROID_HOME` is already set and preferred by modern Gradle/AGP. |

### C. Outdated Tools
- None identified among the audited core tools (`adb` 37.0.1, `android-36`, `build-tools` 36.0.0, JDK 17.0.20.1, Git 2.53.0, `gh` 2.103.2 are all current).

### D. Optional Tools
- **Android Studio** (for visual Compose Preview / Layout Inspector / Profiler if desired alongside Antigravity IDE).
- **Gradle User Home on `G:`** (`GRADLE_USER_HOME` optional) if `C:` free space (40.55 GB) becomes constrained by build caches.

---

## 2. Recommended Compatible Toolchain (Proposed — `OD-014` `OPEN`)

- **JDK:** Keep Temurin **JDK 17** (`17.0.20.1`) — or evaluate JDK 21 if AGP 9.x requires it at M1/M2 lock time.
- **Compile & Target SDK:** `compileSdk = 36`, `targetSdk = 36` (already installed: `android-36`, `build-tools 36.0.0`, satisfies Google Play API 36 mandate).
- **Min SDK:** `minSdk = 26` (`OD-001` `OPEN`).
- **AGP & Kotlin:** Lock exact compatible stable versions (e.g., AGP 8.7+ / 8.9+ + Kotlin 2.1+ with Compose Compiler plugin + Gradle Wrapper 8.x) in Milestone 1.

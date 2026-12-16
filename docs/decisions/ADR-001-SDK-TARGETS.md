# ADR-001: Android SDK Targets (`OD-001`)

- **Decision ID:** `OD-001` / `ADR-001`
- **Status:** **APPROVED**
- **Approval Date:** 16 December 2026
- **Owner:** SuBZeRo

---

## 1. Approved Configuration

| Setting | Approved Value | Platform Name |
| :--- | :--- | :--- |
| **`minSdk`** | `26` | Android 8.0 (Oreo) |
| **`compileSdk`** | `36` | Android 16 |
| **`targetSdk`** | `36` | Android 16 |

---

## 2. Context & Rationale

1. **Google Play Compliance (`targetSdk = 36`):** Google Play requires new app submissions to target Android 16 (API level 36) or higher. Setting `compileSdk` and `targetSdk` to `36` aligns CertQ with current Play Console policy from day one.
2. **Local Toolchain Readiness:** The audited Windows development environment (`ANDROID_HOME`) already has `platforms/android-36` and `build-tools/36.0.0` installed.
3. **Modern Baseline (`minSdk = 26`):** Android 8.0 provides native `java.time` APIs, Adaptive Icons, improved `PdfDocument` and `PrintManager` stability, and stronger Android Keystore capabilities while covering the vast majority of active Android devices in India.

---

## 3. Compatibility Implications

- **Edge-to-Edge & Gesture Navigation:** Targeting API 36 enforces edge-to-edge behavior on Android 15/16+, which aligns with CertQ's floating island bottom navigation and window-inset handling.
- **Foreground/Storage Scoped Access:** No broad legacy storage permissions are needed; PDF sharing uses `FileProvider` and backups use Storage Access Framework (SAF).
- **Backward Compatibility:** Devices below Android 8.0 (API < 26) are not supported.

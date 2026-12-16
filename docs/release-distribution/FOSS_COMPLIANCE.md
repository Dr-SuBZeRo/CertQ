# FOSS Compliance Policy — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **License:** Apache License 2.0
- **Target Repositories:** GitHub, F-Droid Mainline, IzzyOnDroid, Obtainium

---

## 1. Core FOSS Mandates

1. **OSI/FSF-Approved License:** All first-party CertQ source code is licensed under **Apache License 2.0**.
2. **Compatible Dependencies Only:** All third-party libraries (runtime and build-time) must be Apache-2.0 compatible (e.g., Apache-2.0, MIT, BSD-2/3-Clause, ISC). Avoid GPLv3-only runtime dependencies that conflict with Apache-2.0 distribution unless explicitly reviewed.
3. **Zero Proprietary Runtime Blobs:**
   - **No** Google Play Services (`com.google.android.gms:*`)
   - **No** Firebase SDKs (`com.google.firebase:*`)
   - **No** closed-source analytics, crash reporting, or ad SDKs
   - **No** proprietary font binaries with restrictive redistribution licenses (use SIL OFL / Apache-2.0 fonts such as Noto Sans / Inter / Roboto).
4. **Zero F-Droid Anti-Features:**
   - No `Tracking`, no `Ads`, no `NonFreeNet`, no `NonFreeDep`, no `NonFreeAssets`.

---

## 2. Build & Reproducibility Rules

- Disable Google's encrypted dependency metadata block in Gradle:
  `dependenciesInfo { includeInApk = false; includeInBundle = false }`
- Use official Maven Central / Google Maven FOSS-published Jetpack/AndroidX artifacts only.
- Keep `fastlane/metadata/android/` up to date in the repository.
- Maintain APK size discipline (< 20 MB target for F-Droid, strictly < 30 MB for IzzyOnDroid).

# Release Engineering & CI/CD Architecture — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Architecture Planned (No Executable Workflows Created Yet)

---

## 1. Purpose

Define the future automated release pipeline (GitHub Actions) so CertQ builds are deterministic, verified, license-checked, and ready for multi-channel distribution.

> [!IMPORTANT]
> Executable `.github/workflows/*.yml` files must **not** be created until the Android Gradle project and signing strategy are approved.

---

## 2. Planned Release Pipeline Stages

```text
Git Tag Push (vX.Y.Z)
  │
  ├── 1. Validate Version & Tag (tag matches versionName; CHANGELOG entry exists)
  ├── 2. Run Automated Tests (JVM unit tests, Room migration tests, crypto/PDF tests)
  ├── 3. Run Static Analysis (ktlint / detekt / Android Lint)
  ├── 4. Check Dependency Licenses (verify FOSS & Apache-2.0 compatibility; no GMS/Firebase)
  ├── 5. Build Release Artifacts (APK + AAB with R8 & reproducible build flags)
  ├── 6. Sign Artifacts Securely (GitHub Actions encrypted secrets; never logged/committed)
  ├── 7. Generate SHA-256 Checksums (certq-vX.Y.Z-checksums.txt)
  ├── 8. Generate Release Notes (extracted from CHANGELOG.md / Fastlane changelog)
  ├── 9. Publish GitHub Release (Draft or Published per approval gate)
  ├── 10. Prepare F-Droid Metadata (verify fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt)
  ├── 11. Prepare IzzyOnDroid Assets (verify APK <= 30 MB & stable asset filename)
  └── 12. Update Website Release Info (trigger/PR update for dr-subzero.github.io/certq/)
```

---

## 3. Reproducible Build Considerations (F-Droid & IzzyOnDroid)

To support reproducible build verification on IzzyOnDroid and clean source builds on F-Droid:
- Pin exact Gradle, AGP, Kotlin, and dependency versions (no dynamic `+` versions).
- Disable build-time timestamps/non-deterministic metadata in `build.gradle.kts` (`vcsInfo.include = false` or deterministic flags as applicable).
- Use `dependenciesInfo { includeInApk = false; includeInBundle = false }` so Google's encrypted dependency-info block is not injected into APKs (critical for F-Droid/IzzyOnDroid).
- Document exact JDK version (e.g., Temurin 17) used for release builds.

---

## 4. Asset Naming Convention (Proposed — `OD-011` `OPEN`)

- Release Tag: `vX.Y.Z` (e.g., `v1.0.0`)
- Universal Release APK: `CertQ-vX.Y.Z-release.apk`
- Release App Bundle: `CertQ-vX.Y.Z-release.aab`
- Checksums: `CertQ-vX.Y.Z-sha256.txt`

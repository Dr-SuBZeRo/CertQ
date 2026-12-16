# Release Engineering & CI/CD Architecture — CertQ

- **Document Version:** 0.2.0
- **Owner:** SuBZeRo
- **Status:** Architecture Planned (No Executable Workflows Created Yet)

---

## 1. Purpose

Define the future automated release pipeline (GitHub Actions) so CertQ builds are deterministic, verified, license-checked, and ready for multi-channel distribution.

> [!IMPORTANT]
> Executable `.github/workflows/*.yml` files must **not** be created until the Android Gradle project and release implementation plan are approved.

## 2. Version Source and Release Reservation

OD-013 approves a global sequential positive-integer `versionCode` counter, independent of semantic `versionName`.

- The planned repository-root `version.properties` file is the single machine-readable source for `VERSION_NAME` and `VERSION_CODE`. It is not created by this documentation decision.
- The human-auditable reservation history is [VERSION_CODE_LEDGER.md](VERSION_CODE_LEDGER.md).
- Release preparation must stop if the source and ledger disagree.
- Before a release candidate build, validate that `VERSION_CODE` is positive, strictly greater than all previously reserved codes, unused, and within current Android/store limits.
- Every release-candidate reservation consumes its code permanently, even if cancelled or withdrawn. Non-release CI verification builds do not consume codes.
- An unchanged build promoted between testing tracks retains its code. A new candidate or hotfix reserves the next integer.
- All distribution channels use the same release identity and code. Do not create per-channel or per-ABI counters.
- Validate that the release tag matches `VERSION_NAME` and that a changelog entry exists.

## 3. Planned Release Pipeline Stages

```text
Git Tag Push (vX.Y.Z)
  |
  +-- 1. Read VERSION_NAME and VERSION_CODE from the authoritative version.properties
  +-- 2. Verify tag, ledger reservation, monotonicity and channel consistency
  +-- 3. Run automated tests (JVM unit, migration, crypto/PDF tests)
  +-- 4. Run static analysis (ktlint / detekt / Android Lint)
  +-- 5. Check dependency licences and FOSS policy
  +-- 6. Build unsigned/non-production verification artifacts in CI
  +-- 7. Prepare release artifact and metadata checks
  +-- 8. Generate SHA-256 checksums and release manifest
  +-- 9. Prepare release notes and channel metadata
  +-- 10. Require explicit human approval for each public release
  +-- 11. Production signing is performed locally by SuBZeRo under OD-012
  +-- 12. Publish only after local artifact verification and separate approval
```

GitHub Actions must not receive production private keys or perform production signing under the approved OD-012 model. CI success is not publication authorization.

---

## 4. Reproducible Build Considerations (F-Droid & IzzyOnDroid)

To support reproducible build verification on IzzyOnDroid and clean source builds on F-Droid:
- Pin exact Gradle, AGP, Kotlin, and dependency versions (no dynamic `+` versions).
- Disable build-time timestamps/non-deterministic metadata in `build.gradle.kts` (`vcsInfo.include = false` or deterministic flags as applicable).
- Use `dependenciesInfo { includeInApk = false; includeInBundle = false }` where supported and appropriate for the selected Android Gradle Plugin.
- Document exact JDK version used for release builds.

## 5. Asset Naming Convention (Proposed)

- Release Tag: `vX.Y.Z` (e.g., `v1.0.0`)
- Universal Release APK: `CertQ-vX.Y.Z-release.apk`
- Release App Bundle: `CertQ-vX.Y.Z-release.aab`
- Checksums: `CertQ-vX.Y.Z-sha256.txt`


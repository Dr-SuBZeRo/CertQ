# Release Security & CI/CD Controls — CertQ

- **Document Version:** 0.1.0-proposed
- **Owner:** SuBZeRo
- **Related Decisions:** `OD-011` (Approved), `OD-012` ([PROPOSED — Awaiting Approval](../decisions/OD-012-signing-key-custody.md))

---

## 1. Build Types & Signing Separation

| Build Type | Signing | Purpose | Distribution |
| :--- | :--- | :--- | :--- |
| **Debug Build** | Ephemeral Android debug key | Local development & unit/UI testing | Never distributed publicly |
| **CI Verification Build** | Unsigned or ephemeral test key | GitHub Actions build/lint/test verification | Internal CI artifact only |
| **Release Build (Production)** | Approved channel signing key (`Direct` or `Play Upload`) | Official `com.certq` releases | Published only after manual approval |

---

## 2. CI vs. Local Signing Architecture (`OD-012` Proposed)

- **Recommended Model (Option B):**
  - **GitHub Actions** runs automated tests, static analysis, FOSS dependency/license checks, and **unsigned release builds** to verify determinism and packaging. Ordinary CI jobs **never** hold production private signing keys.
  - **Local Windows Signing (`SuBZeRo`):** Production `.aab` and universal `.apk` signing occurs locally on the developer's encrypted workstation using the custodian-held keystore, followed by verification and manual upload.
- **Alternative Future Model (Option C, if CI signing is ever approved):**
  - Restrict signing to a dedicated `release` GitHub Environment requiring manual reviewer approval, triggered **only** on protected `v*.*.*` tags, never on `pull_request` or `pull_request_target`.

---

## 3. GitHub Actions Least-Privilege & Secret Hygiene

- **Workflow Permissions:** Default `permissions: contents: read` at workflow level; grant narrower write permissions only to specific release jobs if explicitly approved.
- **Untrusted PR Protection:** Never expose secrets to `pull_request` or fork workflows; pin third-party actions by full commit SHA (not mutable `@v4` tags).
- **Log & Artifact Hygiene:** Never echo signing passwords, keystore paths, or base64 secrets in logs; exclude `*.jks`, `*.keystore`, and `keystore.properties` from uploaded CI artifacts.
- **Branch & Tag Protection:** Protect `main` against force pushes and deletion; require reviewed release tags (`vX.Y.Z`) and explicit human approval before any public release.

---

## 4. Intended 11-Stage Release Artifact Pipeline

1. **Validate Source & Version:** Confirm clean `main` / tag `vX.Y.Z`, `versionName`, monotonic `versionCode`, and matching `CHANGELOG.md` entry.
2. **Run Automated Tests & Static Checks:** JVM unit tests, Room migration tests, crypto/PDF tests, Android Lint, `ktlint`/`detekt`, and FOSS license check.
3. **Build AAB & Universal APK:** Compile with R8, `dependenciesInfo` disabled, and reproducible build flags.
4. **Sign Through Approved Path:** Sign `.aab` (Play Upload Key) and universal `.apk` (Direct-Distribution Key) locally per `OD-012`.
5. **Verify Signatures & Package Identity:** Run `apksigner verify` and confirm `applicationId = com.certq` and expected certificate SHA-256 digest.
6. **Verify Version & `versionCode`:** Confirm `versionName` and strictly increasing `versionCode` match tag.
7. **Generate SHA-256 Checksums:** Produce `CertQ-vX.Y.Z-sha256.txt`.
8. **Produce Release Manifest:** Generate machine/human-readable manifest listing artifact names, versions, SHA-256 hashes, and signing identities.
9. **Prepare Release Notes & Metadata:** Sync `CHANGELOG.md` and `fastlane/metadata/android/`.
10. **Require Explicit Human Approval:** A successful CI run is **never** authorization to publish; `SuBZeRo` manually reviews and approves.
11. **Publish to Approved Channels Only:** Upload to GitHub Releases (and update verified website links); Google Play remains blocked until an eligible, verified organization account exists.

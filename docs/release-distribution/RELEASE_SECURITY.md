# Release Security & CI/CD Controls — CertQ

- **Document Version:** 0.2.0
- **Owner:** SuBZeRo
- **Related Decisions:** `OD-011` (Approved), `OD-012` (Approved — 16 December 2026)

---

## 1. Build Types & Signing Separation

| Build Type | Signing | Purpose | Distribution |
| :--- | :--- | :--- | :--- |
| **Debug Build** | Ephemeral Android debug key | Local development and tests | Never distributed publicly |
| **CI Verification Build** | Unsigned or ephemeral test key | Build, lint, test and packaging verification | Internal CI artifact only |
| **Production Release Build** | Channel-specific production key | Official `com.certq` releases | Published only after manual approval |

## 2. Approved CI and Local Signing Architecture — Option B

- GitHub Actions runs automated tests, static analysis, FOSS dependency/license checks and unsigned/non-production verification builds.
- Ordinary CI, pull-request workflows, fork workflows and third-party actions do not receive production private keys.
- Production AAB and universal APK signing is performed locally by SuBZeRo using the correct channel-specific key.
- Play Upload and Direct-Distribution keys are separate. F-Droid manages its repository signing identity.
- A successful CI run is not authorization to sign or publish a public release.
- Any future proposal to move production signing into a protected GitHub Environment requires a new security review and explicit developer approval; it is not authorized by OD-012.

## 3. GitHub Actions Least-Privilege Controls

- Set workflow permissions to `contents: read` by default.
- Grant additional permissions only to a specific job when required and explicitly reviewed.
- Never expose secrets to `pull_request`, `pull_request_target`, fork workflows or untrusted build scripts.
- Pin third-party actions by full commit SHA and review updates.
- Protect `main` against force pushes/deletion and require reviewed changes.
- Use reviewed, immutable release tags `vX.Y.Z`; tag creation alone does not authorize publication.
- Exclude keystores, signing properties, passwords and secret material from logs and uploaded artifacts.
- Review workflow permissions, dependencies, artifacts and logs before accepting a release candidate.

## 4. Intended Release Verification Pipeline

1. Validate clean source, reviewed commit and release tag.
2. Confirm semantic version, monotonic `versionCode` and matching changelog.
3. Run automated tests, static analysis, Android Lint and dependency/license checks.
4. Build the AAB and universal APK in the approved local release environment.
5. Sign each artifact with its channel-specific key.
6. Verify APK/AAB signatures and certificate fingerprints using appropriate Android signing tools.
7. Verify package identity `com.certq`, version name and version code.
8. Generate SHA-256 checksums for each distributable artifact.
9. Generate a release manifest containing artifact names, sizes, versions, Git tag/commit, checksums and public signing-certificate fingerprints.
10. Review release notes, metadata, FOSS compliance and channel-specific requirements.
11. Require explicit human approval before any upload or public publication.

A CI success status, signed artifact, checksum or tag is not independently a publication approval.

## 5. Backup and Incident Recovery Release Gates

Before v1.0 release:

- Demonstrate encrypted backup restore after uninstall/reinstall without the old signing key or old device.
- Demonstrate that restore stages and validates all content before transactional replacement.
- Test wrong passphrase, corrupt archive, incompatible schema and interrupted restore; verify that failures preserve existing local data.
- Verify that a backup does not depend solely on Android Keystore-bound secrets.
- Document that data backup recovery and APK signing identity recovery are separate.
- Document direct-key loss/compromise migration, including the possibility of uninstall/reinstall and the requirement to verify backup plus passphrase before uninstall.
- Test recovery of each locally held signing key from offline encrypted backups and verify its public certificate fingerprint.

## 6. Release Authorization Boundary

OD-012 approves the architecture only. It does **not** authorize:

- Production key generation or import.
- Production keystore creation or signing configuration.
- Adding signing secrets to GitHub.
- Production signing or release builds.
- Uploading or publishing APK/AAB artifacts.
- Automatic release publication.

Each of these requires the relevant later milestone and explicit developer authorization. Public releases remain manually approved under OD-011.

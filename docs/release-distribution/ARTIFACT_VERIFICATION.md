# Artifact Verification & Integrity Policy — CertQ

- **Document Version:** 0.2.0
- **Owner:** SuBZeRo
- **Application ID:** `com.certq`
- **Related Decision:** `OD-012` (Approved — 16 December 2026)

---

## 1. What Verification Proves (and Does Not Prove)

- SHA-256 checksums detect file changes relative to a trusted checksum value; a checksum published alongside an untrusted artifact does not independently authenticate the publisher.
- APK signatures identify the signing certificate and allow Android to enforce update-signature continuity.
- APK signatures do not verify a doctor's medical registration, clinical accuracy or the authenticity of an issued medical certificate.
- Public certificate fingerprints may be published in the release manifest. Never publish private key material.

## 2. Pre-Release Verification

Before manual release approval:

1. Verify APK signatures with `apksigner verify --verbose --print-certs` and compare the public certificate SHA-256 fingerprint against the separately maintained trusted fingerprint for that distribution channel.
2. Verify AAB signing with the appropriate bundle/signing verification tooling and compare against the expected Play Upload certificate fingerprint.
3. Verify package identity is `com.certq`, and check version name and monotonically increasing version code.
4. Generate SHA-256 checksums for every distributable artifact and independently re-check the generated values.
5. Confirm artifact filenames, sizes, channel identity and source tag/commit.
6. Confirm the direct-distribution APK is not mislabeled as an F-Droid-signed artifact.
7. Keep the Play AAB and direct APK signing identities distinct.

## 3. Release Manifest

Each release manifest should include:

- `versionName` and `versionCode`
- Git tag and commit SHA
- Artifact filenames and byte sizes
- SHA-256 checksums
- Distribution channel and signing identity
- Public signing-certificate SHA-256 fingerprint
- Build/verification status and release date

The manifest must never include private keys, keystore contents, passwords or secret values.

## 4. End-User Verification and Channel Switching

Users can compare the downloaded artifact's checksum against a checksum obtained from a trusted CertQ release source and inspect its signing certificate fingerprint. Android enforces signature continuity during normal in-place updates.

Switching among Play, F-Droid and direct-distribution channels may require uninstall/reinstall because the channels use different signing identities. Users must export a valid encrypted `.certqbackup` and retain its passphrase before uninstalling, then install the intended channel build and restore.

A checksum does not replace a trusted signing identity. A backup does not bypass Android's signature verification or transfer signing-key continuity.

# Artifact Verification & Integrity Policy — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Application ID:** `com.certq`

---

## 1. What Verification Proves (and What It Does NOT Prove)

> [!IMPORTANT]
> Clear security boundaries are mandatory across all CertQ documentation and user guidance:
> - **SHA-256 checksums alone** verify file download integrity (no corruption/tampering since the checksum file was published), **not** publisher authenticity unless the checksums come from a trusted channel or verified signature.
> - **APK signatures** verify that an APK was signed by a specific developer/repository key and matches prior installs from that channel.
> - **APK signatures do NOT verify** a doctor's medical registration, clinical accuracy, or the authenticity of an issued medical certificate.

---

## 2. Pre-Release Verification Commands (For Future M8 Builds)

Before any release is approved for publication:
1. **Verify APK Signature & Cert Digest:**
   - `apksigner verify --verbose --print-certs CertQ-vX.Y.Z-release.apk`
   - Confirm the signing certificate SHA-256 fingerprint matches the documented CertQ Direct-Distribution Key fingerprint.
2. **Verify Package Identity & Version:**
   - Confirm `package: name='com.certq'`, `versionName`, and monotonic `versionCode` via `aapt2 dump badging`.
3. **Verify SHA-256 Checksums:**
   - Generate and verify `CertQ-vX.Y.Z-sha256.txt` against all `.apk` and `.aab` artifacts.
4. **Verify FOSS & Size Constraints:**
   - Confirm zero GMS/Firebase classes and universal APK size within F-Droid / IzzyOnDroid limits (`<= 30 MB`).

---

## 3. Release Manifest Format (Proposed)

Each release will include a manifest identifying:
- `versionName` and `versionCode`
- Git tag and commit SHA
- Artifact filenames and byte sizes
- `SHA-256` checksums
- Signing identity per artifact (`Direct-Distribution Key` vs. `Play Upload Key`)
- Published signing certificate SHA-256 fingerprint (public fingerprint only — never private key material)

---

## 4. End-User Upgrade & Verification Guidance

Users on GitHub Releases, Obtainium, and IzzyOnDroid can verify update continuity by checking that:
1. The downloaded APK's `SHA-256` matches `CertQ-vX.Y.Z-sha256.txt`.
2. The APK's signing certificate fingerprint matches the previously installed `com.certq` build (Android enforces this automatically during updates).
3. Users switching between **Google Play**, **F-Droid**, and **Direct/IzzyOnDroid/Obtainium** must export an encrypted `.certqbackup`, reinstall from the new channel, and restore.

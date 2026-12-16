# Signing-Key Custody & Compromise Recovery — CertQ

- **Document Version:** 0.2.0
- **Owner:** SuBZeRo
- **Application ID:** `com.certq`
- **Related Decisions:** `OD-011` (Approved), `OD-012` (Approved — 16 December 2026)

---

## 1. Separate Signing Identities

| Channel | Artifact | Signing Identity | Custodian | Upgrade / Policy Notes |
| :--- | :--- | :--- | :--- | :--- |
| **Google Play Store** | Signed `.aab` | Google Play App Signing Key + separate Play Upload Key | Google (App Signing) / SuBZeRo (Upload Key) | Publication blocked until an eligible, verified organization developer account exists. |
| **GitHub Releases, Website, Obtainium** | Universal `.apk` | CertQ Direct-Distribution Key | SuBZeRo | Same signing identity across these direct channels enables in-place updates. |
| **F-Droid Mainline** | Source build | F-Droid repository signing key | F-Droid | F-Droid builds from source and signs its own repository artifacts. |
| **IzzyOnDroid** | Universal `.apk` from GitHub Releases | CertQ Direct-Distribution Key | SuBZeRo | Subject to current intake, metadata, size and verification requirements. |

## 2. Approved Custody Controls

1. Generate production keys locally only after separate explicit authorization.
2. Store keystores on an encrypted Windows volume outside `G:\SuBZeRo\CertQ`.
3. Maintain at least two offline encrypted backups in separate physical locations.
4. Store passwords and recovery material separately in a separately protected offline password vault.
5. Restrict production-key access to SuBZeRo.
6. Never store keys, passwords, base64 key material or signing secrets in Git, CI logs, ordinary project folders, prompts or chat.
7. Never expose production keys to ordinary GitHub Actions, pull-request or fork workflows.
8. Keep Play Upload and Direct-Distribution keys, backup material and access paths separate.
9. Do not keep temporary plaintext keystore copies after the authorized signing operation; use a controlled temporary location and verify its cleanup.

## 3. Backup Restoration Is Independent of Signing-Key Recovery

The encrypted `.certqbackup` is a data-recovery mechanism, not a signing-key backup and not an Android signature migration mechanism.

The backup design and implementation must ensure:

- The archive includes the database, issued PDF bytes, signatures, logos, letterheads/templates, settings, numbering state and required version/schema metadata.
- The archive is independently decryptable with its user passphrase and does not require the old APK signing key, old installation, old device or an online service.
- The restore flow validates authentication, archive integrity, schema/version compatibility and required contents before changing local data.
- Restore stages the complete payload first and commits replacement transactionally. Any failure must preserve the pre-existing local database and files without partial overwrite.
- The restore process works after uninstall/reinstall and is tested on a clean installation; cross-device restore is tested where supported.
- The user keeps the backup file and passphrase separately. There is no recovery backdoor if the passphrase is lost.
- A recovery test explicitly demonstrates that restore succeeds without access to the old signing keystore or old device.

Do not generate a backup that depends on Android Keystore-only secrets as its sole decryption key. Device-bound secrets may protect local app data, but must not make the portable backup unusable on a replacement installation/device.

## 4. Signing-Key Loss or Compromise Runbooks

| Scenario | Required response |
| :--- | :--- |
| **Direct key suspected compromised** | Stop distribution of affected artifacts; preserve evidence; publish an incident notice through trusted channels; notify relevant repositories/providers; treat the private key as compromised. Do not assume changing its password restores trust. |
| **Direct key lost** | Check both offline encrypted backups and validate the recovered keystore and public certificate fingerprint before use. If no valid copy exists, a replacement signing identity will not normally update existing installs in place. |
| **Direct key replaced after loss/compromise** | Publish clear migration instructions. Users must first ensure they have a valid `.certqbackup` and passphrase, then uninstall the old app if Android rejects the new signing identity, install the replacement-signed app and restore the backup. Explain that uninstall may erase app-private data; never instruct users to uninstall before confirming backup availability. |
| **Google Play Upload Key lost/compromised** | Generate a replacement upload key and request an upload-key reset through Google's supported Play Console process. This does not replace the Google-managed Play App Signing key. |
| **Play App Signing Key issue** | Follow Google's supported key-upgrade/incident process. Do not claim the developer can freely replace the app-signing identity. |
| **F-Droid repository signing issue** | Follow F-Droid's repository-maintainer recovery process; this key is not controlled by CertQ. |
| **GitHub Actions secret exposure** | Revoke the exposed secret, inspect logs/artifacts and workflow history, determine whether private key material was exposed, and invoke the relevant key-compromise runbook. |
| **Wrongly signed or invalid artifact published** | Stop distribution, remove or quarantine the artifact where possible, publish a correction notice, rebuild from a reviewed source tag, verify package identity/signature/checksum, and issue a corrected artifact only after manual approval. |

### Critical Android upgrade limitation

Android normally requires an update to be signed by the same signing identity as the installed application, subject to supported signing-lineage mechanisms. A replacement direct-distribution key must therefore be assumed **not** to support in-place updates unless a specific, supported lineage mechanism is implemented and tested for every relevant distribution channel.

A `.certqbackup` can preserve and restore user data across a reinstall, but it cannot make Android accept a mismatched APK signature. Never promise seamless key migration. Users must have a valid backup and its passphrase before uninstalling.

## 5. Recovery Acceptance Criteria Before v1.0

- [ ] Export a complete encrypted `.certqbackup`.
- [ ] Verify backup authentication and integrity before restore.
- [ ] Restore successfully after uninstall/reinstall without the old signing key or old device.
- [ ] Test restore onto a clean installation and a second compatible device where supported.
- [ ] Simulate wrong passphrase, corrupted archive, unsupported newer schema, insufficient storage and interrupted restore.
- [ ] Confirm every failed restore leaves pre-existing local data intact.
- [ ] Confirm restored issued PDFs match the original stored bytes.
- [ ] Document user-facing backup-before-uninstall and key-compromise migration instructions.
- [ ] Test signing-key recovery from each offline backup and compare its public certificate fingerprint with the documented fingerprint.

No production keys have been generated. These are release-readiness requirements, not evidence that implementation or testing has already occurred.

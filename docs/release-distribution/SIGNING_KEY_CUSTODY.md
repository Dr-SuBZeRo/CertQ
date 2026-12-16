# Signing-Key Custody & Compromise Recovery — CertQ

- **Document Version:** 0.1.0-proposed
- **Owner:** SuBZeRo
- **Application ID:** `com.certq`
- **Related Decisions:** `OD-011` (Approved), `OD-012` ([PROPOSED — Awaiting Approval](../decisions/OD-012-signing-key-custody.md))

---

## 1. Separate Signing Identities (`OD-011`)

| Channel | Artifact | Signing Identity | Custodian | Upgrade / Policy Notes |
| :--- | :--- | :--- | :--- | :--- |
| **Google Play Store** | Signed `.aab` | **Play App Signing Key** (end-user APKs) + **Play Upload Key** (`.aab` upload) | Google (App Signing) / `SuBZeRo` (Upload Key) | **Blocked** until an eligible, verified organization developer account exists. Upload key is resettable without affecting Play users. |
| **GitHub Releases, Website, Obtainium** | Universal `.apk` | **CertQ Direct-Distribution Key** | `SuBZeRo` | Same key across all direct releases enables seamless in-place upgrades. |
| **F-Droid (Mainline)** | Source tarball / Git tag | **F-Droid Repository Signing Key** | F-Droid Build Server | F-Droid compiles from source and signs with its own key. Direct-distribution APK is **not** the F-Droid artifact. Must verify Fastlane metadata, reproducible build flags, and clean source tags before submission. |
| **IzzyOnDroid** | Universal `.apk` (from GitHub Releases) | **CertQ Direct-Distribution Key** | `SuBZeRo` | Consumes developer-signed GitHub Release APKs; performs VirusTotal, tracker scan, Fastlane metadata check, and optional reproducible-build verification (`<= 30 MB` soft APK limit). |

---

## 2. Custody & Storage Comparison (Windows Developer Environment)

| Option | Security | Practicality | Recommendation |
| :--- | :--- | :--- | :--- |
| **Plaintext keystore in project folder / cloud drive** | Unacceptable | High risk of Git/cloud leak | **Prohibited** |
| **Encrypted local volume (BitLocker / VeraCrypt) + 2 Offline Encrypted Backups + Separate Password Vault** | High | Practical for solo maintainer (`SuBZeRo`) | **Recommended (`OD-012` Option B)** |
| **Hardware Security Module / YubiKey PIV** | Very High | Complex Android `apksigner` PKCS#11 setup | Optional future upgrade |

### Mandatory Custody Controls
1. **Generation & Primary Storage:** Generate production keystores locally on an encrypted Windows volume (e.g., BitLocker-protected drive or mounted VeraCrypt container) **outside** `G:\SuBZeRo\CertQ`.
2. **Access Authorization:** Only `SuBZeRo` is authorized to access production keystores.
3. **Offline Encrypted Backups:** Maintain at least **two** offline encrypted copies (e.g., two separate encrypted USB drives stored in different physical locations).
4. **Separation of Material:** Store keystore files, strong unique keystore/key passwords, and recovery codes in **separate** locations (e.g., keystore on encrypted USB; passwords in an offline encrypted password manager such as KeePassXC with a separate master passphrase).
5. **No Secrets in VCS/Logs/Prompts:** Never place private keys, keystores, passwords, or base64 blobs in Git, `.gitignore`-bypassed files, build logs, Antigravity prompts, or chat.
6. **Temporary Copy Hygiene:** If a keystore is temporarily copied to a signing working directory, securely delete it immediately after signing.

---

## 3. Compromise, Loss & Recovery Procedures

| Scenario | Impact | Actionable Procedure |
| :--- | :--- | :--- |
| **1. Direct-distribution key suspected compromised** | Attacker could sign malicious `com.certq` updates. | 1. Immediately revoke/yank affected GitHub Releases and post a security advisory.<br>2. Generate a new Direct-Distribution Key.<br>3. Instruct users to export an encrypted `.certqbackup`, uninstall the old APK, install the newly signed APK, and restore `.certqbackup`.<br>4. Notify IzzyOnDroid / Obtainium channels. |
| **2. Google Play Upload Key lost or compromised** | Cannot upload new `.aab` until reset; existing Play users unaffected. | 1. Generate a new Upload Key locally.<br>2. Request Upload Key Reset via Google Play Console Support using the new public certificate.<br>3. Continue Play updates once Google confirms reset. |
| **3. Play App Signing Key issue** | Managed by Google; cannot be self-rotated. | Contact Google Play Support immediately; follow Google's incident/migration guidance (new `applicationId` may be required in extreme cases). |
| **4. Signing-key backup loss (primary intact)** | Single point of failure remaining. | Immediately re-verify primary keystore integrity and create fresh redundant offline encrypted backups. |
| **5. GitHub Actions secret exposure** | Any secret in CI could be compromised. | 1. Immediately revoke/rotate exposed secret in GitHub Settings.<br>2. Audit workflow run logs & artifacts.<br>3. Treat exposed key as compromised (follow Scenario 1 or 2). |
| **6. Accidental publication of incorrectly signed APK** | Updates fail signature check or mismatch channel. | Immediately delete/unpublish the mis-signed release asset, document the incident, and publish a corrected release with verified signature & checksums. |
| **7. Release artifact with invalid checksum or signature** | Integrity failure / potential tampering. | Do not distribute; quarantine/delete artifact, rebuild from clean tag, re-verify `apksigner verify` + `sha256sum`, and re-generate manifest. |
| **8. Signing-key rotation & user migration** | Android rejects in-place upgrades with mismatched signing certs. | Communicate clearly on GitHub Releases & website; rely on CertQ's encrypted `.certqbackup` export/restore so users retain all certificates/records across reinstall. |

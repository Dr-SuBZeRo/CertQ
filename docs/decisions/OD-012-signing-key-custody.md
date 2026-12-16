# Decision Record: OD-012 — Signing-Key Custody & Release Security

- **Decision ID:** `OD-012`
- **Decision Status:** **APPROVED**
- **Approval Date:** **16 December 2026**
- **Owner:** SuBZeRo
- **Application ID:** `com.certq`
- **Related Approved Decision:** `OD-011` (Both AAB & APK, Universal APK, Separate signing arrangements, Semantic versioning, GitHub Actions + local builds, Manual approval for every release)

---

## 1. Decision

Approve **Option B — Separate Signing Identities + Offline-Backed Local Key Custody** as CertQ's v1.0 baseline, subject to the mandatory backup-restoration and signing-key compromise recovery controls in this record.

## 2. Approved Signing Architecture

1. **Google Play:** Google Play App Signing (Google-managed app-signing key) plus a separate Play Upload Key held by SuBZeRo. Google Play publication remains **blocked** until an eligible, verified organization developer account exists.
2. **Direct distribution:** A dedicated CertQ Direct-Distribution APK Signing Key for GitHub Releases, the official website, Obtainium and IzzyOnDroid, maintaining one signing identity across these direct channels.
3. **F-Droid Mainline:** F-Droid builds from source and signs the distributed APK with its repository signing key. The developer-signed direct APK is not the F-Droid artifact.
4. **IzzyOnDroid:** Use the developer-signed direct-distribution APK from GitHub Releases, subject to current repository intake, metadata and verification requirements.

Signing identities, private key material, backup material and access paths must remain separate by channel. A Play Upload Key must never be reused as the Direct-Distribution Key.

## 3. Approved Custody and Backup Controls

- Generate production signing keys locally only when a later milestone explicitly authorizes key generation.
- Keep production keystores on an encrypted Windows volume outside the Git repository.
- Maintain at least two offline encrypted backups in separate physical locations.
- Keep passwords and recovery material separate from keystore files, in a separately protected offline password vault.
- Restrict access to SuBZeRo.
- Never put private keys, keystores, passwords, base64 key material or signing secrets in Git, CI logs, Antigravity prompts, chat or ordinary project folders.
- Do not expose production signing keys to ordinary GitHub Actions jobs, pull-request workflows or fork workflows.

## 4. Approved CI and Production Signing Model

- GitHub Actions may run tests, static analysis, license/dependency checks, unsigned or non-production verification builds and artifact checks.
- Production AAB and universal APK signing is performed locally by SuBZeRo using the relevant channel-specific key.
- Verify signatures, package identity, version, signing-certificate fingerprint and SHA-256 checksums before release.
- Generate a release manifest recording artifact names, versions, commit/tag identity, hashes and public signing-certificate fingerprints.
- Every public release requires explicit human approval. Successful CI is not authorization to publish.
- No automatic public publishing is authorized.

## 5. Mandatory Backup Restoration and Key-Compromise Recovery

The encrypted `.certqbackup` format must be independently restorable after application uninstall/reinstall and must not depend on the old APK signing key, old installation, old device or an unavailable online service.

Before production release readiness, the implementation and release documentation must demonstrate and document:

1. Export of a password-protected backup containing the supported user data and required local assets.
2. Restoration onto a clean installation, including after uninstall/reinstall and, where supported, onto a different compatible Android device.
3. Validation and staging of the complete backup before replacing existing local data.
4. Transactional restore behavior: any validation, authentication, migration or write failure must leave existing local data intact, with no partial restore.
5. A recovery test proving that backup decryption and restoration work without the old signing keystore or old device.
6. Clear user instructions for preserving the backup and its passphrase separately.

**Signing-key compromise or loss is a separate incident from backup restoration.** A backup restores CertQ data; it does not restore Android's ability to accept updates signed by a different key.

If the Direct-Distribution Key is lost or compromised, Android normally rejects an APK signed with a replacement certificate as an in-place update. The documented recovery path must therefore explain that users may need to install a separately signed replacement after uninstalling the previous app, then restore their independently created `.certqbackup`. Do not promise seamless migration or automatic data transfer across that signature boundary. Warn users to verify that a valid backup and its passphrase are available before uninstalling. Any alternative migration path must be technically validated and must not weaken Android signature checks.

For a suspected compromise: stop distribution of affected artifacts, preserve evidence, publish an incident notice through trusted channels, assess which signing identity was exposed, notify affected distribution providers, and follow the channel-specific replacement/recovery procedure. Treat an exposed private key as compromised; merely changing its password does not restore trust.

- **Play Upload Key:** Request an upload-key reset through Google Play's supported process; this does not change the Play App Signing identity.
- **Play App Signing Key:** Follow Google's supported incident and key-upgrade process; do not claim the developer can freely replace it.
- **Direct-Distribution Key:** Treat as a continuity-critical identity. A replacement key breaks normal in-place upgrade compatibility for existing installs unless Android/provider-supported signing lineage mechanisms are available and validated for the specific distribution path. Do not assume such support.
- **F-Droid repository key:** Follow F-Droid's repository-maintainer recovery process; it is not the developer's direct key.

## 6. Risks and Trade-Offs

- Local production signing is less convenient than cloud signing but keeps long-lived private keys out of routine CI.
- Loss of the direct key can disrupt update continuity and require a user-managed reinstall and backup restore.
- Offline revocation/notification cannot guarantee that every installed copy immediately learns of a compromised key.
- Encrypted backups are only useful if users retain both the backup file and its passphrase.

## 7. Deferred Work and Release Gates

This approval does **not** authorize key generation, keystore creation/import, production signing configuration, GitHub secret configuration, APK/AAB production builds, or public publishing.

Before any production key generation, prepare a separate execution plan and obtain explicit authorization. Before v1.0 release, complete backup restore testing, recovery runbooks, artifact verification and channel-specific distribution checks.

## 8. Approval Record

- **Decision:** Option B approved, subject to mandatory backup restoration and signing-key compromise recovery documentation.
- **Approved by:** SuBZeRo
- **Approval date:** 16 December 2026
- **Production key generation:** Not authorized.
- **Production signing configuration:** Not authorized.
- **Public release/publishing:** Not authorized by this decision.

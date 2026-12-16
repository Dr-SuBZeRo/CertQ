# Decision Record: OD-012 — Signing-Key Custody & Release Security

- **Decision ID:** `OD-012`
- **Decision Status:** **PROPOSED — AWAITING DEVELOPER APPROVAL**
- **Approval Date:** *(Pending — leave blank until approved)*
- **Owner:** SuBZeRo
- **Application ID:** `com.certq`
- **Related Approved Decision:** `OD-011` (Both AAB & APK, Universal APK, Separate signing arrangements, Semantic versioning, GitHub Actions + local builds, Manual approval for every release)

---

## 1. Options Considered

| Option | Description | Assessment |
| :--- | :--- | :--- |
| **Option A — Single Shared Key + Always-Present CI Secret** | Use one keystore for both Play Upload and Direct Distribution, stored continuously in GitHub Actions repository secrets. | **Rejected.** Compromise or rotation of Play Upload key risks impacting direct-distribution users; broad CI secret exposure increases blast radius. |
| **Option B — Separate Signing Identities + Local-Only Custody (CI Builds & Verifies, Local Signs Releases)** | Maintain separate keys per channel (`Play Upload Key`, `Direct Distribution Key`, `F-Droid Server Key`, `Play App Signing Key`). Generate & store production keystores exclusively on encrypted local/offline media under `SuBZeRo` custody. GitHub Actions builds/tests/verifies unsigned/debug artifacts; production signing happens locally or in a strictly gated manual release step. | **Recommended (Primary).** Eliminates long-lived private signing keys from ordinary CI runners while keeping `OD-011` local + CI workflow clean. |
| **Option C — Separate Signing Identities + Protected GitHub Environment Secret** | Same key separation as Option B, but inject encrypted keystore into a `release` GitHub Environment requiring manual reviewer approval and tag-only triggers. | **Secondary / Future Option.** Viable only if future automation requires cloud signing; still requires strict Environment protection and zero PR access. |

---

## 2. Recommended Approach

Adopt **Option B (Separate Signing Identities + Offline-Backed Local Key Custody)** as the baseline for CertQ v1.0:
1. **Separate Signing Arrangements (`OD-011`):**
   - **Google Play:** Play App Signing (Google-managed app-signing key) + separate **Play Upload Key** (`SuBZeRo` custody). *Blocked until an eligible, verified organization developer account exists.*
   - **Direct Distribution (GitHub Releases, Official Website, Obtainium):** Dedicated **CertQ Direct-Distribution APK Signing Key** (`SuBZeRo` custody).
   - **F-Droid (Mainline):** Source-built by F-Droid build servers and signed with **F-Droid's repository key** (not the direct-distribution APK).
   - **IzzyOnDroid:** Consumes developer-signed APKs from GitHub Releases (signed with the **Direct-Distribution Key**) and verifies reproducible builds against source tags.
2. **Local Production Signing + CI Build/Verification:**
   - GitHub Actions runs tests, static analysis, license checks, and **unsigned/non-production verification builds** on PRs and tags—never holding production private keys in ordinary CI jobs.
   - Production AAB and universal APK signing is performed locally by `SuBZeRo` using `keytool` / `apksigner` / `jarsigner` (or Gradle local signing config outside VCS), followed by signature verification, `SHA-256` checksum generation, release manifest creation, and manual upload/publication approval.
3. **Offline Encrypted Custody:**
   - Store keystores on an encrypted local volume + at least **two** offline encrypted backups (e.g., encrypted USB drives / offline encrypted archive), with strong unique passwords stored in an **offline password manager** physically/logically separated from the keystore files.

---

## 3. Security Rationale

- **Zero Long-Lived CI Key Exposure:** Ordinary CI jobs, PRs, and third-party GitHub Actions never have access to production private keys.
- **Blast-Radius Isolation:** If the Play Upload Key is lost or compromised, Google Play Console supports Upload Key reset without affecting GitHub/IzzyOnDroid/Obtainium users.
- **Auditability & Manual Gate:** Enforces `OD-011`'s requirement for manual human approval before any public release.

---

## 4. Risks & Trade-Offs

- **Manual Release Step:** Local signing requires `SuBZeRo` to run the documented signing & checksum verification step on Windows before publishing; slightly slower than one-click CI auto-publish, which is an intentional safety trade-off.
- **Direct Key Permanence:** Losing or compromising the Direct-Distribution Key affects in-place upgrades for GitHub/Obtainium/IzzyOnDroid users (see [SIGNING_KEY_CUSTODY.md](../release-distribution/SIGNING_KEY_CUSTODY.md)).

---

## 5. Recovery Implications

- **Play Upload Key:** Recoverable via Google Play Support upload-key reset without breaking Play Store user updates.
- **Play App Signing Key:** Managed by Google; cannot be rotated by the developer without Play Store intervention/new app listing.
- **Direct-Distribution Key:** **Irreplaceable** for in-place upgrades on existing installs; loss or compromise requires key rotation with user uninstall/reinstall migration (preserve local data via encrypted `.certqbackup` export/restore!).
- **F-Droid Key:** Managed by F-Droid infrastructure.

---

## 6. Outstanding Questions (Before Key Generation)

1. Confirm **Option B (local production signing, CI builds/verifies unsigned)** vs. **Option C (gated GitHub Environment signing)** for M8 release execution.
2. Confirm **Google Play Organization Developer Account** timeline (`OD-010` — Play release remains blocked until verified).
3. Confirm **IzzyOnDroid** reproducible-build and `<= 30 MB` universal APK compliance once M2/M5 builds exist.
4. Confirm exact **Android Keystore / `.jks` vs. PKCS12 (`.p12`)** keystore format preference when generating keys in M8 (PKCS12 is standard in modern JDK 17 `keytool`).

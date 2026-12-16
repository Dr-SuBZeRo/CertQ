# Multi-Channel Distribution Strategy — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Proposed Application ID:** `com.certq`
- **License:** Apache License 2.0
- **Status:** Planning Baseline (No Repositories Created or Stores Submitted)

---

## 1. Target Distribution Channels

CertQ is planned for synchronized distribution across **six channels**, all sharing the same application ID (`com.certq`), consistent `versionCode`/`versionName`, and unified release notes:

| Channel | Distribution Format | Signing Model | Primary Audience | Status |
| :--- | :--- | :--- | :--- | :--- |
| **GitHub Releases** | Signed APK (+ optional AAB archive) + `.sha256` | Developer Direct Signing Key | Power users, verifiers, Obtainium, IzzyOnDroid | Planned |
| **Google Play Store** | Signed AAB (`.aab`) | Play App Signing + Upload Key | Mainstream Android users in India | **Blocked** (pending eligible verified organization account) |
| **F-Droid (Mainline)** | Built from source by F-Droid (`fdroiddata`) | F-Droid Repository Key | Privacy/FOSS users | Planned |
| **IzzyOnDroid** | Developer-signed APK fetched from GitHub Releases | Developer Direct Signing Key | FOSS users wanting developer-signed builds | Planned |
| **Obtainium** | Tracks official GitHub Releases URL directly | Developer Direct Signing Key | Direct-update users without app stores | Planned |
| **Official Website** | `https://dr-subzero.github.io/certq/` (links to verified channels) | Links only (or verified GitHub Release assets) | Practitioners discovering CertQ online | Planned |

---

## 2. Channel-Specific Requirements

### 2.1 GitHub (Public Source Repository & Releases)
- **License:** Apache License 2.0 (`LICENSE` at repo root).
- **Contents:** Complete source code, `README.md`, `CHANGELOG.md`, `SECURITY.md`, documentation, and Fastlane metadata.
- **Releases:** Semantic version tags (`vX.Y.Z`), release notes, signed APK(s), AAB archival where appropriate, and `SHA-256` checksum files (`certq-vX.Y.Z-checksums.txt`).
- **Community & Governance:** Issue templates, security vulnerability reporting policy, reproducible release process.
- **Constraint:** Do not create or publish the GitHub repository without explicit developer approval.

### 2.2 Google Play Store
- **Package & Build:** `com.certq`, Android App Bundle (`.aab`), Play App Signing + Upload Key.
- **Target API Compliance:** Per current Google Play policy, **new apps must target Android 16 (API level 36) or higher** (existing apps target API 35+).
- **Account Type & Testing Gate:**
  - *Personal Developer Account (newly created):* Requires **closed testing with at least 12 opted-in testers for 14 continuous days** before production access is unlocked.
  - *Organization Developer Account:* Different verification rules apply; document exact account type before submission (`OD-010` `OPEN`).
- **Mandatory Policy Declarations (All Tracks, Including Closed Testing):**
  - **Health Apps Declaration:** Mandatory in Play Console App Content; CertQ must clearly state its scope (offline medical certificate management tool, not a medical device / diagnostic / EMR system).
  - **Data Safety Declaration:** Declare local-only storage, zero third-party data sharing, zero analytics/tracking, and optional user-initiated export/backup.
  - **Privacy Policy URL:** Publicly hosted on `https://dr-subzero.github.io/certq/privacy` (or dedicated privacy section).
  - **Content Rating:** Complete IARC questionnaire.
- **Store Listing Assets:** App icon (512×512 PNG), feature graphic (1024×500), phone/tablet screenshots, short & full descriptions (tracked in [STORE_METADATA_PLAN.md](STORE_METADATA_PLAN.md)).

### 2.3 F-Droid (Mainline)
- **Strict FOSS Policy:** 100% open-source code & runtime dependencies under OSI/FSF-approved licenses. **Zero** Google Play Services, **zero** Firebase, **zero** analytics/ads/proprietary blobs.
- **Anti-Features:** Target **zero** F-Droid Anti-Features.
- **Metadata & Source Builds:** Provide `fastlane/metadata/android/` structure and reproducible build configuration for `fdroiddata` submission.
- **APK Size:** Keep APK lean (F-Droid discourages bloated APKs and warns around ~20 MB; use resource shrinking / R8 and ABI splits if needed).

### 2.4 IzzyOnDroid
- **Eligibility:** Public FOSS repo, OSI-approved license, passes VirusTotal and static tracker scans (no proprietary trackers).
- **Signing & Reproducibility:** Uses developer-signed APKs published on GitHub Releases; supports IzzyOnDroid Reproducible Builds verification (green shield) when Gradle builds are deterministic.
- **Size Limit:** Respect IzzyOnDroid's **~30 MB soft APK size limit**.
- **Metadata:** Reads `fastlane/metadata/android/` (descriptions, screenshots, icon, changelogs) directly from the GitHub repository.

### 2.5 Obtainium
- **Integration:** Users add the official GitHub repository URL (`https://github.com/<owner>/CertQ` — `OPEN` pending repo creation).
- **Requirements:** Stable APK asset naming (e.g., `CertQ-v{version}-universal-release.apk`), consistent `vX.Y.Z` Git tags, consistent signing certificate for in-place upgrades, and `SHA-256` checksums.

---

## 3. Cross-Channel Consistency & Upgrade Matrix

- **Same `applicationId`:** `com.certq` across all channels.
- **Cross-Channel Upgrade Compatibility:**
  - *GitHub Releases <-> IzzyOnDroid <-> Obtainium:* **Seamless** (all use the same Developer Direct Signing Key).
  - *Google Play (Play App Signing) <-> Direct/IzzyOnDroid:* **Different signing certificates** (Play re-signs with Play App Signing key). Users cannot cross-upgrade in-place between Play Store and GitHub/IzzyOnDroid without uninstalling; document this clearly on the website download page.
  - *F-Droid Mainline <-> Direct/Play:* **Different signing certificate** (F-Droid signs with its own repository key). Document clearly on the website download page.

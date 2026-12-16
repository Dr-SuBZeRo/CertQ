---
trigger: always_on
---

# Release & Distribution Rules — CertQ

- **Consistent Identity:** All channels (GitHub Releases, Google Play, F-Droid, IzzyOnDroid, Obtainium, Website) must use `com.certq` with consistent `versionCode`, `versionName`, and changelogs.
- **Channel Truthfulness:** Never mark a store/channel as live or invent store URLs/badges on the website or README until publication is verified.
- **Reproducible Builds & Fastlane:** Maintain clean Gradle build determinism, Apache 2.0 `LICENSE`, and `fastlane/metadata/android/` structure for F-Droid and IzzyOnDroid compatibility.
- **Asset Integrity:** Every GitHub Release must include `SHA-256` checksums and release notes matching `CHANGELOG.md`.
- **No Unapproved Publishing:** Do not create/publish GitHub repos, generate production signing keys, or submit to stores without explicit developer approval.

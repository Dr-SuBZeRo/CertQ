# Decision Record: OD-013 — Android versionCode Strategy

- **Decision ID:** `OD-013`
- **Decision Status:** **APPROVED**
- **Approval Date:** **16 December 2026**
- **Owner:** SuBZeRo
- **Application ID:** `com.certq`
- **Related Decisions:** OD-011 (release packaging/versioning); OD-012 (signing and release security)

## 1. Decision

Approve **Option A — Global Sequential Counter**. Android `versionCode` is a positive integer, independent of semantic `versionName`, starting at 1 for the first production release unless that code has already been reserved.

## 2. Rules

1. Maintain one global sequence for the CertQ application across all distribution channels and release tracks.
2. Increment by exactly one for every reserved release candidate, including candidates that are later cancelled or withdrawn.
3. Never reuse a reserved, published, withdrawn or cancelled code.
4. The same source release and semantic version use the same `versionCode` on every channel. Channel-specific signing does not create separate sequences.
5. A build promoted between testing tracks without changing its release identity retains its existing code.
6. A new candidate, hotfix or changed release receives the next unused code.
7. CI verification builds that are not release candidates do not consume production codes.
8. Universal APK packaging uses this single code; no ABI-specific code ranges or per-ABI counters are planned.
9. Enforce strict monotonicity and uniqueness, and validate Android's applicable platform/store limits before reserving a code.
10. Record every reservation and its outcome in the release ledger.

## 3. Semantic Version Independence

- `versionName` follows semantic versioning: `MAJOR.MINOR.PATCH`, with optional pre-release identifiers where appropriate.
- `versionCode` is not calculated from or encoded with the semantic version.
- Example sequence: `1.0.0 -> 1`, `1.0.1 -> 2`, `1.1.0 -> 3`, `2.0.0 -> 4`.
- These examples illustrate the independent counter; actual values are governed by the authoritative source and ledger.

## 4. Authoritative Source and Ledger

- The future root-level `version.properties` file is the single authoritative machine-readable source for the current release's `VERSION_NAME` and `VERSION_CODE`.
- Build configuration and release automation must read these values from that source; do not duplicate independently editable version constants in Gradle files, CI variables or channel metadata.
- `docs/release-distribution/VERSION_CODE_LEDGER.md` is the human-auditable reservation history. Update it whenever a code is reserved and record version name, code, candidate/tag or commit when known, date, channels/intent, and outcome.
- If the source and ledger disagree, stop release preparation and reconcile the discrepancy before proceeding. Never guess or silently reset the counter.
- The initial ledger records the next starting value as 1; no code is consumed by this documentation approval.

## 5. Release Controls

Before a release candidate is built, validate that the code is a positive integer, greater than every previously reserved code, not already present in the ledger, and within current Android/store limits. A cancelled reservation remains burned. All public channels must use the same release identity and code.

## 6. Scope and Authorization

This is a documentation and release-governance decision only. It does not authorize Android implementation, creation of `version.properties`, Gradle configuration, executable CI workflows, production builds, signing-key generation/configuration, signing, or publication.

## 7. Approval Record

- **Decision:** Option A — Global Sequential Counter approved.
- **Approved by:** SuBZeRo
- **Approval date:** 16 December 2026
- **Initial counter value:** 1 (not yet consumed)
- **Implementation:** Not authorized by this decision.

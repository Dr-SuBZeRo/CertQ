---
trigger: always_on
---

# Testing Rules — CertQ

- **Agent Execution Boundaries:** Agents must **never** run physical-device tests or connected instrumentation tests. Developer (`SuBZeRo`) performs all physical-device testing.
- **Required Unit Coverage:** All 9 certificate validation rules, date logic, leave extension linking, unique numbering, title rules (`M/s.` vs. individual), and non-destructive archival guards must have JVM unit tests.
- **Database & Migration Tests:** Room DAOs, foreign-key constraints, and schema migrations must be covered by automated tests before release.
- **Backup & Crypto Tests:** Encrypted backup round-trips, wrong-password rejection, and tamper-detection failures must be verified by automated tests.
- **PDF Verification:** Verify A4/A5/Legal page dimensions, selectable text rendering, Unicode handling, and historical snapshot reproduction.

---
trigger: always_on
---

# CertQ Product Rules

- **Product Identity:** `CertQ` (`com.certq`), tagline *"Medical Certificates, Made Simple."*, developer `SuBZeRo`, license `Apache License 2.0`.
- **Prohibited Naming:** Never mention "Q Apps" anywhere in code, UI, strings, comments, or metadata.
- **Business Model Guardrails:** Must remain 100% free, ad-free, subscription-free, and free of in-app purchases, analytics, or tracking SDKs.
- **Offline-First:** Core workflows must operate without Internet connectivity, registration, phone/email verification, or cloud accounts.
- **Scope Boundary:** CertQ is a dedicated medical certificate management app — never turn it into an HMS, EMR, or diagnostic system.
- **Organization Hierarchy:** Enforce `Institute -> Optional Departments -> Doctors`. Every doctor belongs to an institute; solo practitioners must not be forced to create departments.
- **9 Dedicated Certificate Workflows:** Never merge the 9 certificate types into a single generic form.
- **Patient Guardrails:** Mandatory fields: Title, Name, DOB/Age, Primary Contact, Identification Mark 1, Identification Mark 2. Never require Aadhaar or unnecessary government IDs. `M/s.` is for organizational records only.
- **Non-Destructive Archival:** Never destructively delete institutes, doctors, or patients that have linked issued certificates; use controlled archival/deactivation.
- **Decision Control:** Do not silently alter approved product decisions (`PRD.md` / `PRODUCT_DECISIONS.md`). Document conflicts or missing decisions as `OPEN` and wait for developer approval.

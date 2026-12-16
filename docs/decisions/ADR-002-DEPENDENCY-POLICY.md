# ADR-002: Dependency Policy & Technology Stack (`OD-002`)

- **Decision ID:** `OD-002` / `ADR-002`
- **Status:** **PROPOSED / OPEN (Pending Developer Approval)**
- **Owner:** SuBZeRo

---

## 1. Proposed Technology & Dependency Policy

1. **UI & Language:** Kotlin and Jetpack Compose with Material 3.
2. **Local Persistence:** AndroidX Room (SQLite) for structured relational data; AndroidX DataStore for application preferences and onboarding state.
3. **Dependency Injection:** **Hilt** vs. **manual dependency injection** — *pending developer approval*.
4. **PDF & Printing:** Android `PdfDocument` for vector PDF generation and Android Print Framework (`PrintManager`) for system printing.
5. **QR Generation vs. Verification (Separated Concerns):**
   - *QR Generation:* Selection of a maintained, Apache-2.0-compatible offline QR matrix library (e.g., ZXing `core`) is **pending maintenance, licensing, and compatibility evaluation**.
   - *Certificate Authenticity:* **Do not confuse QR generation with certificate authenticity.** In v1.0, an optional QR code encodes offline-readable certificate summary metadata only. CertQ v1.0 does **not** perform cryptographic PDF signing or third-party PKI verification.
6. **Security & Cryptography:** Use **Android Keystore** and vetted Android platform cryptography (`javax.crypto` / `BiometricPrompt`) for app lock and password-encrypted `.certqbackup` archives. **Do not implement custom cryptographic algorithms.**
7. **FOSS & Stability Constraints:**
   - **No unnecessary proprietary runtime dependencies** (zero Google Play Services, zero Firebase, zero analytics/ads).
   - **Stable releases only** for production dependencies (no alpha, beta, or RC artifacts).
   - Exact compatible dependency versions will be locked as a verified set *after* `OD-002` is approved.

---

## 2. Open Choices Requiring Developer Decision

| Choice | Options | Recommendation |
| :--- | :--- | :--- |
| **Dependency Injection** | Hilt vs. Manual DI | Hilt for clean multi-feature scaling, or Manual DI for minimal build overhead and faster F-Droid builds |
| **QR Matrix Library** | ZXing `core` (Apache-2.0) vs. QRGen / Nayuki QR-Code-generator (MIT) | Evaluate maintenance & APK size impact; keep strictly offline matrix generation only |
| **Exact Version Set** | Compatible BOM/AGP/Kotlin/Room/DataStore stable versions | Lock exact compatible stable versions once `OD-002` is approved |

See [DEPENDENCY_REGISTER.md](../engineering/DEPENDENCY_REGISTER.md) for the structured dependency evaluation table.

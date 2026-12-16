# Indian Medical Council Directory Governance — CertQ

- **Directory Version:** `2026.12.1`
- **Official Primary Source:** `https://nmc.org.in/list-of-state-medical-councils` (National Medical Commission)
- **Retrieval & Review Date:** `2026-12-16`
- **Scope:** Modern medicine (allopathic) practitioners in India only. Dental (DCI) and AYUSH (NCISM/NCH) authorities are outside v1.0 scope.

---

## 1. Authority Classification

CertQ's bundled offline directory (`IndianMedicalCouncilDirectory.kt`) explicitly distinguishes:
1. **State Medical Councils (30 official entries from NMC):** Primary state-level registration authorities (including *Travancore Cochin Medical Council, Trivandrum* for Kerala and *Odisha Council of Medical Registration* for Odisha).
2. **National Medical Commission (NMC):** Apex statutory regulator replacing the erstwhile Medical Council of India (MCI).
3. **Ethics and Medical Registration Board (EMRB):** Autonomous board under NMC handling registration and ethics.
4. **National Medical Register (NMR):** Centralized national register maintained by EMRB — explicitly categorized as `NATIONAL_REGISTER`, **not** a State Medical Council.
5. **Medical Council of India (MCI):** Marked `HISTORICAL` for legacy registrations.
6. **Custom / Other Authority:** Supported when a practitioner's authority is not listed or falls under an unconfirmed UT arrangement.

---

## 2. Entries Requiring Further Verification

- **Union Territories without separate NMC-listed SMCs** (Chandigarh, Puducherry, Ladakh, Andaman & Nicobar Islands, Dadra & Nagar Haveli and Daman & Diu, Lakshadweep): Flagged as `UNCONFIRMED` rather than inventing council names. Practitioners may select their actual registering SMC or enter a Custom/Other authority.

---

## 3. Non-Verification Disclaimer

Selecting a council and entering a registration number in CertQ records **user-provided information only**. CertQ works 100% offline and does **not** perform online registration lookups or independently verify a practitioner's registration status.

---

## 4. Changelog

- **`2026.12.1` (2026-12-16):** Initial bundled offline directory created from `nmc.org.in/list-of-state-medical-councils` with 30 State Medical Councils, NMC, EMRB, NMR, historical MCI, and UT unconfirmed flag.

# Workspace Setup & Engineering Rules — CertQ

- **Owner:** SuBZeRo
- **Status:** Active

---

## 1. Local Rule Structure (`.agents/`)

Local engineering rules and skills are kept in `.agents/` (excluded from public Git tracking):

```text
.agents/
├── rules/
│   ├── certq-product-rules.md
│   ├── android-architecture-rules.md
│   ├── ui-design-rules.md
│   ├── security-rules.md
│   ├── testing-rules.md
│   └── release-rules.md
└── skills/
```

## 2. Build & Verification Commands

Run standard Gradle verification from the repository root:

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

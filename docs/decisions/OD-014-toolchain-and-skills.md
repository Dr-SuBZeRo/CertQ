# OD-014 — Toolchain & Candidate Skill Approvals

- **Status:** APPROVED
- **Approved:** 16 December 2026
- **Approver:** SuBZeRo
- **Option:** A — Conservative, audited baseline
- **Scope:** Documentation and approval policy only

## 1. Decision

### 1.1 JDK baseline
Retain the already audited Eclipse Adoptium JDK 17.0.20.1 installation as the project development baseline:

`C:\\Program Files\\Eclipse Adoptium\\jdk-17.0.20.101-hotspot`

Do not install or switch to JDK 21 as part of this decision. Reassess only if the exact compatible stable AGP/Gradle/Kotlin set selected during OD-002 technical design demonstrably requires a different JDK. Any such change must be documented and approved before installation or environment modification.

### 1.2 AGP, Gradle and Kotlin versions
Do not lock exact versions under OD-014. Exact stable, mutually compatible Android Gradle Plugin (AGP), Gradle Wrapper and Kotlin/Kotlin Gradle Plugin versions remain deferred to OD-002 technical design and its compatibility review.

The selected set must:
- Be stable production releases; no alpha, beta or release-candidate versions.
- Be mutually compatible with the approved JDK baseline and Android SDK targets (minSdk 26, compileSdk 36, targetSdk 36).
- Be verified against authoritative release and compatibility documentation at selection time.
- Be recorded together as one tested toolchain set; avoid choosing each version independently.

### 1.3 Gradle execution
Use the project Gradle Wrapper as the authoritative and reproducible Gradle entry point. Do not require or install a system-wide Gradle distribution. The wrapper version and checksum/distribution configuration will be established when the exact toolchain is locked under OD-002.

### 1.4 Android Studio
Android Studio remains optional. Antigravity IDE remains the primary project environment. Android Studio may be evaluated later for specific capabilities such as Compose Preview, Layout Inspector or Profiler, but OD-014 does not authorize its installation.

### 1.5 Candidate Android skills
Evaluate the official Google/Android skills repository (`github.com/android/skills`) first. Inspect individual skill content and its applicable license, maintenance status, provenance, permissions/tool instructions, safety implications, overlap and actual relevance to CertQ before proposing installation.

No skill is automatically approved for installation by this decision. Each individual skill requires a separate explicit approval by SuBZeRo. Only individually approved skills may be installed locally under:

`G:\\SuBZeRo\\CertQ\\.agents\\skills\\`

Do not install candidate community skill repositories or overlapping UI/motion/anti-generic-UI skills as part of OD-014. They may be considered later only after the official-skill evaluation and separate review.

### 1.6 Global environment and extensions
Do not change global Antigravity configuration, global skills, plugins, MCP servers, IDE extensions, PATH, JAVA_HOME or other machine-wide settings under this approval. Any future global change requires a separate proposal and explicit approval.

## 2. Explicitly not authorized

OD-014 approval does **not** authorize:
- Installing, upgrading, removing or switching JDK, AGP, Gradle, Kotlin, Android Studio, SDK tools or IDE extensions.
- Installing any project-local or global agent skill.
- Changing global or project environment configuration.
- Creating Android application source code, Gradle project files or modules.
- Starting Android implementation, dependency installation, production builds, signing or publishing.
- Generating, importing or configuring production signing keys.

This is a decision-documentation milestone only.

## 3. Acceptance and follow-up

- Keep the audited JDK 17.0.20.1 installation unchanged.
- Record exact AGP/Gradle/Kotlin versions only after OD-002 compatibility review and approval.
- Use Gradle Wrapper when a project build is eventually initialized.
- Keep Android Studio optional.
- Review official Android skills first; present each proposed skill with its exact path/name, purpose, license, maintenance evidence, safety review and overlap assessment.
- Obtain separate explicit approval for every individual skill before local installation.
- Preserve all existing global tooling and configuration unchanged.

## 4. Related decisions and records

- [OD-001 — SDK Targets](OD-001-sdk-targets.md)
- [OD-002 — Dependency Policy](OD-002-dependency-policy.md)
- [Toolchain Setup](../engineering/TOOLCHAIN_SETUP.md)
- [Skills & Extensions Evaluation](../engineering/SKILLS_AND_EXTENSIONS.md)
- [Dependency Register](../engineering/DEPENDENCY_REGISTER.md)

# Skills & IDE Extensions Evaluation — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Audited & Evaluated (No Unapproved Skills or Extensions Installed)

---

## 1. Installed IDE Extensions Audit (`~/.antigravity/extensions`)

### Currently Installed (Relevant to CertQ)
| Extension ID | Installed Version(s) | Relevance to CertQ |
| :--- | :--- | :--- |
| `vscjava.vscode-gradle` | `3.17.2`, `3.17.3` | Gradle build file support |
| `redhat.java` | `1.12.0` | JVM/Java language support |
| `vscjava.vscode-java-pack` / `java-debug` / `java-test` / `java-dependency` | `0.31.0` / `0.59.0` / `0.45.0` / `0.27.4` | JVM tooling & test runner support |
| `github.vscode-github-actions` | `0.31.0`, `0.31.5` | Future GitHub Actions workflow authoring |

*(Other installed extensions for Dart/Flutter, Python, PHP, Go, Ruby, MSSQL, C/C++ are global and unrelated to CertQ.)*

### Recommended Extensions to Evaluate for Milestone 2 (Not Installed Yet)
| Capability | Candidate Extension / Publisher | Notes / Approval |
| :--- | :--- | :--- |
| **Kotlin Language** | Official/maintained Kotlin LSP extension (e.g., `fwcd.kotlin` or JetBrains/community maintained check) | **OPEN** — Verify current maintenance & telemetry before installing |
| **YAML / XML / Markdown / Mermaid** | `redhat.vscode-yaml`, `redhat.vscode-xml`, `davidanson.vscode-markdownlint`, `bierner.markdown-mermaid` | **OPEN** — Helpful for Fastlane, Android XML manifests/resources, and docs |

---

## 2. Existing Android-Relevant Skills (Already Available Globally)

- `android-cli` & `android-device-hub` & `compose-preview` (from `android-cli-plugin`)
- `android-intent-security`, `android-permissions-security`, `play-policy-insights`, `r8-analyzer`, `testing-setup` (installed in `~/.gemini/config/skills`)
- `retrieving-developer-knowledge` (from `google-developer-knowledge` plugin)

---

## 3. Candidate Skill Repositories Evaluated (Not Installed — Pending M1 Inspection)

Per project rules, **none** of the external candidate skills were installed automatically. Before installing any into `.agents/skills/<skill-name>/SKILL.md`, each must have its `SKILL.md`, license, maintenance activity, and safety instructions inspected:

| Repository | Publisher | Focus Area | Preliminary Assessment | Status |
| :--- | :--- | :--- | :--- | :--- |
| `github.com/android/skills` | Google (Official Android Team) | Official Android patterns, Compose, AGP migrations, architecture, performance | **High priority** — official publisher; inspect individual skills for M2 | **OPEN (Pending Inspection)** |
| `github.com/GuillemRoca/agent-skills-android` | GuillemRoca | Kotlin/Compose lifecycle, architecture, testing | Useful complement; verify license & overlap with `android/skills` | **OPEN (Pending Inspection)** |
| `github.com/skydashnet/material-design-3-ui-skill` | skydashnet | Material 3 tokens, accessibility, adaptive layouts | Relevant for `DESIGN_SYSTEM.md`; verify license & maintenance | **OPEN (Pending Inspection)** |
| `github.com/asimawdah/material-expressive-skill` | asimawdah | Material 3 Expressive UI patterns | Check overlap with `material-design-3-ui-skill` to avoid duplication | **OPEN (Pending Inspection)** |
| `github.com/AThevon/genjutsu` | AThevon | Motion design, Compose animations, anti-slop UI | Relevant for floating island nav & `Q` loader; verify license & safety | **OPEN (Pending Inspection)** |
| `github.com/erkamyaman/unslopovich` | erkamyaman | Anti-AI-slop UI/code audit | Check overlap with `app-ui-slopless` & `genjutsu` | **OPEN (Pending Inspection)** |
| `github.com/massipetro/app-ui-slopless` | massipetro | Anti-generic UI guardrails | Check overlap with `unslopovich` & `genjutsu` | **OPEN (Pending Inspection)** |

# Skills, Plugins & IDE Extensions — CertQ

- **Document Version:** 0.2.0
- **Owner:** SuBZeRo
- **Status:** Installed & Verified (Project-Local Skills + Verified IDE Extensions)

---

## 1. Installed Antigravity IDE Extensions (Verified via `antigravity-ide.cmd`)

| Extension ID | Installed Version | Purpose for CertQ |
| :--- | :--- | :--- |
| `fwcd.kotlin` | `0.2.36` | Kotlin language support |
| `vscjava.vscode-gradle` | `3.18.0` | Gradle build file support |
| `redhat.java` | `1.59.0` | JVM/Java language support |
| `vscjava.vscode-java-pack` (`java-debug`, `java-test`, `java-dependency`) | `0.31.2` | JVM tooling & test runner |
| `redhat.vscode-yaml` | `2.0.0` | GitHub Actions & YAML configs |
| `redhat.vscode-xml` | `0.31.0` | AndroidManifest, resources & backup XML rules |
| `davidanson.vscode-markdownlint` | `0.63.1` | Markdown documentation linting |
| `bierner.markdown-mermaid` | `1.32.1` | Mermaid diagram preview in docs |
| `github.vscode-github-actions` | `0.32.3` | Future GitHub Actions workflow authoring |

---

## 2. Installed Global Plugins & Skills

- **Global Plugins:** `android-cli-plugin` (`android-cli`, `android-device-hub`, `compose-preview`), `google-developer-knowledge` (`retrieving-developer-knowledge` MCP), `agy-fast`, `superpowers`.
- **Global Android Skills:** `adaptive`, `android-intent-security`, `android-permissions-security`, `play-policy-insights`, `r8-analyzer`, `testing-setup`.

---

## 3. Project-Local Skills Installed (`.agents/skills/`)

All 11 skills below were inspected (`SKILL.md`, license, safety scan) and installed into `.agents/skills/<skill-name>/` without duplicating global skills:

| Skill Folder | Source Repository | Publisher | License | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| `jetpack-compose-performance` | `android/skills` | Google Android Team | Apache-2.0 | Compose performance & recomposition optimization |
| `edge-to-edge` | `android/skills` | Google Android Team | Apache-2.0 | Adaptive edge-to-edge & gesture navigation insets |
| `navigation-event` | `android/skills` | Google Android Team | Apache-2.0 | Predictive back & back gesture handling |
| `android-architecture` | `GuillemRoca/agent-skills-android` | GuillemRoca | MIT | Clean Architecture / MVVM / Room / DataStore patterns |
| `android-data-persistence` | `GuillemRoca/agent-skills-android` | GuillemRoca | MIT | Room & DataStore persistence patterns |
| `android-accessibility` | `GuillemRoca/agent-skills-android` | GuillemRoca | MIT | TalkBack, WCAG contrast, touch targets, reduced motion |
| `android-ui-engineering` | `GuillemRoca/agent-skills-android` | GuillemRoca | MIT | Compose UI engineering |
| `material-design-3-ui` | `skydashnet/material-design-3-ui-skill` | skydashnet | MIT | Material Design 3 tokens, accessibility & adaptive layouts |
| `compose-motion` | `AThevon/genjutsu` | AThevon | MIT | Compose animation foundations & spring physics |
| `compose-graphics` | `AThevon/genjutsu` | AThevon | MIT | Compose `Canvas`/`DrawScope` & custom graphics (`Q` loader) |
| `app-ui-slopless` | `massipetro/app-ui-slopless` | massipetro | MIT | Native Jetpack Compose anti-generic UI & accessibility audit |

### Evaluated & Intentionally Excluded (Deduplication)
- `asimawdah/material-expressive-skill` (MIT) — Overlaps with `material-design-3-ui`.
- `erkamyaman/unslopovich` (`unslop-anything`, MIT) — Broad web+mobile scope; `app-ui-slopless` is specifically tailored to native Jetpack Compose & Material 3.

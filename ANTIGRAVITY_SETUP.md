# Antigravity IDE Workspace Setup — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Workspace:** `G:\SuBZeRo\CertQ`
- **Audit Date:** 2026-12-16
- **Status:** Audited & Workspace `.agents/` Rules Created (No Global Config Modified)

---

## 1. Current Antigravity Environment Audit

- **IDE Binary:** `%LOCALAPPDATA%\Programs\Antigravity IDE\bin\antigravity-ide.cmd` (`agy` CLI not on PATH; exact IDE version string not exposed via `antigravity-ide --version` without launching).
- **Git Integration:** Git `2.53.0.windows.1` and `gh` `2.103.2` available; `G:\SuBZeRo\CertQ` is not yet initialized as a Git repository.
- **Terminal Availability:** Windows PowerShell 5.1 available.

### Installed Antigravity Plugins (Global, Verified)
The following plugins are currently installed in `~/.gemini/config/plugins`:
- `agy-fast`
- `android-cli-plugin`
- `google-developer-knowledge` (official Google Developer Knowledge MCP integration)
- `superpowers`
- `chrome-devtools-plugin`, `context7`, `firebase`, `flutter`, `gemini-api`, `google-antigravity-sdk`, `modern-web-guidance-plugin`, `chemistry`, `genomics`, `science-overview`, `scientific-literature`, `structural-biology`

> [!NOTE]
> **MCP Configuration Check:** `~/.gemini/antigravity/mcp_config.json` has no custom `mcpServers` entries; MCP servers are provided by installed plugins (including `google-developer-knowledge` and `agy-fast`). No private credentials or API keys were exposed or modified.

### Installed Global Skills (Verified)
- In `~/.gemini/config/skills` and `~/.agents/skills`: `adaptive`, `android-intent-security`, `android-permissions-security`, `archify`, `archify-pr`, `play-policy-insights`, `r8-analyzer`, `testing-setup` (plus `gepeto`, `pinokio` in `~/.agents/skills`).

---

## 2. Project-Local `.agents/` Structure (Created)

Created in `G:\SuBZeRo\CertQ\.agents\`:

```text
.agents/
├── rules/
│   ├── certq-product-rules.md
│   ├── android-architecture-rules.md
│   ├── ui-design-rules.md
│   ├── security-rules.md
│   ├── testing-rules.md
│   └── release-rules.md
└── skills/                  # Reserved for approved project-local skills (see SKILLS_AND_EXTENSIONS.md)
```

---

## 3. Google Developer Knowledge MCP Evaluation

- **Official Documentation:** `https://developers.google.com/knowledge/mcp`
- **Status in Workspace:** **Already installed** via the `google-developer-knowledge` plugin (`retrieving-developer-knowledge` skill).
- **Purpose for CertQ:** Provides authoritative, up-to-date Google developer documentation (`search_documents`, `get_documents`, `answer_query`) for Android, Jetpack Compose, Material 3, Room, Keystore, and Google Play policies without relying on stale model knowledge.
- **Approval Status:** Installed via plugin; no additional remote MCP servers or paid services required.

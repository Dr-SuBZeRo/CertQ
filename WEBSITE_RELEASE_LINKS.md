# Website Release Links & Channel Registry — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Policy:** Never invent URLs or mark a channel as available until its publication is verified.

---

## 1. Distribution Channel Link Status

| Channel | Planned Label on Website | Verified URL | Publication Status |
| :--- | :--- | :--- | :--- |
| **GitHub Releases** | Download APK from GitHub Releases | `PENDING_REPO_APPROVAL` | Not Published |
| **Google Play** | Get it on Google Play | `PENDING_PLAY_SUBMISSION` | Not Published |
| **F-Droid** | Get it on F-Droid | `PENDING_FDROID_INCLUSION` | Not Published |
| **IzzyOnDroid** | Get it on IzzyOnDroid | `PENDING_IZZY_INCLUSION` | Not Published |
| **Obtainium** | Add to Obtainium (GitHub URL) | `PENDING_REPO_APPROVAL` | Not Published |

---

## 2. Release Metadata Template (Per Version)

When a release is published, the website download page updates from this verified template:

```yaml
version: "PENDING"
versionCode: 0
releaseDate: "YYYY-MM-DD"
minAndroid: "PENDING (OD-001)"
apkSize: "PENDING"
sha256: "PENDING"
releaseNotesUrl: "PENDING"
channels:
  github: { available: false, url: null }
  googlePlay: { available: false, url: null }
  fDroid: { available: false, url: null }
  izzyOnDroid: { available: false, url: null }
  obtainium: { available: false, repoUrl: null }
```

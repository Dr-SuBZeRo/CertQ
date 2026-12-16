# Store Metadata & Fastlane Plan — CertQ

- **Document Version:** 0.1.0-initial
- **Owner:** SuBZeRo
- **Status:** Planned (Assets & Listings Prepared in Later Milestones)

---

## 1. Fastlane Directory Structure (F-Droid, IzzyOnDroid & Play)

CertQ will use the standard Fastlane metadata layout in the future Android repository so F-Droid, IzzyOnDroid, and Play listing text stay synchronized from one source of truth:

```text
fastlane/
└── metadata/
    └── android/
        └── en-US/
            ├── title.txt                  # "CertQ"
            ├── short_description.txt      # <= 80 chars
            ├── full_description.txt       # <= 4000 chars
            ├── changelogs/
            │   └── <versionCode>.txt      # <= 500 chars per release
            └── images/
                ├── icon.png               # 512x512 PNG (from official icon)
                ├── featureGraphic.png     # 1024x500 PNG (Play Store)
                └── phoneScreenshots/      # Clean, real-app screenshots (post-M6)
```

---

## 2. Google Play Release Readiness Checklist

- [ ] **Developer Account:** Verified Google Play Developer account (document Personal 12-tester/14-day rule vs. Organization account).
- [ ] **Package Identity:** `com.certq` reserved in Play Console.
- [ ] **Build Artifact:** Signed `.aab` targeting **Android 16 (API 36)** or current Play-mandated target API.
- [ ] **Play App Signing:** Enrolled with separate Upload Key.
- [ ] **Store Listing:** Title (`CertQ`), short description, full description, 512×512 icon, 1024×500 feature graphic, real phone/tablet screenshots.
- [ ] **Privacy Policy:** Live URL at `https://dr-subzero.github.io/certq/privacy` (or verified section).
- [ ] **Data Safety Declaration:** Local-only storage, no data collected/shared with third parties, no analytics/ads.
- [ ] **Health Apps Declaration:** Completed accurately across all tracks (including closed testing); clearly states CertQ is a medical certificate management tool, not a medical/diagnostic device.
- [ ] **Content Rating:** IARC rating completed.
- [ ] **Testing Tracks:** Internal Testing -> Closed Testing (12 testers / 14 days if personal account) -> Production Access -> Release Monitoring.

---

## 3. F-Droid & IzzyOnDroid Readiness Checklist

- [ ] Apache License 2.0 `LICENSE` file in repository root.
- [ ] Zero proprietary dependencies (no GMS, no Firebase, no trackers, `dependenciesInfo` disabled).
- [ ] `fastlane/metadata/android/en-US/` populated with descriptions, icon, and screenshots.
- [ ] APK size verified (target well under **20 MB** for F-Droid comfort and strictly under **30 MB** for IzzyOnDroid).
- [ ] Reproducible build verified before submission.

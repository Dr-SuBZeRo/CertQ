# Design System v1.0 — CertQ

- **Document Version:** 1.0.0
- **Owner:** SuBZeRo
- **Status:** Implemented & Authoritative (`com.certq.core.designsystem`)

---

## 1. Brand Identity & Authoritative References

- **Product Name:** CertQ
- **Tagline:** Medical Certificates, Made Simple.
- **Developer Attribution:** `by ❤️ SuBZeRo`
- **Square App Icon:** [`assets/branding/icon/icon.png`](../../assets/branding/icon/icon.png)
- **Horizontal Logo:** [`assets/branding/logo/logo.png`](../../assets/branding/logo/logo.png)
- **Resource Copies:**
  - **Native Splash (`drawable-nodpi/certq_splash_icon.png`):** `512×512` transparent PNG generated from `assets/branding/icon/icon.png` scaled to `0.54` so the entire rounded-square emblem, stethoscope, and `CertQ` mark sit cleanly inside Android 12+'s `66.6%` circular safe zone without clipping. Never place the horizontal wordmark on the native splash screen.
  - **Welcome Screen (`drawable-nodpi/certq_welcome_icon.png`):** `360×360` transparent PNG generated from `assets/branding/icon/icon.png` with outer black corners removed, displayed at `108 dp` with generous whitespace above the `CertQ` title and tagline.
  - **Launcher Icons:** Adaptive icon (`mipmap-anydpi-v26/ic_launcher*.xml`) + density-scaled `mdpi`–`xxxhdpi` resources.
  - Authoritative source files in `assets/branding/` remain untouched.
- **Prohibited Branding:** Never mention "Q Apps" anywhere in the application.

---

## 2. Color Usage & Semantic Tokens (`Color.kt`, `Theme.kt`)

| Token | Hex Value | Role |
| :--- | :--- | :--- |
| **Midnight Medical Blue** | `#123B67` | Brand anchor, floating nav island, primary container accents |
| **Clinical Blue** | `#1769AA` | Primary actions (light theme), active selection highlight |
| **Aqua Accent** | `#20A7CF` | Secondary accent, `Q` loader arc, dark-theme primary highlight |
| **Ice Surface** | `#EAF3F9` | Light-mode info panel / tinted neutral surface |
| **Graphite** | `#263442` | Primary body text & high-contrast dark foreground on light surfaces |
| **Clinical Green** | `#16866A` | Verified / completion / enabled status feedback |

### Light & Dark Contrast & Restraint Rules
- **Clinical Restraint:** CertQ must look like serious medical practice software — calm blue and grey hierarchy, minimal decorative elements, and no generic AI-template card grids or bright cyan buttons everywhere.
- **Primary vs. Accent:** Use **Clinical Blue (`#1769AA`)** for primary actions in both light and dark themes (`5.8:1` with white text). Reserve **Aqua Accent (`#20A7CF` / `#5FB8D9`)** for subtle interactive emphasis, selected navigation, and progress indicators.
- Screens **must** consume `MaterialTheme.colorScheme` and `CertQTheme.colors` (`infoSurface`/`onInfoSurface`, `warningSurface`/`onWarningSurface`, `successSurface`/`onSuccessSurface`, `selectedSurface`/`onSelectedSurface`, `subtleBorder`, `mutedText`, `interactiveAccent`).
- Never hardcode light surfaces (e.g., `IceSurface`) or dark text (e.g., `MidnightMedicalBlue`) without paired foreground/background tokens in Dark Mode.
- Normal text must achieve **>= 4.5:1** contrast; large text must meet WCAG AA contrast.

---

## 3. Spacing & Layout System (`Spacing.kt`)

| Token | Value | Usage |
| :--- | :--- | :--- |
| `CertQSpacing.fine` | `4 dp` | Permitted only for fine alignment & minor adjustments |
| `CertQSpacing.small` | `8 dp` | Spacing between related elements within a group & adjacent buttons |
| `CertQSpacing.medium` | `16 dp` | Standard screen horizontal margin & equal card padding on all sides |
| `CertQSpacing.large` | `24 dp` | Spacing between distinct groups/sections |
| `CertQSpacing.extraLarge` | `32 dp` | Generous section separation |
| `CertQSpacing.sectionLarge` | `48 dp` | Minimum touch target height & major vertical breaks |

---

## 4. Typography System (`Type.kt` — Roboto)

| Size | Weight | Line Height | Compose Token | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| `28 sp` | Bold (`700`) | `34 sp` (~1.2×) | `headlineLarge` / `headlineMedium` | Screen titles |
| `20 sp` | Bold (`700`) | `24 sp` (~1.2×) | `titleLarge` | Section headings |
| `16 sp` | Regular (`400`) | `24 sp` (1.5×) | `bodyLarge` | Body text, field text, descriptions |
| `14 sp` | Regular (`400`) | `20 sp` (~1.43×) | `bodyMedium` | Supporting information |

- Left-align paragraphs and descriptions; respect Android font scaling; avoid clipping/truncation.

---

## 5. Button Hierarchy & Component States (`CertQButtons.kt`)

- **`CertQPrimaryButton`:** Single dominant action per screen.
- **`CertQSecondaryButton`:** Important non-primary actions (e.g., *Restore from Backup*, *Edit Setup*).
- **`CertQGhostButton`:** Less prominent actions (e.g., *Cancel*, *Back*, *View All*, *Edit*).
- **Mandatory Rules:** Minimum `48 dp` height, `8 dp` minimum spacing between adjacent buttons, meaningful action labels (avoid generic "Submit"), and distinct **Default**, **Pressed** (`0.96f` scale), **Loading** (inline `CertQProgressIndicator`), and **Disabled** states.

---

## 6. Surface, Shape, Icon & List Rules (`CertQComponents.kt`)

- **Shapes:** `small = 8 dp`, `medium = 12 dp` (cards/buttons), `large = 16 dp`, `pill = 28 dp` (floating nav).
- **Surface & Card Rules:** Use `CertQCard` (`0 dp` elevation, `0.8 dp` hairline `subtleBorder`) sparingly for genuine summary groups (e.g., Active Practitioner & Institute, Review sections). Do **not** wrap simple headings/paragraphs, empty states (`CertQEmptyState`), or structured workflow/settings lists (`CertQListRow` + `HorizontalDivider`) in redundant rounded card boxes.
- **Callouts (`CertQInfoPanel`):** Use a `3 dp` left accent strip on a tinted neutral surface with no outer box border.
- **Status Indicators (`CertQStatusBadge`):** Use understated inline dot + `14 sp` text rather than loud pill badges.
- **Icons:** Material Rounded (`Icons.Rounded.*`) single consistent icon family (`18 dp` small, `22 dp` nav, `24 dp` standard). Never use emoji as functional application icons.
- **Lists & Tables (`CertQListRow`):** Subtle `HorizontalDivider` row separators (no heavy grid borders), right-aligned numerical trailing columns, and secondary row actions inside a three-dot overflow `DropdownMenu` anchored to its control.

---

## 7. Motion & Accessibility (`Motion.kt`, `FloatingIslandNavBar.kt`, `CertQProgressIndicator.kt`)

- **Transitions:** Ease-out (`240 ms`), button press scale `0.96f`.
- **Floating Island Bottom Navigation:** 5 destinations (`Home`, `Patients`, `New Certificate`, `History`, `More`), elastic spring expansion when motion is enabled, gesture-navigation `navigationBarsPadding()`.
- **Custom `Q` Loader:** `CertQProgressIndicator` for long operations and inline button loading states.
- **Reduced Motion:** `rememberReducedMotionEnabled()` checks `ANIMATOR_DURATION_SCALE == 0f` and disables scale/spring/rotation animations safely.

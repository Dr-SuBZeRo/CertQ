# CertQ — Global UI/UX Design Audit & Unification Blueprint

**Date:** 2026-12-22  
**Scope:** Application-wide Clinical Bento UI/UX Audit & Design-System Unification  
**Reference Screens:**
1. **Welcome Screen** (`WelcomeScreen` in `OnboardingScreens.kt`, `WelcomeBentoComponents.kt`)
2. **Institute Setup (Onboarding)** (`InstituteProfileSetupScreen` in `OnboardingScreens.kt`, `OnboardingBentoComponents.kt`)
3. **Doctor Profile Setup (Onboarding)** (`DoctorProfileSetupScreen` in `OnboardingScreens.kt`, `OnboardingBentoComponents.kt`)

---

## 1. Reference Design System — Exact Measured Values

### 1.1 Color System
Currently split between `ClinicalSlateTokens` (internal to `feature/onboarding`) and `CertQColors` (`core/designsystem/theme/Color.kt`):

| Role | Reference (`ClinicalSlateTokens`) | `CertQColors` (Dark) | `CertQColors` (Light) | Target Unified Token |
| :--- | :--- | :--- | :--- | :--- |
| Base Canvas | `#0B1117` (`BaseCanvas`) | `#0B131A` (`DarkBackground`) | `#F8FAFC` (`OffWhiteSurface`) | `MaterialTheme.colorScheme.background` (align dark to `#0B131A` / `#0B1117` Clinical Slate) |
| Secondary Canvas | — | `#0F172A` (`DarkAltBackground`) | `#EAF3F9` (`IceSurface`) | `CertQTheme.colors.altBackground` |
| Elevated Card | `#131C26` (`ElevatedTile`) | `#131C26` (`DarkSurface`) | `#FFFFFF` (`PureWhite`) | `MaterialTheme.colorScheme.surface` |
| Active / Hero Card | `#172330` (`HeroTile`) | `#1E293B` (`DarkSurfaceVariant`) | `#E3EFF8` (`SoftBlueContainer`) | `CertQTheme.colors.heroSurface` (`#172330` dark / `#F1F6FB` light) |
| Primary Blue | `#1976D2` (`PrimaryBlue`) | `#0EA5E9` (`DarkAltAccent`) | `#1769AA` (`ClinicalBlue`) | `CertQTheme.colors.primaryGradientStart` (`#1976D2` / `#1769AA`) |
| Primary Blue End | `#1E88E5` (`PrimaryBlueHighlight`) | `#0EA5E9` (`DarkAltAccent`) | `#20A7CF` (`AquaAccent`) | `CertQTheme.colors.primaryGradientEnd` (`#1E88E5` / `#1976D2`) |
| Cyan Accent | `#38BDF8` (`ClinicalCyan`) | `#38BDF8` (`DarkInteractiveAccent`) | `#20A7CF` (`AquaAccent`) | `CertQTheme.colors.interactiveAccent` |
| Success / Valid | `#2DD4BF` (`ClinicalTeal`) | `#6CD4B5` (`DarkSuccessText`) | `#16866A` (`ClinicalGreen`) | `CertQTheme.colors.clinicalTeal` / `successSurface` |
| Primary Text | `#F1F5F9` (`PrimaryText`) | `#F8FAFC` (`DarkOnSurface`) | `#263442` (`Graphite`) | `MaterialTheme.colorScheme.onSurface` |
| Secondary Text | `#94A3B8` (`SecondaryText`) | `#94A3B8` (`DarkMutedText`) | `#526373` (`MutedGraphite`) | `CertQTheme.colors.mutedText` |
| Muted / Hint Text | `#64748B` (`MutedText`) | `#7B8E9F` (`disabledContent`) | `#6E7E8D` (`disabledContent`) | `CertQTheme.colors.subtleText` |
| Hairline Border | `#283646` (`HairlineBorder`) | `#233244` (`DarkBorder`) | `#D5E1EB` (`SubtleBorder`) | `CertQTheme.colors.subtleBorder` |
| Top Specular Highlight | `#14FFFFFF` (`HairlineHighlight`) | — | — | `CertQTheme.colors.topSpecular` |
| Press Border | `#4D38BDF8` (`PressBorderHighlight`) | — | — | `CertQTheme.colors.pressBorder` |
| Error | `#F87171` (`ClinicalErrorCoral`) | `#F2B8B5` (`DarkError`) | `#B3261E` (`ClinicalError`) | `MaterialTheme.colorScheme.error` |

### 1.2 Typography (`Type.kt` + Reference Overrides)
- **Font Family:** `FontFamily.SansSerif` (Roboto on Android).
- **Screen Titles (`headlineLarge`/`headlineMedium`):** `28.sp`, `FontWeight.Bold`, `lineHeight = 34.sp`.
- **Top-Bar Titles:** `18–20.sp`, `FontWeight.SemiBold` / `Bold`.
- **Section Headings (`titleLarge`):** `20.sp`, `FontWeight.Bold`, `lineHeight = 24.sp`.
- **Card Headings (`titleMedium`):** `16.sp`, `FontWeight.Bold` / `SemiBold`, `lineHeight = 22.sp`.
- **Body (`bodyLarge`):** `16.sp`, `FontWeight.Normal`, `lineHeight = 24.sp`.
- **Supporting (`bodyMedium`):** `14.sp`, `FontWeight.Normal`, `lineHeight = 20.sp`.
- **Input Labels:** `13.sp` floating/unfocused label inside `OutlinedTextField`.
- **Supporting / Error Captions:** `11.5–12.sp`, `lineHeight = 15–16.sp`.
- **Button Labels (`labelLarge`):** `16.sp`, `FontWeight.SemiBold` / `Bold`, `lineHeight = 20.sp`, `letterSpacing = 0.16.sp`.

### 1.3 Components & Geometry
- **Card Corner Radius:** `18.dp` (`CertQRadius.medium`), `1.dp` hairline border, `1.dp` tonal elevation, subtle top-edge `0.5.dp` specular highlight (`HairlineHighlight`).
- **Card Padding:** `18.dp` (`CertQSpacing.cardPadding`).
- **Card-to-Card Spacing:** `14.dp` (`CertQSpacing.bentoGap`).
- **Input Fields (`ClinicalBentoTextField`):** `52.dp` min height, `RoundedCornerShape(14.dp)`, animated border color (`150ms FastOutSlowInEasing`), focus `BringIntoViewRequester` (`120ms` delay), horizontal error shake (`6.dp` amplitude, `48ms` steps), animated `CheckCircle` (`ClinicalTeal`) when valid, `ErrorOutline` + `LiveRegionMode.Polite` error caption when invalid, inline offline suggestion pills (`999.dp` radius).
- **Primary Action Button (`ClinicalPrimaryActionButton`):** `52.dp` min height, `RoundedCornerShape(14.dp)`, vertical gradient (`#1976D2` -> `#1E88E5`), radial cyan ambient glow (`0.16f` alpha), optional `4200ms` diagonal sheen, top-edge specular highlight, press scale `0.97f` (`spring(dampingRatio = 0.72f, stiffness = 380f)`), virtual key haptic, inline `CircularProgressIndicator` (`18.dp`) and `CheckCircle` success state.
- **Secondary / Ghost Buttons (`CertQSecondaryButton`, `CertQGhostButton`):** `48.dp` min height, `RoundedCornerShape(18.dp)` or `14.dp`, `certQPressScale(0.96f)`.
- **Accordions (`AdditionalInstituteDetailsAccordion`, `AdditionalDoctorDetailsAccordion`):** Bento card container with clickable `48.dp+` header row, `Icons.Rounded.ExpandMore` rotating `0f -> 180f` (`200ms`), `expandVertically + fadeIn` / `shrinkVertically + fadeOut`.

### 1.4 Animation & Motion
- **Staggered Entrance (`bentoStaggeredEntrance`):** `16.dp -> 0.dp` Y-translation, `0.98f -> 1.0f` scale (`Spring.DampingRatioNoBouncy`, `StiffnessMediumLow`), `0 -> 1` alpha (`260ms EaseOut`).
- **Card Entrance (`clinicalCardEntrance`):** `10.dp -> 0.dp`, `250ms FastOutSlowInEasing`.
- **Screen Transitions (`CertQNavHost`):** `280ms` horizontal slide (`±fullWidth / 4`) + `220–260ms` fade (`FastOutSlowInEasing`), completely disabled (`EnterTransition.None` / `ExitTransition.None`) under `rememberReducedMotionEnabled()`.
- **Reduced Motion:** `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` disables springs, sheens, pulses, and staggers across all components.

### 1.5 Layout & Insets
- **Horizontal Margins:** `16.dp` (`CertQSpacing.screenHorizontalMargin`).
- **Side-by-Side Fields:** `Row(horizontalArrangement = Arrangement.spacedBy(12.dp))` with `Modifier.weight(1f)` (e.g., City & State, Postal Code & Country).
- **Sticky Action Dock (`ClinicalSaveActionDock`):** Full-width bottom dock with `1.dp` top hairline divider, inline `ClinicalBentoErrorBanner`, and `ClinicalPrimaryActionButton`, respecting `navigationBarsPadding()` and `imePadding()`.

---

## 2. Authoritative Design Source & Existing Fragmentation

### Current Fragmentation Identified
1. **Isolated Onboarding Tokens:** `ClinicalSlateTokens` is `internal` to `feature/onboarding`, forcing `CertificateBentoComponents.kt` to define its own `CertBentoTokens` and `PatientBentoComponents.kt` to mix `CertQTheme` with custom `PatientBentoTextField` / `PatientBentoCard`.
2. **Legacy Material-Only Screens:**
   - `OrganizationScreens.kt` (Institutes & Departments) uses plain `CertQCard`, `CertQFormTextField`, flat `Scaffold` + `TopAppBar`, plain `AssetPickerRow` (not collapsible `"Optional Branding Assets"` accordion, no PDF Letterhead dropdown card in Add/Edit), and lacks department-doctor management in `DepartmentListScreen` / `AddEditDepartmentScreen` / `DepartmentDetailsScreen`.
   - `DoctorScreens.kt` uses plain `CertQCard`, `CertQFormTextField`, lacks `"Doctor Photograph"` and `"Visual Signature"` collapsible cards with 10 MB validation, lacks inline institute/department association + inline department creation inside `AddEditDoctorScreen`, and lacks Doctor-specific `Certificate History` in `DoctorDetailsScreen`.
   - `PatientScreens.kt` uses `"Section 1"`..`"Section 4"` literal headings in `AddEditPatientScreen` and lacks a unified Bento archive screen.
   - `CertificateHistoryScreens.kt` uses `"Certificate Workflows"` / Quick Start tiles on the History/Landing screen (which must be renamed `"Certificate History"` with Quick Start removed on History).
   - `MainScreens.kt` (`MoreScreen` / Settings) uses plain `CertQCard` (`SettingsGroupCard`) instead of Clinical Bento cards and needs structured sections (`Appearance`, `Practice and Organization`, `Security`, `Backup and Restore`, `Application Updates`, `About CertQ`).
   - `FloatingQLauncher.kt`: Q stroke (`0.105f` of `44.dp`) is thin against light/dark surfaces, positioned at fixed `bottom = 116.dp` which can overlap lower content/CTAs, and `GlobalNavigationOverlay` uses a flat alpha scrim without subtle background blur.
3. **Asset Limit Discrepancy:** `InstituteMediaAssetManager.MAX_INPUT_BYTES` is `5 * 1024 * 1024` (5 MB) instead of `10 * 1024 * 1024` (10 MB).

---

## 3. Single-Source-of-Truth Unification Plan

1. **Promote Clinical Bento Tokens into `Color.kt` / `Theme.kt`:**
   - Extend `CertQExtendedColors` with `heroSurface`, `altBackground`, `primaryGradientStart`, `primaryGradientEnd`, `clinicalTeal`, `topSpecular`, `pressBorder`, `subtleText`, `amberSurface`, `onAmberSurface` for both **Dark** (Clinical Slate) and **Light** (Clinical White & Slate) themes with WCAG AA contrast.
   - Keep `ClinicalSlateTokens` as a thin alias or delegate to `CertQTheme.colors` / `CertQColors` so Welcome, Institute Setup, and Doctor Profile Setup retain their exact dark Clinical Slate appearance.
2. **Establish Shared Reusable Bento Components in `core/designsystem/component/`:**
   - `ClinicalBentoComponents.kt`: `BentoCard`, `BentoSectionHeader`, `BentoTextField`, `BentoDropdownField`, `BentoDateField`, `BentoSegmentedSelector`, `BentoExpandableCard`, `BentoSearchField`, `BentoFilterChip`, `BentoStatusBadge`, `BentoInfoPanel`, `BentoEmptyState`, `BentoLoadingState`, `BentoConfirmationDialog`, `BentoPrimaryButton` (reusing the `ClinicalPrimaryActionButton` gradient/glow/sheen/specular language), `BentoSecondaryButton`, `BentoActionDock`, `BentoTopBar`, `BentoResponsiveRow` (adapts side-by-side vs stacked on narrow screens / large font scales).
3. **Enforce 10 MB Asset Limit in Validation Layer:**
   - Update `InstituteMediaAssetManager.MAX_INPUT_BYTES` to `10 * 1024 * 1024` (10 MB) and reuse it for Institute Logo, Custom Letterhead Header, Doctor Photograph, and Visual Signature (preserving PNG alpha).
4. **Apply Unified Design Across All Feature Modules:**
   - Stage C: Institute, Doctor, Department Management
   - Stage D: Patient Management
   - Stage E: Certificate Experience & Dialogs
   - Stage F: Settings & Floating Q Launcher (thicker Q, dark/light contrast, safe positioning, subtle background blur + reduced-motion fallback)

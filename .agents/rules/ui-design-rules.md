---
trigger: always_on
---

# UI Design Rules — CertQ

- **Visual Identity:** Preserve CertQ's official blue and cyan branding ([`assets/branding/icon/icon.png`](../../assets/branding/icon/icon.png), [`assets/branding/logo/logo.png`](../../assets/branding/logo/logo.png)). Splash attribution must read `by ❤️ SuBZeRo`.
- **Anti-Generic UI Rule:** Strictly avoid generic AI-looking dashboards, excessive rounded cards, random gradients, decorative clutter, generic stock illustrations, emoji-based navigation, inconsistent icons, or artificial statistics.
- **Design Tokens:** Use the approved color direction (Midnight Medical Blue, Clinical Blue, Aqua Cyan, Ice Surface, Graphite, Clinical Green) and final tokens defined in `DESIGN_SYSTEM.md`.
- **Floating Island Navigation:** Bottom navigation must use the floating pill/island bar with 5 destinations (`Home`, `Patients`, `New Certificate`, `History`, `More`), elastic selection expansion, gesture navigation insets, and reduced-motion support.
- **Custom Loading Indicator:** Use the custom animated CertQ `Q` indicator for genuinely long operations (PDF generation, backup, restore) and respect system reduced-motion settings.
- **Accessibility:** Ensure WCAG contrast compliance, TalkBack content descriptions, and reduced-motion fallbacks across all animations.

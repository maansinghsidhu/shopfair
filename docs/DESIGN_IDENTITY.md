# ShopFair — Design Identity (`docs/DESIGN_IDENTITY.md`)

## 1. Visual Archetype
**Tactile Instrument — Garage Spec Sheet with Amber Caliper Accents**
ShopFair rejects generic purple Material templates in favor of an automotive diagnostic bay aesthetic: warm technical vellum spec-sheet surfaces in light mode (`#F5F4F0`) and obsidian service-bay carbon surfaces in dark mode (`#141518`), anchored by precision caliper amber (`#D97706` / `#9A4E00`) and cobalt diagnostic blue (`#2563EB` / `#60A5FA`) indicators.

## 2. Verified Color System (WCAG AA >= 4.5:1 Contrast)
### Light Theme (Garage Spec Sheet)
- `Background / Surface`: `#F5F4F0` (Warm Spec Paper)
- `SurfaceContainerLow`: `#ECEAE3` · `SurfaceContainer`: `#E3E0D7` · `SurfaceContainerHigh`: `#DAD6CB`
- `OnSurface / OnBackground`: `#141518` (> 14:1 contrast)
- `OnSurfaceVariant`: `#464952` (> 7.5:1 contrast)
- `Primary`: `#9A4E00` (`onPrimary`: `#FFFFFF`, contrast `6.07:1` on `#9A4E00`, `5.52:1` on `#F5F4F0`)
- `PrimaryContainer`: `#FDE68A` (`onPrimaryContainer`: `#3B1D00`)
- `AmberCaliper` (Gauge / Divider / Non-text Instrument Accent): `#D97706`
- `Secondary`: `#2563EB` (`onSecondary`: `#FFFFFF`, contrast `5.17:1` on `#2563EB`, `4.70:1` on `#F5F4F0`)
- `Tertiary` (Fair Quote Green): `#15803D` (`onTertiary`: `#FFFFFF`, contrast `5.27:1`)
- `Error` (Overcharge Red): `#B91C1C` (`onError`: `#FFFFFF`, contrast `6.21:1`)

### Dark Theme (Service Bay Obsidian)
- `Background / Surface`: `#141518`
- `SurfaceContainerLow`: `#1C1E23` · `SurfaceContainer`: `#23262D` · `SurfaceContainerHigh`: `#2C3039`
- `OnSurface / OnBackground`: `#F3F2EE` (> 15:1 contrast)
- `OnSurfaceVariant`: `#B8BCC6` (> 8.5:1 contrast)
- `Primary`: `#F59E0B` (`onPrimary`: `#141518`, contrast `8.4:1`)
- `PrimaryContainer`: `#78350F` (`onPrimaryContainer`: `#FEF3C7`)
- `Secondary`: `#60A5FA` (`onSecondary`: `#0F172A`, contrast `7.6:1`)
- `Tertiary`: `#4ADE80` (`onTertiary`: `#052E16`)
- `Error`: `#F87171` (`onError`: `#1F0909`)

### Material You Dynamic Color
Supported as an optional toggle in Settings (default **OFF** so ShopFair's signature Garage Spec Sheet palette is unmistakable on first impression).

## 3. Typography & Tabular Numerals
- **Display & Headings (`Space Grotesk`)**: Bold, technical, geometric character for verdict headers, job categories, and instrument labels.
- **Hours, Rates & Currency (`Roboto Mono`)**: Bundled in `res/font/` with `fontFeatureSettings = "tnum"` applied across every labor hour, shop rate, markup ratio, subtotal, gauge readout, and comparison column so live calculations never jitter horizontally.
- **Font Scale Resilience**: Tested up to `150%` (`1.5f`) font scale without clipped text or overlapping controls.

## 4. Navigation Paradigm & Interactive Canvas Engine
- **UX Navigation Paradigm**: **Split-Pane Estimate Workbench & Labor-Rate Gauge**
  - On compact phones (`< 600dp`): Top instrument bezel houses the interactive Canvas gauge + instant cost/savings readout above scrollable line-item controls, paired with a clean 4-destination navigation bar (`Workbench`, `Compare`, `Flat-Rate`, `Settings`).
  - On expanded screens (`>= 600dp` / landscape / tablets): Two-pane split workbench with line-item editor & job presets on the left and live Dual-Arc Tachometer Gauge, tear-down overlap audit, and advisor questions pinned on the right.
- **Signature Compose `Canvas` Control**: **Interactive Dual-Arc Labor-Hour & Parts-Markup Tachometer Gauge**
  - Outer arc (`250°` sweep): Charged labor hours & shop rate load vs. embedded flat-rate benchmark zone (Green -> Amber -> Red) with animated spring needle and tick graduations.
  - Inner arc: Parts markup multiplier (`1.0x–3.0x`) reacting dynamically to OEM vs. Aftermarket vs. Reman switches.
  - Tactile interaction: Dragging/tapping along the gauge arc or tapping rate detent chips adjusts the shop hourly rate and triggers `HapticFeedbackType.TextHandleMove` detents.

## 5. Native Android Superpowers
1. **Static & Dynamic App Shortcuts (`shortcuts.xml` + `ShortcutManagerCompat`)**: Counter-ready shortcuts for `"Check Brake Quote"`, `"Scan New Estimate"`, and `"Flat-Rate Lookup"`, plus dynamic shortcuts for recent saved vehicle quotes.
2. **Android Share Sheet Receiver**: Accepts shared `image/*` photos and `application/pdf` mechanic quotes directly into the Estimate Scanner.
3. **Jetpack Glance Home Screen Widget (`ShopFairGlanceWidget`)**: Displays active quote total, fairness verdict, potential savings, and one-tap deep links to the Workbench or Scanner.

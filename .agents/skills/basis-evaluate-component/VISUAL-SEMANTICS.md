# Visual Semantics & Two-Way Stress Reference

Visual discrimination rules and stress-demo standards for evaluating Basis surfaces, depth, design languages, and components in **Light** and **Dark** modes.

---

## 1. Perceptual Distinction Rules

Every semantic token or axis exposed to consumers must produce an unambiguous visual difference on screen:

### Depth Ladder (`level1` .. `level4`)
- **Light mode (shadow ladder):** Progressively widen vertical separation and soft ambient halo from `level1` to `level4` without diluting `level4` into an invisible wash, applying shadow offsets once (either in transformed path for blur `0.dp` or `Paint.setShadowLayer` for blur `> 0.dp`, never both).
- **Dark mode (color-driven, never shadow-only):** Black drop shadows are invisible on dark `#0D`–`#16` surfaces. Dark elevation steps surface OKLCH lightness monotonically (`level1 < level2 < level3 < level4`) in `basis-theme` while keeping contrast `>= 4.5:1` against content and suppressing muddy drop shadows on non-Neo dark surfaces (including `DarkSurfaceStyle.OledBlack`).

### Design Languages Across Variants (`Tonal`, `Flat`, `Glass`, `Neo`)

| Language | Core Visual Identity | Invariant Required in Both Polarities |
|---|---|---|
| `Tonal` | Surface value separation + polarity-native depth | Light: tonal fill + progressive shadow on elevated. Dark: monotonic tonal luminance lift per depth level, zero drop-shadow mud. |
| `Flat` | Zero elevation shadows; crisp plane boundaries | **Zero shadows drawn** even on `Elevated`. Synthesize `1.dp` `colors.border.default` hairline when no explicit border is resolved so `Flat` never collapses into `Tonal`. |
| `Neo` | Neo-brutalist bold high-contrast perimeter + hard zero-blur offset block | **Preserve `>= 2.dp` high-contrast perimeter** across all variants (including `Outlined` hairlines, unless explicitly styled thicker/custom) **plus** a zero-blur hard offset block (`Black` >= `0.85f` alpha in Light; contrasting highlight block `~0.30f` white alpha in Dark). |
| `Glass` | Optical translucent frosted material over live blurred backdrop | Live `RenderEffect` backdrop blur on API 31+ over `Modifier.basisBackdrop` (graceful optical fallback on API 24–30), polarity-adaptive frost tint, diagonal sheen + upper catchlight + `TopLeft -> BottomRight` specular rim, and contrast-selected ink against composited backdrop. |

### Backdrop, Brand & Inverse Ink Contrast
- `Glass` content color (`LocalBasisContentColor`) composites frost tint at `language.alpha` over `LocalBasisBackdropColor` (fallback `colors.surface.default`), picking the highest-contrast candidate across `[resolvedContent, inverseContent, defaultContent]`.
- `Inverse` and bright `brand.primary` (e.g. `#FFD60A` yellow) surfaces must select contrast-safe foreground ink (`>= 4.5:1`)—never assume `colors.content.inverse` contrasts with `brand.primary` in Light mode.
- Gradient finishes select the maximin ink candidate across stops (`maxBy { stops.minOf(::contrastRatio) }`). Report wide-luminance gradients transparently when no single ink reaches `4.5:1` across every stop.

---

## 2. Structuring the Two-Way Showcase (`demo-app`)

Split showcase files into modular composables (`<Name>ShowcaseScreen.kt` + `<Name>ShowcaseSections.kt`) so zero Detekt complexity warnings occur:

### Part A — Supported Semantic Matrix (Way 1)
1. **Variant × Language Matrix:** Every variant paired with `Tonal`, `Flat`, `Neo`, and `Glass` in Light and Dark.
2. **Glass Over Vivid & Dark Backdrops:** Nested `Glass` cards over light, dark, saturated, and multi-stop gradient containers wired with `Modifier.basisBackdrop(state)` + `LocalBasisBackdrop` + `LocalBasisBackdropColor`.
3. **Depth Ladder:** `level1..level4` stacked visibly in Light and Dark.
4. **Interactive States & Finishes:** Resting, hovered, pressed, focused, disabled, selected, error, loading, plus `SurfaceFinish.Gradient`.
5. **100+ Instance Dense Stress Grid:** Multi-column mixed-variant/language grid with unclipped cell labels and `statusBarsPadding()` / `navigationBarsPadding()` clearance.

### Part B — 6-System Emulation Lab (Way 2)
Configure `BasisTheme(intent = ...)` + public component APIs only (zero raw hex/dp overrides on components) across:
1. Material Expressive Tonal
2. Apple Frosted Glass
3. Neo-Brutalist Editorial
4. Swiss Structural Flat
5. High-Density Enterprise Fintech (`Compact` + `tabularMetadata`)
6. WCAG AAA High-Contrast Accessible (`highContrast = true`, `fontScale = 1.75f`, `reducedMotion = true`)

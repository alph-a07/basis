# Visual Semantics & Two-Way Stress Reference

Visual discrimination rules and stress-demo standards for evaluating Basis surfaces, depth, design languages, and components in **Light** and **Dark** modes.

---

## 1. Perceptual Distinction Rules

Every semantic token or axis exposed to consumers must produce an unambiguous visual difference on screen:

### Depth Ladder (`level1` .. `level4`)
- **Light mode (calibrated shadow ladder):** Progressively widen vertical separation and soft ambient halo from `level1` to `level4` without diluting `level4` into an invisible wash, applying `ShadowLayer` offsets once (either in transformed path for blur `0.dp` or `Paint.setShadowLayer` for blur `> 0.dp`, never both).
- **Dark mode (color-driven, never shadow-only):** Black drop shadows are invisible on dark `#0D`–`#16` surfaces. Dark elevation steps surface OKLCH lightness monotonically (`level1` < `level2` < `level3` < `level4`) in `basis-theme` while keeping lightness dark-polarity safe (contrast `>= 4.5:1` against content) and suppressing drop shadows on non-Neo dark surfaces.

### Design Languages Across Variants (`Tonal`, `Flat`, `Glass`, `Neo`)
Each language must remain visually unmistakable across **every** compatible variant (`Default`, `Elevated`, `Recessed`, `Outlined`, `Inverse`) in both polarities:

| Language | Core Visual Identity | Invariant Required in Both Polarities |
|---|---|---|
| `Tonal` | Surface value separation + polarity-native depth | Light: tonal fill + calibrated shadow on elevated. Dark: monotonic tonal luminance lift per depth level, zero drop-shadow mud. |
| `Flat` | Zero elevation shadows; crisp plane boundaries | **Zero shadows drawn** even on `Elevated`. When no explicit border is resolved, synthesize `1.dp` `colors.border.default` hairline so `Flat` never collapses into `Tonal`. |
| `Neo` | Neo-brutalist bold high-contrast perimeter + hard zero-blur offset block | **Always preserve `>= 2.dp` high-contrast perimeter** (even over `Outlined` variant hairlines unless explicitly styled thicker/custom) **plus** a zero-blur hard offset block (`Black` >= `0.85f` alpha on light canvases, contrasting slate highlight block `~0.30f` white alpha on dark canvases). |
| `Glass` | Optical translucent frosted material over live blurred backdrop | Real live `RenderEffect` backdrop blur on API 31+ over `Modifier.basisBackdrop` / gradient surfaces (graceful optical fallback on API 24–30), **polarity-adaptive** frost tint when `fallbackSurface` is omitted (never hardcoded light grey in Dark mode), diagonal frosted sheen + upper inner catchlight + `TopLeft -> BottomRight` directional specular rim gradient, and contrast-selected ink against composited backdrop. |

### Backdrop & Ink Contrast (`Glass` and Gradient Surfaces)
- `Glass` content color (`LocalBasisContentColor`) composites the resolved frost tint at `language.alpha` over the actual backdrop (`LocalBasisBackdropColor` fallback `colors.surface.default`), selecting the highest-contrast candidate across `[resolvedContent, inverseContent, defaultContent]` so `Inverse` variants stay readable even when resolved and inverse inks match.
- Decorative panels and gradient cards behind `Glass` in demos must pair `Modifier.basisBackdrop(state)` + `LocalBasisBackdrop` + `LocalBasisBackdropColor` so live blur and ink contrast are genuinely exercised.
- Gradient finishes select the maximin ink candidate across stops (`maxBy { stops.minOf(::contrastRatio) }`). Report wide-luminance gradients transparently when no single ink reaches `4.5:1` across every stop.

---

## 2. Structuring the Two-Way Demo

Organize component showcase screens cleanly into modular section composables (avoiding monolithic functions that trigger Detekt complexity suppressions):

### Part A — Supported Semantic Matrix (Way 1)
1. **Variant × Language Matrix:** Pair every variant (`Default`, `Elevated`, `Recessed`, `Outlined`, `Inverse`) against every `DesignLanguage` (`Tonal`, `Flat`, `Neo`, `Glass`) in Light and Dark.
2. **Glass Over Vivid & Dark Backdrops:** Render nested `Glass` cards over light, dark, saturated, and patterned/orb gradient containers wired with `Modifier.basisBackdrop(state)` + `LocalBasisBackdropColor`.
3. **Depth & Surface Lift Ladder:** `level1` through `level4` stacked visibly in both Light (shadow progression) and Dark (tonal lightness progression).
4. **Finishes & Theme-Wide Language Propagation:** `SurfaceFinish.Gradient` and theme-level `DesignIntent(language = ...)` across all variants.
5. **High-Density Perf Grid (`100+` mixed instances):** Compact multi-column grid mixing variants and languages with small cell padding (`2.dp`–`4.dp`) so every numeric label stays 100% visible without clipping, and system bars (`statusBarsPadding`, `navigationBarsPadding`) never overlap content.

### Part B — Design-Language Emulation Lab (Way 2)
Build explicit emulation cards configuring `BasisTheme(intent = ...)` + public component APIs without modifying component internals:
- **Material Tonal:** Branded `#6750A4` intent + `Elevated`.
- **Apple Frosted:** Live blurred multi-stop backdrop (`Modifier.basisBackdrop`) + nested `DesignLanguage.Glass()`.
- **Neo-Brutalist Editorial:** Theme-wide `DesignLanguage.Neo` across `Elevated` and `Outlined` variants.
- **Swiss Structural Flat:** Theme-wide `DesignLanguage.Flat` across `Elevated` and `Default` variants.

Log any missing knob, surface saturation limit, or unrepresentable treatment honestly as a **Lower-Layer Gap**.

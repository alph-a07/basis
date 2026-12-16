---
name: basis-evaluate-component
description: Evaluate Basis Compose components and lower theme layers (`basis-theme`, primitives, modifiers) using a two-way stress demo (supported semantic matrix and 6-system design-language emulation), physical Android device verification across light and dark modes, `dumpsys gfxinfo` + Perfetto frame-timeline profiling, and API elegance audit. Use when validating or fixing visual rendering, dark mode depth, `DesignLanguage` (`Tonal`, `Flat`, `Glass`, `Neo`) distinction, component versatility, demo coverage, or real-hardware frame pacing and jank.
---

# Basis Evaluate Component (Workflow W4)

Hands-on visual, versatility, consumer-ergonomics, and real-hardware performance verification workflow for Basis components, modifiers, and theme primitives. Complements [`basis-create-component`](../basis-create-component/SKILL.md).

Core discipline:
1. **Fix at root, never fake in the demo.** Trace visual collapses, dark-mode contrast failures, or jank spikes down through `Basis<Name>` → `Modifier.Node` / primitives → `ComponentStage` / `EnforceStage` / `DeriveStage` and fix the owning layer.
2. **Performance > Theoretical Elegance on conflict.** Optimize via geometry/brush/layer caching and draw-phase state reads first; if real-hardware frame budgets still miss, simplify the flourish cleanly and report the measured gain.

## Disclosed References

- [`VISUAL-SEMANTICS.md`](VISUAL-SEMANTICS.md) — Perceptual Light/Dark distinction rules, `Tonal`/`Flat`/`Glass`/`Neo` invariants, backdrop ink contrast, and Two-Way Showcase architecture.
- [`DEVICE-PROFILING.md`](DEVICE-PROFILING.md) — Physical `adb` Light/Dark full-scroll capture, `dumpsys gfxinfo` percentile evaluation (`parse_gfxinfo_perfetto.py`), Perfetto FrameTimeline tracing, and `Modifier.Node` draw-allocation audit.

---

## Stage 1 — Map the Stack Under Test

1. Run `python3 scripts/agent/query_graphs.py --symbol <BasisName> --neighbors` to map `Basis<Name>` → `Modifier.Node` / primitives → `basis-theme` stages.
2. Enumerate supported axes (`variant`, `DesignLanguage`, `DepthTokens` `level1..level4`, `SurfaceFinish`, `StateId`, nested/backdrop contexts) and consumer `BasisIntent` levers (`ComponentStylePatch`, `TokenOverrides`).
3. Audit current tests and demo coverage to see what is already verified vs. assumed in unit tests.

**Done when:** Every rendered property is mapped to its token or draw owner, and all supported axes are enumerated.

## Stage 2 — Build / Audit the Two-Way Stress Demo (`demo-app`)

Using **public APIs only** (zero raw hex/dp workarounds, zero `@Suppress` annotations):
- **Way 1 (Supported Combinatorial Matrix):** Every `variant × DesignLanguage` cell, `level1..level4` depth ladder, `Solid` & `Gradient` finishes, interactive states (`Default`, `Hovered`, `Pressed`, `Focused`, `Disabled`, `Selected`, `Error`, `Loading`), rich `BasisBackdropBox` / `Modifier.basisBackdrop` containers, system bar insets cleared, and a `100+` mixed-instance stress grid with unclipped labels.
- **Way 2 (6-System Versatility Emulation Probe):** Configure purely via `BasisIntent` + public component APIs:
  1. *Material Expressive Tonal* (`#6750A4`, `RadiusFeel.Rounded`, `DesignLanguage.Tonal`)
  2. *Apple Frosted Glass* (multi-stop backdrop + `DesignLanguage.Glass`)
  3. *Neo-Brutalist Editorial* (`RadiusFeel.Sharp`, `TypographyFeel.Editorial`, `DesignLanguage.Neo`)
  4. *Swiss Structural Flat* (`NeutralTone.Pure`, `DesignLanguage.Flat`)
  5. *High-Density Enterprise Fintech* (`DensityFeel.Compact`, `tabularMetadata = true`, OpenType `"tnum"`)
  6. *WCAG AAA High-Contrast Accessible* (`BasisEnvironment(highContrast = true, fontScale = 1.75f, reducedMotion = true)`)
  Classify each as **Achieved**, **Friction**, or **Blocked**.

**Done when:** Both Way 1 and Way 2 compile cleanly, use public APIs only, and contain zero `@Suppress` or demo-local visual faking.

## Stage 3 — Physical Device Sweep (`Light` + `Dark`) & Root-Cause Loop

Follow [`DEVICE-PROFILING.md`](DEVICE-PROFILING.md) §2:
1. Record initial `adb shell cmd uimode night`.
2. Capture 100% of scrollable height (`top -> bottom footer`) in Light (`night no`) and Dark (`night yes`) until consecutive frames match; restore initial `uimode`.
3. Verify every pass threshold below; fix any failure at the owning layer, add regression tests, reinstall, and re-sweep.

## Stage 4 — Perfetto + `gfxinfo` Hardware Loop & API Elegance Audit

Follow [`DEVICE-PROFILING.md`](DEVICE-PROFILING.md) §3–§4:
1. Verify zero allocations inside `DrawScope` and balanced `GraphicsLayer` release in `onDetach()`.
2. Capture `dumpsys gfxinfo <pkg> framestats` (evaluated via `python3 scripts/agent/parse_gfxinfo_perfetto.py`) + 8-second `.perfetto-trace` during rapid `100+` grid flings in Light and Dark.
3. Diagnose slow UI/`RenderThread`/GPU slices, fix hotspots, and re-trace to prove budget compliance.
4. **Elegance & architecture audit:** automatic Light/Dark polarity without caller branching, semantic APIs with zero leaky styling bags, single-source enforcement, minimal hot-path indirection.

**Done when:** Draw allocations are eliminated, re-traces meet pass thresholds in both polarities (performance-first trims documented), and elegance invariants hold.

---

## Binary Pass Thresholds

| Criterion | Pass Threshold |
|---|---|
| **Sweep coverage** | 100% `top -> bottom` screenshots pulled & inspected in Light and Dark; original `cmd uimode night` restored. |
| **Depth discrimination** | Light `L1..L4`: progressive shadow separation, zero double offset. Dark `L1..L4`: monotonic tonal lightness lift (`L1 < L2 < L3 < L4`), `>= 4.5:1` ink contrast, zero drop-shadow mud. |
| **Language separation** | `Tonal`, `Flat` (0 shadow + crisp `1.dp` synthesized border when unbordered), `Neo` (`>= 2.dp` contrasting perimeter + crisp Light/Dark hard offset across all variants incl. `Outlined`), and `Glass` read distinctly in both modes. |
| **Glass & Brand contrast** | Polarity-adaptive frost tint, live API 31+ `RenderEffect` blur over `basisBackdrop`, directional specular rim, `>= 4.5:1` ink across light/dark/yellow-brand surfaces. |
| **Frame pacing (`parse_gfxinfo_perfetto.py`)** | GPU `P95 <= 8.0ms`, `P99 <= 10.0ms`. UI Release: `P50 <= 6.0ms`, `P95 <= 12.0ms`, `P99 <= 16.6ms`, jank `<= 2.0%`. Debug sanity: `P50 <= 10.0ms`, `P95 <= 24.0ms` (explicitly labeled). |
| **Perfetto FrameTimeline** | `0` unresolved app-owned `App Deadline Missed` slices; `0` per-frame draw allocations. |
| **Demo & legibility** | Zero clipped labels in 100+ grids; zero system-bar collisions; contrast `>= 4.5:1` (or documented maximin best-case on wide gradients); zero `@Suppress` in showcase/component. |
| **Automated checks** | `ktlintCheck` ✓, `detekt` 0 issues ✓; affected unit tests + `connectedDebugAndroidTest` 100% pass; `verifyAll` / `releaseApiDump` / `generateDocsJson` when public API or docs change. |

---

## Output Report Format

```markdown
## Component Evaluation: <BasisName>
- **Verdict:** PASS | FAIL | PARTIAL (accepted lower-layer deferrals only)
- **Device & Build:** <model / Android API / refresh rate / release|debug>
- **Minimal failure flags (for `basis-create-component` §12):** <none | bullet list with owning layer>
- **Way 1 — Visual Matrix (Light & Dark):** <PASS | FAIL — details>
- **Way 2 — 6-System Versatility Emulation:**
  - Material Expressive Tonal: <Achieved | Friction | Blocked> — <API path / gap>
  - Apple Frosted Glass: <Achieved | Friction | Blocked> — <API path / gap>
  - Neo-Brutalist Editorial: <Achieved | Friction | Blocked> — <API path / gap>
  - Swiss Structural Flat: <Achieved | Friction | Blocked> — <API path / gap>
  - High-Density Enterprise Fintech: <Achieved | Friction | Blocked> — <API path / gap>
  - WCAG AAA High-Contrast Accessible: <Achieved | Friction | Blocked> — <API path / gap>
- **Elegance & Consumer Ergonomics:** <call-site line count, ambient ink behavior, zero styling leaks>
- **Performance (Measured — `parse_gfxinfo_perfetto.py` + Perfetto):**
  - Light scroll: <frames, jank %, UI P50/P90/P95/P99 ms, GPU P50/P95/P99 ms, build type>
  - Dark scroll: <frames, jank %, UI P50/P90/P95/P99 ms, GPU P50/P95/P99 ms, build type>
  - Perfetto hotspots & re-trace delta: <trace artifact path, FrameTimeline jank count/cause, top Choreographer/RenderThread hotspots & re-trace delta>
  - Perf > Elegance trade-offs: <none | simplified flourish + ms improvement>
- **Lower-Layer Proposals:** <none | concrete basis-theme / modifier items>
- **Verification & Cleanup:** <commands + exact pass counts; temp screenshots/traces removed; device `cmd uimode night` restored>
```

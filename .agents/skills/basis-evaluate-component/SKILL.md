---
name: basis-evaluate-component
description: Evaluate Basis Compose components and lower theme layers (`basis-theme`, primitives, modifiers) using a two-way stress demo (supported semantic matrix and external design-language emulation), physical Android device verification across light and dark modes, `dumpsys gfxinfo` + Perfetto frame-timeline profiling, and API elegance audit. Use when validating or fixing visual rendering, dark mode depth, `DesignLanguage` (`Tonal`, `Flat`, `Glass`, `Neo`) distinction, component versatility, demo coverage, or real-hardware frame pacing and jank.
---

# Basis Evaluate Component

Rigorous hands-on verification and stress-testing workflow for Basis components and the lower theme/primitive stack. Complements [`basis-create-component`](../basis-create-component/SKILL.md) (which owns specs, KDoc, sidecars, and G1–G11 sign-off gates): this skill tests whether a component **looks right, behaves distinctly, bends cleanly across design languages, and runs smoothly on real hardware**, emitting minimal failure flags back to the create workflow.

Core discipline:
1. **Fix at root, never fake in the demo.** Trace visual collapses, dark-mode breaks, jank spikes, or missing styling hooks down through `Basis<Name>` → `Modifier.Node` / primitives → `ResolvedStyle` / `ComponentStage` / `EnforceStage` / `ColorBases` / `BaseTables` and fix or report the owning layer.
2. **Performance and elegance are both non-negotiable; performance wins on conflict.** Write idiomatic, minimal-surface APIs without paying per-frame allocation, extra layout passes, or unbounded GPU overdraw. When a visual treatment or abstraction threatens frame budgets on real hardware even after caching and optimization, trim or scope the visual flourish cleanly and document the trade-off rather than shipping jank.

## Disclosed references

Load these only when entering their branch:

- **Visual contracts, matrix rules & design-language benchmarks:** [`VISUAL-SEMANTICS.md`](VISUAL-SEMANTICS.md) — reach when auditing or fixing Dark/Light rendering, depth separation, `Tonal`/`Flat`/`Glass`/`Neo` optics, backdrop contrast, or structuring the two-way showcase.
- **Physical device verification & Perfetto/`gfxinfo` protocol:** [`DEVICE-PROFILING.md`](DEVICE-PROFILING.md) — reach when capturing full Light/Dark screenshots via `adb`, recording and analyzing Perfetto traces + `dumpsys gfxinfo`, or auditing `Modifier.Node` draw allocations.

---

## Stage 1 — Map the Stack Under Test

1. Use the repository graphs (`.ua/knowledge-graph.json`, `graphify-out/graph.json`) to trace `Basis<Name>` public surface → backing `Modifier.Node` / primitives → `basis-theme` resolution (`ComponentStage`, `EnforceStage`, `ScalarDerivation`, `ColorDerivation`, `BaseTables`).
2. List the component's **supported axes** (variants, `DesignLanguage`, `DepthTokens` levels, finishes, sizes, interactive/semantic states, nested/backdrop contexts) and **lower-layer levers** (`BasisIntent` axes, `ComponentStylePatch`, `TokenOverrides`).
3. Audit current tests and demo coverage to see what is already verified vs. assumed in unit tests.

**Done when:** Every rendered property is mapped to its token or draw owner, and all supported axes are enumerated.

---

## Stage 2 — Build / Audit the Two-Way Stress Demo

Structure the component's showcase in `demo-app` around **two distinct stress suites** using only public `basis-components` and `basis-theme` APIs (zero raw `dp`/`hex`/shape literals masking component bugs, zero `@Suppress` annotations to dodge Detekt complexity rules — extract clean section composables). Follow [`VISUAL-SEMANTICS.md`](VISUAL-SEMANTICS.md).

### Way 1: Supported Combinatorial Semantic Matrix
- Cover all `variant × DesignLanguage` cells, depth ladder (`level1`..`level4`), finishes (`Solid`, `Gradient`), interactive/disabled/error states, and nested or arbitrary non-surface backdrops (`Modifier.basisBackdrop` + `LocalBasisBackdrop` + `LocalBasisBackdropColor`).
- Include a 100+ mixed-instance stress grid with unclipped readable cell labels.
- Verify system bar clearance (`statusBarsPadding()`, `navigationBarsPadding()`).

### Way 2: External Design-Language Emulation Probe
Compose at least **4 distinct aesthetic systems** purely via `BasisIntent` (`IdentityIntent`, `DesignIntent`, `ControlIntent`) and public component parameters (Material Tonal, Apple Frosted over rich backdrop, Neo-Brutalist Editorial, Swiss Structural Flat). Classify each as **Achieved**, **Friction**, or **Blocked**.

**Done when:** Both Way 1 and Way 2 sections compile cleanly, use public APIs only, and contain zero local linter suppressions or demo-local visual faking.

---

## Stage 3 — Device Verification (Light + Dark) & Root-Cause Fixes

Follow [`DEVICE-PROFILING.md`](DEVICE-PROFILING.md):

1. Build and install `demo-app` on physical hardware (`adb`).
2. Capture **100% of scrollable height** (`top -> bottom footer`) in Light (`cmd uimode night no`) and Dark (`cmd uimode night yes`), restoring the original night mode afterwards. Never truncate sweeps mid-list.
3. Visually inspect pulled PNGs for every pass threshold below; fix failures at their owning layer (`basis-theme` or `basis-components`), add matching tests, reinstall, and re-verify both modes.

---

## Stage 4 — Perfetto Trace Loop, Elegance & Draw-Phase Audit

Run the tight **Measure → Trace → Fix → Re-trace** loop per [`DEVICE-PROFILING.md`](DEVICE-PROFILING.md):

1. **Draw-phase & allocation audit:** Verify zero allocations inside `DrawScope` (`Path`, `Matrix`, `Brush`, `Stroke`, `Paint` cached on key change; per-node `Paint`, zero shared mutable singletons; `GraphicsLayer` released in `onDetach()`). Verify stable parameters and memoized resolution at theme entry (`BasisTheme.components`).
2. **Hardware `gfxinfo` + Perfetto capture:** Collect `dumpsys gfxinfo <pkg> framestats` AND record a `.perfetto-trace` (`android.surfaceflinger.frametimeline` + `linux.ftrace` atrace for `gfx`/`view`/`wm`/`am`/`dalvik`/`sched`) during active 100+ item flings and key animated interactions in **both Light and Dark** modes (`debug` vs `release` explicitly labeled).
3. **Trace diagnosis & re-trace:** Inspect SurfaceFlinger actual-vs-expected frame timelines and UI/`RenderThread` slices (`Choreographer#doFrame`, Compose recomposition/layout, `DrawFrame`, blur passes, GC) for every slow frame. Fix root hotspots (or simplify the visual treatment if `performance > elegance` requires it) and capture a fresh trace confirming the gain.
4. **Elegance & architecture audit:** Confirm automatic Light/Dark polarity without caller branching, semantic APIs with zero leaky styling bags, single-source enforcement, and minimal hot-path indirection.

**Done when:** Draw allocations are eliminated, Perfetto + `gfxinfo` re-traces meet pass thresholds in both polarities (with any performance-first visual trim explicitly documented), and elegance invariants hold.

---

## Pass Thresholds (Binary Gate)

Every gate requires `PASS` on physical hardware (except explicit documented lower-layer blocks escalated for decision):

| Criterion | Pass Threshold |
|---|---|
| **Sweep coverage** | Full `top -> bottom` screenshots pulled and inspected in both Light and Dark; original `cmd uimode night` restored. |
| **Depth discrimination** | Light `L1..L4` shows progressive shadow separation without double offset; Dark `L1..L4` shows monotonic color-driven surface lightness (`L1 < L2 < L3 < L4`, contrast `>= 4.5:1` with content, zero drop-shadow mud). |
| **Language separation** | `Tonal`, `Flat` (0 shadow + crisp border), `Neo` (`>= 2.dp` contrasting perimeter + visible Light/Dark hard offset across all variants incl. `Outlined`), and `Glass` read distinctly in both modes. |
| **Glass fidelity** | Polarity-adaptive tint by default (no hardcoded single-polarity fallback), live API 31+ `RenderEffect` blur when over `basisBackdrop` / gradient backdrop, directional specular catchlight rim + frost sheen, readable ink across backdrops. |
| **Demo & legibility** | Zero clipped labels in 100+ stress grids; zero system bar collisions; contrast `>= 4.5:1` (or documented maximin best-case on wide gradients); zero `@Suppress` in showcase/component. |
| **Way 2 versatility** | All 4 target languages attempted via public APIs; every friction/blocker logged accurately as a lower-layer gap. |
| **Frame pacing (`gfxinfo`)** | Zero per-draw allocations & zero leaked layers. GPU `P95 <= 8ms` / `P99 <= 10ms`. UI thread (`Release`): `P95 <= 12ms`, `P99 <= 16.6ms` (60 Hz), jank `<= 2%`; (`Debug` dev sanity): `P50 <= 10ms`, `P95 <= 24ms` (labeled `debug`). |
| **Perfetto trace loop** | Active scroll/interaction `.perfetto-trace` inspected per mode; zero unresolved app-owned `App Deadline Missed` / UI-or-RenderThread stall spikes (`performance > elegance` applied & re-traced when conflicts arise). |
| **Automated checks** | `ktlintCheck` ✓, `detekt` 0 issues ✓, affected unit tests + `connectedDebugAndroidTest` 100% pass; `verifyAll` / `releaseApiDump` / `generateDocsJson` when public API or docs change. |

---

## Output Report Format

Emit this exact report at completion. Populate **`Minimal failure flags`** concisely for direct handoff into [`basis-create-component`](../basis-create-component/SKILL.md) §12:

```markdown
## Component Evaluation: <BasisName>

- **Verdict:** PASS | FAIL | PARTIAL (blocked lower-layer items only)
- **Device & Build:** <model / OS API / resolution / release|debug>
- **Minimal failure flags (for `basis-create-component` §12):** <none | bullet list of FAIL/BLOCKED items with owning layer>
- **Way 1 — Visual Matrix (Light & Dark):** <PASS | FAIL — depth L1..L4, Tonal/Flat/Neo/Glass parity, glass blur/optics, backdrop ink, grid labels, insets>
- **Way 2 — Design-Language Emulation:**
  - Material Tonal: <Achieved | Friction | Blocked> — <API path / gap>
  - Apple Frosted: <Achieved | Friction | Blocked> — <API path / gap>
  - Neo-Brutalist Editorial: <Achieved | Friction | Blocked> — <API path / gap>
  - Swiss Structural Flat: <Achieved | Friction | Blocked> — <API path / gap>
- **Elegance & Architecture:** <API ergonomics, polarity automation, single-source compliance>
- **Performance (Measured — gfxinfo + Perfetto):**
  - Light scroll: <frames, jank %, UI P50/P90/P95/P99 ms, GPU P50/P99 ms, build type>
  - Dark scroll: <frames, jank %, UI P50/P90/P95/P99 ms, GPU P50/P99 ms, build type>
  - Perfetto trace analysis: <trace artifact path, FrameTimeline jank count/cause, top Choreographer/RenderThread hotspots & re-trace delta>
  - Perf > Elegance trade-offs: <none | simplified flourish + measured frame improvement>
  - Draw/allocation audit: <PASS | FAIL — cached items, paint/layer lifecycle>
- **Lower-Layer Gaps / Follow-ups:** <none | concrete `basis-theme` or primitive proposals>
- **Verification & Cleanup:** <commands + exact pass counts; temp screenshots/traces removed; device `cmd uimode night` restored>
```

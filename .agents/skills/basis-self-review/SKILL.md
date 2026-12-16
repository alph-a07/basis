---
name: basis-self-review
description: Mandatory pre-exit adversarial audit executed before completing ANY code, theme, API, or documentation task. Runs `audit_zero_defect.py` plus an 8-Lens fresh-context diff audit to ensure subsequent human or automated reviews flag minimal-to-zero issues.
---

# Basis Mandatory Adversarial Self-Review (Workflow W8)

**When to run:** Mandatory on **every** task after domain implementation/tests pass and **before** running `python3 scripts/agent/agent_gate.py signoff`.

Authoring models naturally overlook subtle regressions in code they just wrote. This workflow forces a cold, adversarial audit of the workspace diff across **8 orthogonal lenses** so post-application reviews find minimal-to-zero defects.

---

## Phase 1 — Deterministic 8-Check Static Audit (Zero Tolerance)

Run:
```bash
python3 scripts/agent/agent_gate.py audit
```
This executes `audit_zero_defect.py`, `check_compose_stability.py` (when compiler reports exist), and `check_root_markdown_ssot.mjs`. Every single violation (`exit != 0`) MUST be fixed at its owning layer before proceeding to Phase 2.

---

## Phase 2 — Fresh-Context 8-Lens Adversarial Diff Audit

If your agent harness supports spawning an isolated read-only subagent, launch a fresh reviewer subagent with **only** the task prompt, `git diff` (or changed file list), and the 8 lenses below—giving it zero authoring bias and instructing it strictly to find bugs. In single-agent harnesses, re-read every changed file from top to bottom against each of the 8 lenses:

### Lens 1: End-to-End Wire-Through & Dead-Knob Check
- Is every new/modified property on `BasisIntent`, `BasisEnvironment`, `ColorTokens`, `TypographyTokens`, `MotionTokens`, or `*StylePatch` actually read in a resolution stage, exposed in `BasisTheme` (`basis-components`), and emitted in `docs-runtime`?
- Does a unit test prove `input = A` and `input = B` produce distinct terminal outputs (not just constructor equality)?

### Lens 2: Consumer Call-Site Ergonomics & Contrast Safety
- Write out a realistic consumer snippet calling the new/changed API. How many lines, imports, `.toDp()` conversions, or `CompositionLocalProvider` wrappers did it take? Can a sensible default or overload cut that ceremony in half without exposing raw styling parameters?
- What happens under **Light mode + `#FFD60A` Yellow brand**? Under **Dark mode + `OledBlack`**? Inside **`BasisSurface(variant = SurfaceVariant.Inverse)`**? Inside **`DesignLanguage.Glass`**? Is foreground ink guaranteed `>= 4.5:1` without manual `.copy(color = ...)` traps?

### Lens 3: KDoc Behavioral Exactness
- Read every KDoc sentence on touched declarations and compare it against the actual implementation:
  - Does KDoc claim an input throws `IllegalArgumentException` while code silently `.coerceIn(...)`s (or vice versa)?
  - Does KDoc claim visual size grows when code expands invisible hit bounds (`touchBoundsExpansion`)?
  - Are units (`dp`, `em`, `ms`), valid ranges, `null` behavior, `[Bracketed]` links, `@property`, and `@throws` 100% accurate?

### Lens 4: Binary Compatibility & ABI Surface Hygiene
- Inspect `basis-components/api/basis-components.api` and `basis-theme/api/basis-theme.api`:
  - Were any pre-existing lines deleted or altered?
  - Did any `public data class` (`copy$default`), `public fun <init>` on `*Ambient`/`*Locals`/`BasisDiagnostics`, `Basis*Doc` annotation, or bare `java/util/List|Set|Map` slip into `.api`?
  - Are helper functions/classes `internal` or `private` unless intentionally part of the public `Basis*` contract?

### Lens 5: Compose Runtime Stability, Caching & GPU Frame Budget
- Check every `remember(...)` key in touched `@Composable` functions: could a fast-changing or orthogonal flag (like `useDarkTheme` or animated progress) invalidate an expensive cache unnecessarily?
- Check every `Modifier.Node` and `DrawScope`: are `Outline`, `Path`, `Stroke`, `Brush`, and `Matrix` cached outside `draw()`? Is `Paint` per-node? Is every `obtainGraphicsLayer()` paired with `releaseGraphicsLayer()` in `onDetach()`?
- Does `@Preview` (`LocalInspectionMode.current == true`) render without crashing on custom fonts or missing platform services?

### Lens 6: Accessibility, Multi-Input & Host Environment Resilience
- Touch target `>= 48.dp`? Focus ring unclipped around the resolved shape and keyboard-only? `PointerIcon.Hand` / `PointerIcon.Text` set?
- Tested at `fontScale = 2.0f` (zero clipped text or fixed-height overflow), RTL `LayoutDirection.Rtl`, `reducedMotion = true`, and `highContrast = true` (`>= 7.0:1`)?

### Lens 7: Cross-Platform, Studio & SSoT Parity
- Does JVM output match JS output bit-for-bit (`:basis-theme:allTests`, `:docs-runtime:allTests`)?
- Does `ThemeInterchange` JSON round-trip (`encode` → `decode` → `resolve`) preserve the exact output?
- Do `verifyDocsJson`, `docs-model` tests, `docs-fumadocs` tests, and `check_root_markdown_ssot.mjs` pass with zero banned words from `docs/STYLE_GUIDE.md`?

### Lens 8: Mutation Survival & Scope Tightness
- For every non-trivial `if`/`when`/clamp/calculation added in this task, ask: **"If I comment out this branch, which exact test fails?"** If no test fails, write the missing test immediately.
- Confirm zero `@Suppress` annotations added, zero drive-by unrelated edits, and zero pre-existing test/golden modifications.

---

## Phase 3 — Loop Until Zero Findings, Then Sign Off

If **any** lens flags an issue:
1. Fix the root cause in its owning layer.
2. Re-run Phase 1 & Phase 2 on the updated diff until **0 findings** remain.
3. Run `python3 scripts/agent/agent_gate.py signoff` and include the emitted `BASIS-SIGNOFF-SHA256:<digest>` receipt in the task output.

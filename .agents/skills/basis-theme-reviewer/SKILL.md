---
name: basis-theme-reviewer
description: Audit, refine, and extend the Basis KMP theme resolution engine (`basis-theme`), Compose theme bridge (`BasisTheme`), and CSS emitter (`docs-runtime`). Enforces 10-stage pipeline symmetry, OKLCH contrast math, end-to-end knob wire-through, JVM/JS bit-exact parity, and the 6-Persona Consumer Stress Matrix.
---

# Basis Theme Engine Reviewer & Fixer (Workflow W2)

Ensures `basis-theme`, `BasisTheme` (`basis-components`), and `docs-runtime` resolve every consumer configuration deterministically, ergonomically, and without silent no-op knobs or contrast failures.

---

## 1. Strict 10-Stage `ResolutionPipeline` Contract

Never leak logic across stage boundaries:

1. `NormalizeStage` — Schema migration (`IntentMigrator`), NaN/infinite/range sanitization, environment diagnostics (`ReportEntry`). Zero color math.
2. `IdentityStage` — Brand `ColorSpec` → gamut-clamped `Oklch`, chroma-driven `BrandPresence`, `SupportingColors` harmonic anchors.
3. `FontStage.plan` — `GoogleFontCatalog` scoring, role assignment (`structure`, `content`, `metadata`), custom font validation.
4. `BaseStage` (Light & Dark) — Neutral hue seeding (`NeutralTone`) + `BaseTables` ladders (`ColorBases`, `NeutralTargets`, scalars).
5. `DeriveStage` (Light & Dark) — `DesignIntent` modulation (`DensityFeel`, `RadiusFeel`, `TypographyFeel`, `MotionFeel`, `TactileFeel`) + brand surface/border/accent derivation (`onPrimary`, `container`, `onContainer`, `gradient`).
6. `FontStage.process` — Per-level `FontControl` overrides, weight clamping, `tabularMetadata` + OpenType `features` (`TypeRole.features`).
7. `ControlStage` (Light & Dark) — Apply `TokenOverrides` (`Both`, `LightOnly`, `DarkOnly`, `Split`) and record `lockedPathsFor(mode)`.
8. `EnforceStage.processTokens` — Enforce WCAG contrast (`4.5:1` AA, `7.0:1` AAA high-contrast), `11.sp` minimum readable font size, scalar `ConstraintsControl` (`spacing`, `radius`, `size`), and `reducedMotion`. Repair unpinned tokens via `ContrastSolver`; emit `ReportStatus.ContrastViolation` without mutating pins when both sides are locked.
9. `ComponentStage` (Light & Dark) — Compile default component variant × state patches + consumer `ComponentOverrides` sorted by `(specificity, declarationIndex)`.
10. `EnforceStage.processComponents` — Verify content-on-surface (`4.5:1`), border-on-surface (`3.0:1`), and `DesignLanguage.Glass` worst-case (`#000000` & `#FFFFFF` backdrop extremes) contrast.

---

## 2. Mandatory End-to-End Wire-Through Invariant (Zero Dead Knobs)

Every public property on `BasisIntent`, `BasisEnvironment`, `ColorTokens`, `TypographyTokens`, `MotionTokens`, and `ComponentStylePatch` MUST satisfy all four links:
1. **Stage Consumption:** Read in at least one stage in `basis-theme/**/stages/`.
2. **Compose Exposure:** Surfaced in `BasisTheme` (`Basis*Locals`, `TextStyle`, `AnimationSpec`, `Shape`, or `Modifier.Node`).
3. **Web Runtime Exposure:** Emitted in `docs-runtime` CSS custom properties (unless explicitly Android-platform-specific and documented).
4. **Differential Test:** A unit test proving `resolve(intentA) != resolve(intentB)` AND verifying the Compose/CSS output changes accordingly.

---

## 3. Mandatory 6-Persona Consumer Stress Matrix

Run or extend parameterized tests across all 6 consumer personas on every theme change:

- **Persona A (Zero-Config):** `BasisIntent()` → `0` `ContrastViolation`s, monotonic Dark `L1 < L2 < L3 < L4` lightness, distinct `positive`/`negative`/`caution`/`info` pairs.
- **Persona B (Hostile Brand Hues):** `#FFFF00` (yellow), `#FFFFFF` (white), `#000000` (black), `#00FF66` (neon green), `#0A0047` (deep indigo), out-of-gamut `Oklch`, `deriveColors = false` across all `BrandPresence` levels → `brand.onPrimary` always `>= 4.5:1`.
- **Persona C (`DesignIntent` Cartesian Sweep):** `DensityFeel` × `RadiusFeel` (`none == 0.dp`, `full == 9999.dp` invariant) × `TypographyFeel` × `MotionFeel` × `TactileFeel` × `DesignLanguage` (`Tonal`/`Flat`/`Glass`/`Neo`).
- **Persona D (Enterprise Lock & Conflict):** `TokenOverrides` (`Split` mode), `ComponentOverrides` specificity cascade, and intentional dual-pin low-contrast conflict (preserves pins + emits exact `ContrastViolation` path).
- **Persona E (Host Accessibility):** `highContrast = true` (`>= 7.0:1`), `reducedMotion = true`, `fontScale = 2.0f`, `DarkSurfaceStyle.OledBlack` (elevated surfaces step visibly above `#000000`).
- **Persona F (Interchange & JS Parity):** `ThemeInterchange` JSON round-trip bit-identity, unknown future `schemaVersion` graceful fallback, JVM == JS `ParityGoldens`, and `docs-runtime` `check-theme-contrast.mjs`.

---

## 4. Consumer Ergonomics Review Checklist

- Can common intent setups be written concisely via builders/factories without 7-deep nested constructors?
- Does `BasisTheme` avoid re-running the 10-stage `resolve()` pipeline when only `useDarkTheme` toggles?
- Does `FontFamilyRegistry` degrade safely in `@Preview` (`LocalInspectionMode`)?
- Are KSP `@BasisTokenPathFamily` metadata, `docs-data/*.json`, and `basis-theme.api` updated in lockstep?

---

## 5. Verification Sequence & Report

1. `python3 scripts/agent/agent_gate.py check-edit <files>`
2. `./gradlew :basis-theme:allTests :docs-runtime:allTests`
3. `./gradlew :docs:docs-extract:generateDocsJson && npm test --prefix docs/docs-model && npm test --workspace @basis/docs-fumadocs`
4. `./gradlew releaseApiDump` (inspect `*.api` diff — strictly additive)
5. Execute `.agents/skills/basis-self-review/SKILL.md` (`W8`) and `python3 scripts/agent/agent_gate.py signoff`.

```markdown
## Theme Engine Review / Update: <Scope>
- **Pipeline Stage Integrity:** PASS | FAIL
- **Wire-Through Differential Proof:** <knobs verified at ResolvedTheme + BasisTheme + docs-runtime>
- **6-Persona Matrix:** Persona A..F PASS counts
- **JVM / JS / JSON Parity:** PASS | FAIL
- **ABI Diff (`*.api`):** Additive | None
- **Sign-Off Receipt:** `BASIS-SIGNOFF-SHA256:<digest>`
```

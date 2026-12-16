### Stage 2A — Intent Segregation, Environment & Enforcement Contract

> **Goal:** Stabilize the entire `intent` contract (`IdentityIntent`, `DesignIntent`, `ControlIntent`) + `BasisEnvironment` split, non-throwing normalize-and-report (`C3`), full token overridability (`O4`), and unified two-pass `EnforceStage` (`E1`) **before** brain tuning or surface/component work. Every task keeps KSP docs metadata, `docs/docs-data/intent.json`, `docs/docs-model`, and `docs-fumadocs` Studio green in lockstep.

**Execution Rules (apply to every task below):**
- **Approval-gated commits:** All changes are staged by the gate extension. **Explicit user approval required** before any commit is applied.
- **Atomic commits:** Each task is ≤ 3 source files + tests. Commit immediately after `./gradlew verifyAll` passes for that task.
- **Create directories first:** Before writing any file in a new directory, `mkdir -p` the full path.
- **Post-commit graph sync:** After each atomic commit, run `/understand` and `/graphify --update` to keep context & knowledge graphs current.
- **Gate graph sync:** `/understand` and `/graphify --update` also run at Gate G2A (cumulative).

- [x] **I1 Intent segregation (`IdentityIntent` + `DesignIntent`, drop `MoodPreset`/`MoodKnobs`/`DomainIntent`).** *(per DG3, DG19, DG21)*
  - **Files to modify/create:**
    - `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/BasisIntent.kt` — promote `mood` → `design: DesignIntent?`; drop `domain: DomainIntent?`
    - `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/IdentityIntent.kt` — replace `supportingColors: List<ColorSpec>` with bounded `@Serializable SupportingColors(secondary: ColorSpec?, tertiary: ColorSpec?, quaternary: ColorSpec?)`, add `neutralTone: NeutralTone?`, add `TypographyIdentity.tabularMetadata: Boolean = false`
    - **NEW** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/DesignIntent.kt` — 5 orthogonal feels (`density`, `radius`, `typography`, `motion`, `tactile`) as plain enums. **Deviation (user decision, I1):** no `surface` axis / `SurfaceStyle` type — surface rendering is served by component surface overrides under `control` instead; Stage 2C `A2` scope updates accordingly.
    - **DELETE** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/MoodIntent.kt`
    - **DELETE** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/DomainIntent.kt`
    - **DELETE** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/resolution/mood/` (MoodStage.kt, MoodInfluence.kt, MoodTables.kt)
    - **DELETE** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/resolution/domain/` (DomainStage.kt, DomainInfluence.kt, DomainTables.kt)
    - **DELETE** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/resolution/ThemeProfile.kt`
    - `DeriveStage.kt`, `FontStage.kt` — consume `IdentityIntent` + `DesignIntent` directly (no `ThemeProfile`)
    - `basis-theme-ksp` (`DocsMetadataProcessor`), `IntentExtractor`, `docs/docs-data/intent.json`, `docs/docs-model` schemas/types, `docs-fumadocs` Studio controls/tests
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest :docs:docs-extract:verifyDocsJson && npm test --prefix docs/docs-model && npm test --workspace @basis/docs-fumadocs` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **C1 Environment split.**
  - **Files to create/modify:**
    - **NEW** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/BasisEnvironment.kt` — `data class BasisEnvironment(val darkTheme: Boolean, val highContrast: Boolean, val fontScale: Float, val reducedMotion: Boolean, val dynamicColor: Boolean = false)`
    - `resolve` signature: `resolve(intent: BasisIntent, environment: BasisEnvironment = BasisEnvironment.fromSystem())` (or overload)
    - `basis-components` `BasisTheme.kt` — read `BasisEnvironment` from `LocalConfiguration`/`LocalDensity` with explicit overrides
    - `ModeControl.darkSurface` stays authored; `highContrast` moves to `BasisEnvironment`
    - `GoldenSnapshotTest` — key goldens by environment
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest` (goldens pass) → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **C2 Intent schema versioning.**
  - **Files to create/modify:**
    - `BasisIntent.kt` — add `schemaVersion: Int = CURRENT_SCHEMA_VERSION`, reserved `engineVersion`
    - **NEW** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/IntentMigrator.kt` — pipeline with per-version fixtures
    - Unknown future version → typed error + fallback intent + `ReportEntry`
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **C3 Safe-resolve contract (normalize & report, DG22).**
  - **Files to modify:**
    - `NormalizeStage.kt` — `normalizeIntent` never throws; replace all throwing `init { require }` with normalization + `ReportEntry`
    - `ConstraintsControl` sub-types: `ContrastConstraint`, `TouchTargetConstraint`, `MinMaxLevels`, `MotionConstraint`, `TypographyConstraints` — move validation from `init` to `NormalizeStage`
    - `FontControl` (`WeightClamp`, `FontFeatureSpec`) — same
    - `VariantId` — lowercase normalization instead of throwing
    - Fuzz/property test: random/malformed inputs never throw; pinned values unchanged
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **E1 Unified two-pass `EnforceStage` (replaces standalone `ComponentContrastStage`, DG1, DG22).**
  - **Files to modify:**
    - `EnforceStage.kt` — Pass 1 (`processTokens`) after `ControlStage`; Pass 2 (`processComponents`) after `ComponentStage`
    - **DELETE** `ComponentContrastStage.kt`
    - `ResolutionPipeline.kt` — call `EnforceStage.processTokens` → `ComponentStage` → `EnforceStage.processComponents`
    - `ResolutionStage.ComponentContrast` — remove from enum
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **O4 Full override parity (`TokenOverrides` & `OverrideValue`).**
  - **Files to modify:**
    - `OverrideValue.kt` — `OverrideValue.Color` → `OverrideMode<ColorSpec>` (Hex/Argb/Hsl/Oklch), `OverrideValue.Depth` → `OverrideMode<DepthSpec>`
    - `TokenOverridesScope.kt` — add `colorSpec(...)` builders
    - Prepare generic `OverrideValue.Float` / patch support for `K1`
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest :docs:docs-extract:verifyDocsJson` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **O6 Precedence chain.**
  - **Files to modify:**
    - Document/test `ControlIntent > DesignIntent > IdentityIntent` + derived defaults
    - Emit `ReportEntry` on overrides/conflicts
    - Update `ResolutionReport` / docs extraction
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

**Gate G2A:** `./gradlew verifyAll`, `npm test --prefix docs/docs-model`, `npm test --workspace @basis/docs-fumadocs`, `/understand`, `/graphify --update`.

---

### Stage 2B — Lower-Level Tokens & Resolution Brain *(every `[G]` diff reviewed)*

> **Goal:** Complete all token families (`BorderWidthTokens`, `StateAlphas`, `scrim`) and calibrate every derivation/enforcement mathematical ladder (`B1`–`B9`, `V1`) on top of Stage 2A's final `IdentityIntent` + `DesignIntent`.

**Execution Rules:** Same as Stage 2A — approval-gated atomic commits after `verifyAll` green; create dirs first; post-commit graph sync; gate graph sync at G2B.

- [x] **K1 New output tokens + override paths `[G]` (`basis-theme` + `basis-components` + `basis-theme-ksp`).** *(per DG14)*
  - **Files to create/modify:**
    - `ColorTokens.kt` — add `scrim: Oklch`, add `ColorTokenPath.Scrim`
    - **NEW** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/tokens/color/StateAlphas.kt` — `@BasisTokenPathFamily` `StateAlphas(pressed, hovered, focused, dragged, disabledContent, disabledContainer)`
    - **NEW** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/tokens/scalars/BorderWidthTokens.kt` — `@BasisTokenPathFamily` `BorderWidthTokens(hairline = 0.5.dp, default = 1.dp, bold = 2.dp)`
    - `ResolvedTheme.kt` — add `stateAlphas: StateAlphas`, `borderWidth: BorderWidthTokens`, `colors.scrim`
    - `ComponentStylePatch.kt` — expose `borderWidth: BorderWidthTokenPath?`
    - `ResolvedComponentStyle.kt`, `ComposeUniversalStyle.kt` — wire new fields
    - `TokenOverridesScope.kt` — add `stateAlphas`, `borderWidth`, `scrim` builders
    - `PathOverrideApplication.kt` — handle `applyDpPath` for `borderWidth.*`, `OverrideValue.Float` for `stateAlphas.*`, `applyColorPath` for `color.scrim`
    - `basis-components` — expose `BasisTheme.stateAlphas`, `BasisTheme.borderWidth`, `BasisTheme.colors.scrim`
  - **Verify & commit:** `UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots` (review diff) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **B1 Distinct ladders `[G]`.**
  - **Files:** `BaseTables.kt` — progressive `depth.level1..4` (elevation `1/2/4/8.dp`, tuned blur/Y-offset/alpha); 6 distinct `MotionTokens` (`feedback` ~100–120ms … `expansion` ~250–300ms)
  - `ThemeInvariantsTest.kt` — ladder-distinctness invariants
  - **Verify & commit:** `UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots` (review diff) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **B2 Centered `DesignIntent` scalar curves (`DensityFeel`, `RadiusFeel`) `[G]`.**
  - **Files:** `ScalarBases.kt` / `DerivationWeights.kt` — center `Balanced` at `1.0f` (`radiusScale(Balanced) == 1.0f`, `structureWeightBias(Balanced) == 0`)
  - Calibrate `DensityFeel` (`Compact | Balanced | Spacious`), `RadiusFeel` (`Sharp | Balanced | Rounded` scaling `level1..8` only)
  - Neutral-scale invariants in `ThemeInvariantsTest.kt`
  - **Verify & commit:** `UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots` (review diff) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **B3 Derivation precision `[G]`.**
  - **Files:** All derivation files — compute in `Double`, emit rounded `Float32` once
  - Assert JVM/JS goldens identical; update `GoldenSnapshotTest` / `ParityCorpusTest`
  - **Verify & commit:** `UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots` (review diff) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **B4 Surface tint & `NeutralTone` color model `[G]` *(absorbs B6 & neutral tone)*.**
  - **Files:** `IdentityIntent.kt` — `neutralTone` enum (`Auto | Cool | Pure | Warm`)
  - `ColorBases.kt` / `ColorDerivation.kt` — `ELEVATED_LIGHT = 0.990f`; fixed-L OKLab `(a, b)` brand tinting
  - `ModeControl.kt` — `DarkSurfaceStyle.OledBlack` (`default = 0.000f`)
  - **Picks up S0.1 deferral:** add `oled_black` golden to `GoldenSnapshotTest` (JVM + JS)
  - **Verify & commit:** `UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots` (review diff) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **B5 Wire `MotionFeel` (`Calm | Snappy | Spring`) `[G]`.**
  - **Files:** `DesignIntent.kt` — `MotionFeel` enum
  - `MotionDerivation.kt` — decouple spring physics from `roundness`/`depth`; map `Calm`/`Snappy`/`Spring` deterministically
  - **Verify & commit:** `UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots` (review diff) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **B7 Wire `SupportingColors` (`IdentityIntent`) `[G]`.**
  - **Files:** `ColorRoleDerivation.kt` — wire `SupportingColors.{secondary, tertiary, quaternary}` + `IdentityIntent.presence`; remove dead `ctaEmphasis` & `brandDerivativeMaxShiftDegrees`
  - **Verify & commit:** `UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots` (review diff) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **B8 Polarity-aware `ContrastSolver` `[G]`.**
  - **Files:** `ColorEnforcement.kt` / `ColorContrastRepair.kt` — post-gamut `ContrastSolver` for both `EnforceStage` passes
  - Add missing owned contrast pairs: `(icon.*, surface.*)`, `(border.strong, surface.*)`, `(border.inverse, surface.inverse)` at `3.0f`
  - Evaluate `(border.default/muted, surface.*)` carefully
  - **Verify & commit:** `UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots` (review diff) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **B9 `TypographyFeel` calibration & variable weights `[G]`.**
  - **Files:** `DesignIntent.kt` — `TypographyFeel` enum (`Restrained | Balanced | Editorial`)
  - `TypographyBases.kt` / `TypographyDerivation.kt` — `Restrained`: 28..14sp, `Balanced`: 34..15sp, `Editorial`: 42..16sp; `metadata` [13, 12, 11]sp
  - Enforce `>= 11.sp` floor + `>= 1.0.sp` monotonic sweep
  - Preserve variable `FontWeightValue(1..1000)` (round to 100 only for static fonts; fix `/ 100` truncation)
  - Update `TypeRolePatch.weight` KDoc to `1..1000`
  - Wire `TypographyIdentity.tabularMetadata` in `FontCatalogDerivation`
  - **Verify & commit:** `UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots` (review diff) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **V1 Provenance.**
  - **Files:** `ResolutionReport.kt` — record origin (`identity` / `design` / `override` / `enforce`) per token path
  - Feed Studio token annotation and "why" tooltips
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

**Gate G2B:** `./gradlew verifyAll`, JVM & JS goldens reviewed & committed, `npm test --prefix docs/docs-model`, `npm test --workspace @basis/docs-fumadocs`, `/understand`, `/graphify --update`.

---

> **Adaptivity (cross-cutting, density & font scale):** tokens are `dp`/`sp`, so responsiveness is automatic; adaptivity is component-layer work tracked in Stage 3 (hairline >= 1 physical pixel, text-driven container growth, physical 48dp targets at every density/font scale). Font scale stays out of resolved tokens (see C1); `ARCHITECTURE.md` guarantees record the contract.

### Stage 2C — Foundation Surface, Override Rules & `:basis-theme` BCV Lock

> **Goal:** Finalize the design-language contract (`L1`–`L3`), rework `BasisSurface` cleanly (incorporating user preferences parked at the start of Stage 2C), finalize dual component value rules (`O1`–`O3`), and freeze `:basis-theme` ABI (`O5`) **before** writing `BasisText`/`BasisIcon`/`BasisDivider`/`BasisButton`.

**Execution Rules:** Same — approval-gated atomic commits after `verifyAll` green; create dirs first; post-commit graph sync; gate graph sync at G2C.

- [x] **L1 `scratch/architecture/design-languages.md`.** *(DG3, DG5; decision doc, no code)*
  - **Create dir:** `mkdir -p docs/architecture`
  - Specify built-in design languages (`Tonal` default, `Flat`, `HardOffset`, `Translucent`): an **optional global** `DesignIntent.language` prop selects the language theme-wide, and a **per-component** patch/composable prop overrides it for one-off cases (explicit param > patch > global > `Tonal`). Languages are plain enum entries with internal renderers — adding, modifying, or removing a language is one enum entry + one renderer branch + tier-doc update, nothing else. Required tokens, API 24–30 vs 31+ contract, Studio preview parity
  - **Verify & commit:** `git add scratch/architecture/design-languages.md && git commit` → **post-commit:** `/understand` && `/graphify --update`

- [x] **L2 Output-contract additions chosen by L1.** *(Folded into L1: no additions beyond A1's finish/layers model, which already has renderers.)*
  - Add only generic token contracts actually required by pluggable `SurfaceStyle` renderers (e.g. border alpha policy, `shadowColor` or cut-corner shape support *only* if backed by real renderer in `A2`)
  - **Verify & commit:** `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **L3 Surface-axis consolidation.** *(Folded into L1 as the surface-axis consolidation table.)*
  - State one clean relationship across `SurfaceStyle`, `SurfaceFinish`, `DarkSurfaceStyle`, `DepthSpec.layers`; zero overlap
  - Document in `scratch/architecture/design-languages.md` and/or KDoc
  - **Verify & commit:** `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **A1 Surface model v1.**
  - **Files to create/modify:**
    - **NEW** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/tokens/scalars/SurfaceFinish.kt` — `sealed interface SurfaceFinish { data class Solid(...) : SurfaceFinish; data class Gradient(...) : SurfaceFinish; data class Translucent(val alpha: Float, val blurRadius: DpValue, val fallbackSurface: Oklch) : SurfaceFinish }` with worst-case contrast repair
    - `DepthTokens.kt` — `DepthSpec.layers: List<ShadowLayer>` (`offsetX`, `offsetY`, `blur`, `spread`, `color`, `alpha`); **`inset` stays out until a renderer for it exists**
    - Translucent contrast guaranteed only against declared backdrop range + scrim floor
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [x] **A2 `BasisSurfaceNode` + pluggable `SurfaceStyle` renderers + User `BasisSurface` Overhaul.**
  - **Prerequisite:** Confirm user's parked `BasisSurface` preferences first
  - **Files to create/modify:**
    - Language dispatch lives in `basis-components` renderers keyed by the resolved language (global `DesignIntent.language` overridden per component), extensible by adding one renderer branch per language
    - `basis-components/src/main/kotlin/io/github/alph_a07/basis/components/surface/BasisSurface.kt` — replace 4-modifier chain with unified `BasisSurfaceNode` caching `Outline`, delegating to the language renderers; `Translucent` ships fully in this task (baseline API 24–30 + opt-in API 31+ blur), nothing deferred. API shape per user decisions: **no per-instance styling params** (no shape/color/border/depth/clip params — styling comes from the resolved component table; `BasisSurfaceDefaults` eliminated, variant defaults compiled at resolution); `language` param is the exception (explicit > patch > global intent > `Tonal`); `Modifier.basisSurface` is removed (surface is a component, not a modifier — sidecar/samples updated in lockstep); node stays visual-only with modifiers pluggable externally in any combination; content color adapts over see-through finishes via worst-case backdrop repair (A1) and luminance-derived fallback at composition
      - `Tonal` — default, existing behavior
      - `Flat` — no elevation, border-only
      - `HardOffset` — zero-blur translated `drawOutline` (100% Neo-Brutalist parity)
      - `Translucent` — API 24+ hairline baseline / API 31+ opt-in `RenderEffect`
    - Apply any `BasisSurface` API refinements from user preferences
  - **Verify & commit:** `./gradlew :basis-components:test :basis-theme:jvmTest :basis-theme:jsNodeTest` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [ ] **A3 Dark/OLED rim.**
  - **Files:** `SurfaceStyle` renderers — `0.5.dp` rim + tonal lift strictly when `contrastRatio(fill, canvasDefault) < 2.5:1` (leaving vivid CTAs rim-free)
  - **Verify & commit:** `UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots` (review diff) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [ ] **A5 Tactile visuals (`TactileFeel`: `Subtle | Standard | Plush`).**
  - **Files:** `IndicationModifier.kt` — wire `DesignIntent.tactile` + `K1` `StateAlphas`
  - Clipped hover fill, radial wavefront (`35%` start, `35ms/120ms`, `0.12f` pressed), `Subtle` overlay-only vs `Standard`/`Plush` detent
  - **Verify & commit:** `./gradlew :basis-components:test` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [ ] **O1 Dual component value rules.** *(DG2; informed by finalized `K1`/`B1` ladders and `BasisSurface`)*
  - **Files:** `ComponentStylePatch.kt` additions:
    - `CornerStyle` (`Token | Dp | Pill(maxRadius = 28.dp) | Circle`)
    - `ElevationRule` (`Auto | Token | Dp | Flat`)
    - `MotionRule` (`Token | Spec`)
  - Enforce in **`EnforceStage` pass 2** (horizontal padding guard `>= max(base, min(radius * 0.6f, 24.dp))` on `Pill`, reduced-motion/bias bounds)
  - Font-scale adaptivity is render-layer (`basis-components` reads `LocalDensity`): component vertical padding/min-height rules defined here must be consumable as text-height-driven values at composition, never fixed-dp heights that clip scaled `sp` text (see Stage 3 adaptivity audit)
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest :basis-components:test` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [ ] **O2 Extended cascade selectors.** *(Axes stay independent: variant / language / state resolve orthogonally — selectors never collapse them.)*
  - **Files:** `ComponentRule.kt` — add optional `Treatment` / role selectors and `ComponentFamily.custom(id, parent)`
  - Upgrade cascade ordering to `(familyDepth, statePresent, axisCount, declarationIndex)`; keep clash `ReportEntry`
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [ ] **O3 Typed selector helpers.**
  - **Files:** `ComponentOverrides.kt` / DSL — typed selector overloads bridging plain `*Variant` enums onto `VariantId` without wrapper hierarchies (DG17)
  - **Verify & commit:** `./gradlew :basis-theme:jvmTest :basis-theme:jsNodeTest` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

- [ ] **O5 `basisIntent { ... }` DSL + `:basis-theme` BCV guard.**
  - **Files:**
    - **NEW** `basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/BasisIntentDsl.kt` — pure-KMP `basisIntent { identity { ... } design { ... } control { ... } }` DSL
    - **Picks up S0.3 deferral:** enable `binary-compatibility-validator` (`apiCheck`) on `:basis-theme`; commit `apiDump` as deliberate-diff guard (pre-release axis changes welcome via `:basis-theme:apiDump` until Gate GC)
  - **Verify & commit:** `./gradlew :basis-theme:apiDump :basis-components:releaseApiDump` (review diffs) → `./gradlew verifyAll` → **atomic commit** → **post-commit:** `/understand` && `/graphify --update`

**Gate G2C:** `./gradlew verifyAll`, `npm test --prefix docs/docs-model`, `npm test --workspace @basis/docs-fumadocs`, `:basis-theme:apiDump` committed, `:basis-components:releaseApiDump` reviewed, `/understand`, `/graphify --update`.
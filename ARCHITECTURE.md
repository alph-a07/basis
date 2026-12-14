# Basis Architecture

Basis is a Jetpack Compose design system split into a platform-neutral **theme engine**
(`basis-theme`, Kotlin Multiplatform: JVM + JS) and an Android **component library**
(`basis-components`, Jetpack Compose). Consumers express design *intent*; the theme engine
resolves it into deterministic tokens plus diagnostics; components render from resolved
values only. Everything that can be generated — token-path enums, docs metadata, published
docs data — is generated from a single source and guarded against drift in `verifyAll`.

**Navigate:** [Overview](#overview) · [Theme engine](#theme-engine) ·
[Components runtime](#components-runtime) · [Build-time plane](#build-plane) ·
[Module map](#module-map) · [Consumer API](#consumer-api) · [Guarantees](#guarantees)

<a id="overview"></a>

## Overview

Click a plane to zoom in. Start here, then follow the arrows.

```mermaid
flowchart TB
    classDef consumer fill:#e8effc,stroke:#4a6fa5,color:#10233f
    classDef theme fill:#e9f6ec,stroke:#4a8f5d,color:#10233f
    classDef comp fill:#fff4d6,stroke:#b08a1e,color:#10233f
    classDef build fill:#f3e9fb,stroke:#8a5fb5,color:#10233f
    classDef dim fill:#f2f2f2,stroke:#999,color:#333

    subgraph CONSUMER["CONSUMER APP"]
        direction LR
        intent["<b>BasisIntent</b><br/>identity · mood · domain · control"]:::consumer
        themeCall["<b>BasisTheme(...)</b>"]:::consumer
        appUI["<b>App UI</b><br/>components + modifiers + tokens"]:::consumer
        intent --> themeCall --> appUI
    end

    subgraph THEME["basis-theme — theme engine (KMP: JVM + JS)"]
        themeNode["<b>Intent → Resolve → ResolvedThemePair + Report</b><br/>10-stage pipeline · typed identifiers · canonical overrides"]:::theme
    end

    subgraph COMPONENTS["basis-components — Android Compose"]
        compNode["<b>Ambient + components + modifiers</b><br/>conversions · precompiled component table · hit bounds"]:::comp
    end

    subgraph BUILD["Build-time plane"]
        buildNode["<b>Generation + guards</b><br/>KSP enums/metadata · docs extraction · verifyAll"]:::build
    end

    intent -->|"resolve(intent), or via BasisTheme(intent)"| themeNode
    themeNode -->|"ResolvedThemePair"| themeCall
    themeCall -->|"remembered @Immutable ambient"| compNode
    compNode -->|"BasisTheme.colors / components / modifiers"| appUI
    buildNode -. "generated enums + docs" .-> themeNode
    buildNode -. "fails build on drift" .-> compNode

    click themeNode "#theme-engine" "Theme engine detail"
    click compNode "#components-runtime" "Components runtime detail"
    click buildNode "#build-plane" "Build-time plane detail"
```

<a id="theme-engine"></a>

## Theme engine detail — `basis-theme`

[← Back to overview](#overview)

```mermaid
flowchart TB
    classDef theme fill:#e9f6ec,stroke:#4a8f5d,color:#10233f
    classDef pipe fill:#ffffff,stroke:#4a8f5d,color:#10233f
    classDef back fill:#eeeeee,stroke:#999,color:#333

    back["← Overview"]:::back
    click back "#overview" "Back to overview"

    ids["<b>Typed identifiers</b><br/>ComponentId · StateId (theme enums)<br/>VariantId (derived from component enums)"]:::theme
    overrides["<b>Single canonical overrides</b><br/>TokenOverrides = flat dotted-path map (+ Gradient)<br/>ComponentOverrides = ordered ComponentRule list"]:::theme
    resolve["<b>resolve(intent)</b><br/>→ ResolvedThemePair + ResolutionReport"]:::theme

    subgraph PIPE["Pipeline — shared stages once, then per-mode stages"]
        direction TB
        normalize["<b>1 · Normalize</b> — validate · mode targets"]:::pipe
        influence["<b>2 · Domain → Mood → Identity</b> — priors, brand anchors, font planning"]:::pipe
        base["<b>3 · Base</b> — versioned base tables"]:::pipe
        derive["<b>4 · Derive</b> — colors · scalars · typography · motion"]:::pipe
        fonts["<b>5 · Fonts</b> — catalog assignment"]:::pipe
        controlStage["<b>6 · Control</b> — flat path overrides · gamut mapping · mode-scoped locks recorded"]:::pipe
        enforce["<b>7 · Enforce</b> — owned contrast pairs · scalar clamps · motion/typography floors (lock-aware)"]:::pipe
        compStage["<b>8 · ComponentStage</b> — rules → ResolvedComponentTable (compile only)"]:::pipe
        contrast["<b>9 · ComponentContrastStage</b> — contrast enforcement: single-pin repair · dual-pin violations"]:::pipe
        emit["<b>10 · Emit</b>"]:::pipe
        normalize --> influence --> base --> derive --> fonts --> controlStage --> enforce --> compStage --> contrast --> emit
    end

    resolved["<b>ResolvedTheme</b> (per mode)<br/>color · typography · spacing · radius · depth · size · motion<br/>components table · constraints"]:::theme
    report["<b>ResolutionReport</b><br/>per-input entries · violations() · assertNoContrastViolations()"]:::theme

    ids --> overrides
    overrides --> resolve
    resolve --> normalize
    emit --> resolved
    emit --> report
```

**Guarantees at this layer:** derivation in `Double`, emitted once (JVM = JS goldens);
locks are mode-scoped and never leak across modes; enforcement never moves a locked token —
conflicts become report entries instead of silent mutations.

<a id="components-runtime"></a>

## Components runtime detail — `basis-components`

[← Back to overview](#overview)

```mermaid
flowchart TB
    classDef comp fill:#fff4d6,stroke:#b08a1e,color:#10233f
    classDef consumer fill:#e8effc,stroke:#4a6fa5,color:#10233f
    classDef back fill:#eeeeee,stroke:#999,color:#333

    back["← Overview"]:::back
    click back "#overview" "Back to overview"

    resolved["<b>ResolvedTheme</b> (from theme engine)"]:::consumer
    conversions["<b>Conversions at the boundary</b><br/>OKLCH→Color · TypeRole→TextStyle<br/>MotionSpec→animation specs (0ms = snap)"]:::comp
    ambient["<b>BasisTheme ambient</b> (@Immutable, remembered)<br/>colors · typography · spacing · radius · depth<br/>size · motion · components · constraints"]:::comp
    surface["<b>BasisSurface</b><br/>SurfaceVariant enum → precompiled table<br/>explicit param &gt; rule &gt; variant default"]:::comp
    mods["<b>Foundation modifiers</b><br/>basisInteractionCore: focus ring + indication + touch target<br/>hit bounds expand, visual size untouched · lazy indication"]:::comp
    contentColor["<b>LocalBasisContentColor</b><br/>provided by BasisSurface only"]:::comp
    appUI["<b>App UI</b> — descendants read accessors + inherited content color"]:::consumer
    diag["<b>Diagnostics (opt-in)</b><br/>LocalBasisDiagnostics — explicit local,<br/>never on the render ambient"]:::consumer

    resolved --> conversions
    conversions --> ambient
    ambient --> surface
    ambient --> mods
    surface --> contentColor
    mods --> appUI
    ambient -. "BasisTheme.colors / typography / … accessors" .-> appUI
    contentColor --> appUI
    resolved -. "pair.report via BasisTheme(report)" .-> diag
```

**Guarantees at this layer:** components read only pre-resolved values (no per-composition
rule resolution); motion comes from `BasisTheme.motion` with reduced-motion snaps;
the 48dp floor is enforced as hit bounds, never by resizing visuals.

**Adaptivity:** tokens are authored in `dp`/`sp`, so display-density and font-scale
*responsiveness* is automatic — but components must also *adapt* so layouts hold at every
scale. Hairline borders never render below one physical pixel; container heights and
vertical padding grow with the rendered text height (font scale) instead of clipping it;
touch targets stay at least 48dp physical at every density. Font scale is applied by the
composition's density at render time, never baked into resolved `sp` tokens, so
components read `LocalDensity` for adaptation and never re-derive scale from the theme.

**Independent axes:** every component varies along three orthogonal axes — semantic
variant, design language, and interaction state — resolved independently and never
collapsed into one another. Styling is customized per component family or per component
through theme overrides, never per instance through component parameters; design
language is the one exception, selectable per instance because consumers legitimately
mix languages. There are no `Defaults` objects: variant behavior is compiled into the
resolved component table at resolution time. Components accept arbitrary modifiers
pluggably, in any combination, at any stage; interaction modifiers wrap the component
externally instead of the component growing interaction parameters.

<a id="build-plane"></a>

## Build-time plane detail — generation + guards

[← Back to overview](#overview)

```mermaid
flowchart TB
    classDef build fill:#f3e9fb,stroke:#8a5fb5,color:#10233f
    classDef back fill:#eeeeee,stroke:#999,color:#333

    back["← Overview"]:::back
    click back "#overview" "Back to overview"

    sources["<b>Single sources</b><br/>token classes · intent enums · component sources<br/>(variant enums, @BasisComponentDoc, BasisTheme.* usage)"]:::build
    ksp["<b>basis-theme-ksp</b><br/>*TokenPath enums + resolveIn (generated)<br/>docs metadata: ladders · choices · patch fields"]:::build
    extract["<b>docs-extract</b> (source parsing)<br/>components · modifiers · samples<br/>tokens from default resolution"]:::build
    docsdata["<b>docs-data JSON + schemas → TS types</b>"]:::build
    guards["<b>verifyAll guards</b><br/>verifyDocsJson · verifyIdentifierParity (ComponentId / StateId / variants / tokens)<br/>precompiled script plugins in build-logic · TS semantic validator · JVM=JS goldens · detekt/ktlint"]:::build

    sources --> ksp
    ksp --> extract
    extract --> docsdata
    docsdata --> guards
    guards -. "fails build on drift" .-> sources
```

**Guarantees at this layer:** generated files are never hand-edited; dependency direction is
one-way at compile time (theme ← components ← app), so generation flows downhill only —
KSP inside theme, extraction and guards downstream of the code they describe. Long-running
build tasks are precompiled script plugins in `build-logic`, applied via `plugins {}` —
`apply(from = ...)` scripts inside an Android module crash lint's UAST build-script analysis.

<a id="module-map"></a>

## Module map

| Module | Platform | Owns |
|---|---|---|
| `basis-theme` | KMP (JVM + JS) | Intent model, resolution pipeline, token tree, reports, KSP-annotated path families |
| `basis-components` | Android (Compose) | `BasisTheme` ambient, conversions, foundation modifiers, `BasisSurface`, component docs annotations |
| `build-logic` | JVM (Gradle) | Convention plugins, `basis-theme-ksp` generators (token paths, docs metadata), detekt ruleset source, task plugins (`verifyIdentifierParity`, `syncComponentScreenshots`) |
| `basis-lint` | JVM | Android lint checks wired into the components build |
| `docs/docs-extract` | JVM | Source-parsing extractors → `docs/docs-data/*.json` + schemas |
| `docs/docs-model` | TypeScript | Published docs models, generated TS types, semantic validation |
| `docs/docs-runtime` | KMP | Docs-theme resolution and CSS emission for the docs site |
| `demo-app` | Android app | Samples (compile-verified), playground, screenshot specimens |
| `basis-benchmark`, `basis-baseline-profile` | Android test | Performance measurement scaffolding |

<a id="consumer-api"></a>

## Consumer API surface

| You write | You get |
|---|---|
| `BasisIntent(identity, mood, domain, control)` | Deterministic light/dark `ResolvedThemePair` + `ResolutionReport` |
| `TokenOverrides.build { color(…) ; spacing(…) ; … }` / `fromPaths(…)` | One flat path map applied in a single control pass; referenced tokens lock against enforcement |
| `ComponentOverrides(rules = listOf(ComponentRule(ComponentId.Surface, VariantId.of(SurfaceVariant.Elevated), StateId.Pressed, patch)))` | Precompiled styles in `theme.components`, contrast-repaired or violation-reported at resolve time |
| `BasisTheme(intent/pair/theme)` | Ambient accessors: `colors`, `typography`, `spacing`, `radius`, `depth`, `size`, `motion`, `components`, `constraints`, `minTouchTarget` |
| `BasisTheme.diagnostics` / `LocalBasisDiagnostics` | Explicit diagnostics (theme + report) — deliberately off the render ambient |
| `Modifier.basisClickable/basisSelectable/basisToggleable`, `basisMinTouchTarget`, `basisIndication` | Focus ring + indication + ≥48dp hit bounds, honoring custom `LocalIndication` |
| `BasisSurface(variant, shape?, color?, …)` | Variant-driven surface; `LocalBasisContentColor` for descendants |

<a id="guarantees"></a>

## Guarantees

- **Deterministic & portable:** derivation runs in `Double`, emits once; JVM and JS goldens
  are byte-identical snapshots of the same corpus.
- **No silent mutation:** every enforcement repair, lock conflict, clash, and dual-pinned
  contrast failure produces a report entry; `report.assertNoContrastViolations()` is the CI gate.
- **Locks are mode-scoped:** a light-mode override never leaks into dark enforcement.
- **Typed identifiers only:** `ComponentId`, `StateId`, `VariantId` — no stringly-typed
  selectors in the Kotlin API; strings exist only as generated serialization payloads.
- **Generated, never hand-edited:** `*TokenPath` enums, docs metadata, `docs-data/*.json`,
  schemas, and TS types are regenerated; `verifyDocsJson` + parity guards fail on staleness.
- **Adaptive at every scale:** components hold layout across display-density buckets and
  font-scale extremes (hairlines >= 1 physical pixel, text-driven container growth,
  physical 48dp touch targets); scale adaptation is a render-layer concern of
  `basis-components`, not baked into resolved tokens.
- **One-way dependencies:** `basis-theme` knows nothing about Android or components;
  variant enums live with their components and reach the theme only as `VariantId`s.

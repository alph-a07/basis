---
name: basis-create-component
description: Authoring rules and sign-off gates for creating or modifying public Basis Jetpack Compose components and modifiers in `basis-components`. Use for any new component or modifier, any new variant/configuration/state on an existing one, and whenever deciding whether a component or modifier is done.
---

# Basis Create Component (Workflow W3)

Flow: **Plan (§1) → Structure & Build (§2–§8) → Document (§9) → Sign off (§10) → Adversarial Self-Review & Verify (§11) → Report (§12).** A component or modifier is not done until §10–§12 are complete with a valid `BASIS-SIGNOFF-SHA256` receipt.

> [!IMPORTANT]
> **Performance & Visual Reality Rule (Visual & UX Reality + Performance over Theoretical Fidelity):**
> 1. **Prioritise visually and tactilely crisp UI/UX and runtime performance equally.** Complex physics chains, uncached geometry morphs, or coroutine join delays (`job.join()`) that introduce touch latency or frame drops are critical defects.
> 2. **Performance strictly trumps theoretical UX ideals when a trade-off arises.** Zero animation concept justifies frame drops, draw-phase GC allocations, or delayed input response.
> 3. **Exhaust compliant optimizations first, then simplify cleanly if needed.** Cache geometries/brushes/layers and defer state reads to draw/layout phases. If hardware frame budgets still miss, pivot to a zero-jank mainstream treatment and document the measured delta in §12.

Query `.ua/knowledge-graph.json` and `graphify-out/graph.json` via `python3 scripts/agent/query_graphs.py` before searching directories.

## 0. Verification & Tooling Targets

- **Preflight & per-batch guard:** `python3 scripts/agent/agent_gate.py preflight` and `python3 scripts/agent/agent_gate.py check-edit <files>`
- **UI tests:** `./gradlew :basis-components:connectedDebugAndroidTest` (or `./gradlew integrationTests` on connected physical device)
- **Screenshot & anatomy sync:** `./gradlew :basis-components:syncComponentScreenshots`
- **Docs extraction & parity:** `./gradlew :docs:docs-extract:generateDocsJson` (`verifyDocsJson` in `verifyAll`), `npm test --prefix docs/docs-model`, `npm test --workspace @basis/docs-fumadocs`
- **Visual & device evaluation:** [`.agents/skills/basis-evaluate-component/SKILL.md`](../basis-evaluate-component/SKILL.md) (physical-device Light/Dark sweeps, two-way semantic/versatility showcase, and `dumpsys gfxinfo` + Perfetto profiling)
- **Adversarial review & final sign-off:** [`.agents/skills/basis-self-review/SKILL.md`](../basis-self-review/SKILL.md) + `python3 scripts/agent/agent_gate.py signoff`

## 1. Plan before code (Docs-First & Zero Phantom Components)

1. **Author the pre-implementation spec first** in `docs/architecture/specs/<id>.spec.md` (unindexed by `docs-model` and `docs-fumadocs` so zero phantom components leak into the published catalog). State the consumer responsibility in one sentence, and what the component is not responsible for. Start from the consumer problem, not from parameters.
2. Search the catalogue first (components, foundation modifiers, tokens). Take the first option that works: use as-is, compose around existing components, extract a reusable internal primitive, or modify an existing component.
3. A dependant's convenience never justifies modifying an existing component. Test: would the change make sense for that component and its current consumers if the new component did not exist? If modifying an existing component is genuinely needed, **stop and present structured options** (compose around / extract / modify) with the full blast radius, then wait for the user's decision. If approved: additive only, defaults preserve current behaviour, existing tests and snapshots pass unmodified, and dependency direction stays one-way.
4. Put each concept in the right category:

   | Category | Meaning | Example |
   | --- | --- | --- |
   | Variant | Semantic presentation | `Default`, `Elevated`, `Outlined`, `Ghost` |
   | Configuration | Reusable structure, slot, or size | `leadingIcon`, `trailingIcon`, `ControlSize` |
   | State | Runtime interaction or lifecycle status | `Default`, `Hovered`, `Pressed`, `Focused`, `Disabled`, `Selected`, `Error`, `Loading` |
   | Content | Consumer data & callbacks | `text`, `checked`, `onClick`, trailing slot |

   Never turn content differences into variants. Provide both a concise common-case overload (when natural, e.g. text CTA) and a composable slot overload for structural composition.
5. Record in `docs/architecture/specs/<id>.spec.md` before coding:
   - Consumer responsibility & explicit non-goals
   - Anatomy (every visual part has a reason to exist)
   - Variant enum (`<Name>Variant` paired with `ComponentId.<Name>` per `verifyIdentifierParity`), configurations, and active `StateId`s
   - Token bindings, ambient `LocalBasisContentColor` / `LocalBasisTextStyle` propagation, and Android `minSdk 24` fallback behaviour
   - Accessibility contract (TalkBack role/label, `48.dp` touch target strategy, keyboard/pointer traversal, reduced motion)

## 2. Naming and declaration

- Component: `Basis<Name>` (`BasisButton`, `BasisSwitch`, `BasisTextField`) in `Basis<Name>.kt` with inline `Basis<Name>Defaults` and sibling `<Name>Variant.kt` (matching `verify-identifier-parity.gradle.kts`).
- `Basis` prefix is reserved strictly for public API entrypoints, composables, and public contracts. Internal primitives and private helpers remain unprefixed.
- Internal primitives live flat under `io.github.alph_a07.basis.components.primitives`.
- Genuine `CompositionLocal` declarations live under `io.github.alph_a07.basis.components.providers`. Non-`CompositionLocal` types must NEVER end with `Provider`.
- Modifiers live flat under `io.github.alph_a07.basis.components.modifiers`.
- Use "token", never "leaf".
- Mirror `src/main` packages 1:1 in `src/test` and `src/androidTest`.

## 3. Architecture & Dependency Flow

Dependency flows strictly one-way:
**`basis-theme` → `BasisTheme` (`theme/`) → `providers/` → `modifiers/` → `primitives/` → `<component>/`**

- Consume everything `BasisTheme` provides directly. Never duplicate contrast math, floor constants (`48.dp`, `4.5f`, `11.sp`), or token derivations in components.
- If a component requires a missing theme token, use a clean fallback and record a concrete proposal under **Theme proposals** in §12 so it is wired into `basis-theme`.

## 4. Tokens & Ambient Ink Safety

Components never accept raw hex, hardcoded `dp`, or raw font sizes. Motion roles come strictly from `BasisTheme.motion` (`feedback`, `stateTransition`, `transformation`, `expansion`, `reposition`, `emphasis`).

- **Brand & Inverse Contrast Safety:** Never pair `BasisTheme.colors.content.inverse` blindly onto `BasisTheme.colors.brand.primary` (which fails contrast on bright/yellow brands in Light mode). Always use `EnforceStage`-verified component styles (`BasisTheme.components.lookup(...)`) or contrast-verified `onPrimary` (Phase 2) / `LocalBasisContentColor` tokens.
- **Text & Icon Ambient Inheritance:** Container components set `LocalBasisContentColor`; inner slots and text/icon primitives consume `LocalBasisContentColor.current` so `Inverse`, `Glass`, and `Brand` variants never render unreadable ink.

## 5. Modifier composition

Build components by composing foundation modifiers and `Modifier.Node`s—never base classes or `Modifier.composed {}`. Modifier catalogue (generated SSoT): `docs/docs-data/modifiers.json`—never hand-list modifiers in prose.

- **No duplicate interaction nodes:** `basisClickable`, `basisSelectable`, and `basisToggleable` already bundle `basisFocusRing`, indication, and `basisMinTouchTarget`. Never chain `.basisIndication()`, `.basisFocusRing()`, or `.basisMinTouchTarget()` onto `.basisClickable()` / `basisSelectable()` / `basisToggleable()` in components, showcases, KDoc, or `@Basis*Doc` samples.
- **Shape-matched focus & indication:** Always pass the resolved component `Shape` into interaction/focus modifiers so rounded or pill controls never display rectangular focus rings.
- **Zero-alloc draw & lifecycle hygiene:** Cache `Outline`, `Path`, `Stroke`, `Brush`, and `Matrix` outside `ContentDrawScope.draw()`. Own `Paint` per node. Release every `GraphicsLayer` in `onDetach()`. Short-circuit animations under `BasisTheme.motion.preferReducedMotion`.

## 6. Component style resolution & variants

Theme-level component customizations enter solely through `BasisIntent.control.components` (`ControlIntent`), compiled in `ComponentStage` and validated in `EnforceStage.processComponents`.

- Resolve active `StateId` (`Disabled > Loading > Error > Pressed > Focused > Hovered > Selected > Default`; target helper §7.2 `resolveInteractiveState`, Phase 2) and look up pre-resolved styles via `BasisTheme.components.lookup(ComponentId.<Name>, variant, stateId)` (keyed with `remember`).
- Respect `DesignLanguage` (`Tonal`, `Flat`, `Glass`, `Neo`), `SurfaceFinish`, and Dark-mode tonal lightness lift.

## 7. Public API rules

- Parameters express semantic intent (`variant`, `size`, `enabled`, `loading`, `onClick`). Zero styling parameters (`backgroundColor`, `contentColor`, `cornerRadius`, `elevation`, `padding`).
- Parameter ordering: required data/state → callbacks → `modifier: Modifier = Modifier` → optional semantic parameters with defaults → trailing `@Composable` slot last.
- Zero `public data class` in `basis-components`; mark constructors on state/ambient/local holders `internal` when not consumer-instantiated; never accept raw `List`/`Set`/`Map` on `@Composable` APIs unless stabilized.
- Existing published signatures are never removed, reordered, retyped, renamed, or narrowed; deprecate with `@Lifecycle` + `@Deprecated(..., ReplaceWith(...))`.

## 8. Accessibility, motion, state

- Every interactive node meets `>= 48.dp` hit bounds (`basisMinTouchTarget`); visible glyph size never restricts hit area.
- Expose `Role`, label, `enabled`, `selected`/`checked`/`toggleableState`, `stateDescription`, and progress/error semantics; keep decorative nodes silent; never nest duplicate interactive targets.
- Stateless by default (`value` + `onValueChange`); complex lifecycle state holders (`Basis<Name>State`) provide `rememberBasis<Name>State` backed by `Saver`.
- Support touch, mouse hover (`PointerIcon.Hand` / `PointerIcon.Text`), and full keyboard navigation (`G11`).

## 9. KDoc and documentation sync

1. Write third-person neutral present-tense KDoc on 100% of public symbols (`[Bracketed]` links with imports, `@property` with units/ranges, `@throws` for `require`/`check`, behavioral accuracy verified).
2. Add `@BasisComponentDoc` or `@BasisModifierDoc` (`internal` annotation) with compiling, anti-pattern-free sample code.
3. Create/update `docs/docs-model/sidecars/<id>.sidecar.mdx` (`do`, `dont`, `notes`, `## Accessibility`) obeying `docs/STYLE_GUIDE.md` §4 banned words.
4. Run `./gradlew :docs:docs-extract:generateDocsJson`, `npm test --prefix docs/docs-model`, and `npm test --workspace @basis/docs-fumadocs`.

## 10. Sign-off gates (`G1`–`G11`)

Protocol: Every gate ends in `PASS` (with command + artifact evidence), `N/A` (with rule citation), `FAIL`, or `HUMAN` (on-device TalkBack / physical keyboard manual pass). Never edit pre-existing tests or golden snapshots to turn a failure green. Each gate states Applies-when; `N/A` cites it with a one-line reason, never skipped silently. `[PUBLIC]` gates apply to every public-API declaration. Stop and ask—do not decide—when extracting a shared primitive, modifying a dependency, or the shared annotation/screenshot script cannot express the component. A changed pre-existing snapshot is a behaviour change: flag it, never edit it (or the context graph) to get green.

- **G1 Skeleton:** Applies to async-content containers (cards, list items, avatars, media). Equal outer bounds to loaded state, shared layout, single draw-phase `BasisTheme.motion` shimmer (static under `reducedMotion`), hidden from a11y tree with single container loading announcement, non-interactive while loading, Light/Dark preview + test. If no shared Basis skeleton primitive exists, stop and ask whether to extract one.
- **G2 Accessibility & TalkBack:** `>= 48.dp` touch target asserted; semantics (`Role`, label, state, error) asserted; `1.5x` & `2.0x` font scale unclipped; RTL & `reducedMotion` covered; Light & Dark WCAG contrast verified; `HUMAN` TalkBack item listed when interaction-heavy.
- **G3 Tests:** 1:1 mirrored JVM unit tests + instrumented Compose UI tests covering `variant × state`, disabled, loading, error, long/short content, rapid state changes, Light/Dark, custom `BasisIntent`, `StateRestorationTester`, Compose clock idling (zero `Thread.sleep`), 2 consecutive flake-free runs, zero edits to pre-existing baselines.
- **G4 Screenshots & Anatomy `[PUBLIC]`:** Captured deterministically via `./gradlew :basis-components:syncComponentScreenshots` (Light & Dark, variants & key states, labeled anatomy parts, zero diff on re-run; fixed size/density/locale/font/theme intent, animations off). Either (a) supply on-demand inputs to the shared script (default) or (b) add a dedicated script only when shared inputs cannot express it—state why in §12.
- **G5 Previews:** `private` `@Preview`s (absent from `.api`) covering Light, Dark, `2.0x` font scale, RTL, variants, key states, and custom `BasisIntent`.
- **G6 Stable API `[PUBLIC]`:** `*.api` diff strictly additive; zero `public data class`; `internal` constructors on ambient/local holders; `check_compose_stability.py` confirms `0` unstable public classes and `100%` skippable unit composables; zero styling parameters.
- **G7 Web Documentation `[PUBLIC]`:** `@BasisComponentDoc`/`@BasisModifierDoc` + sidecar MDX + `generateDocsJson` + `docs-model` & `docs-fumadocs` tests green + zero `STYLE_GUIDE.md` banned words + zero hardcoded catalog lists + correct family/category, `added in` label, and changelog entry.
- **G8 Demo App Entry `[PUBLIC]`:** `<Name>ShowcaseScreen.kt` + `<Name>ShowcaseSections.kt` implementing Way 1 (full semantic matrix + `100+` stress grid) + Way 2 (6-system emulation) using public APIs only, system bar insets cleared, zero `@Suppress`, installs cleanly on hardware.
- **G9 Theme & Overrides:** `BasisIntent.control.components` specificity overrides + Light/Dark + `DesignLanguage` (`Tonal`/`Flat`/`Glass`/`Neo`) verified end-to-end without unmemoized lookups or literal bypasses.
- **G10 Performance & State:** Zero draw/measure allocations; animated values read in draw/layout phase; `0` idle recompositions; physical-device `basis-evaluate-component` Light/Dark full-scroll sweeps + `dumpsys gfxinfo` & Perfetto budgets (`GPU P95 <= 8ms / P99 <= 10ms`; Release UI `P95 <= 12ms / P99 <= 16.6ms`, jank `<= 2%`; `Performance > Elegance` applied on conflict). No `Shape`/`BorderStroke` allocation in default parameters and no unmemoized `resolveComponentStyle` (resolve once at the `BasisTheme` boundary); `SubcomposeLayout`/intrinsics only with written justification; lazy content uses stable keys + `contentType`; shadows, blur, and large clips are opt-in, never default.
- **G11 Keyboard & Pointer Input:** Tab/Shift+Tab order (RTL-aware, skips disabled, zero focus traps), Enter/Space activation, Arrow/Home/End composite roving focus, Escape + focus restoration on overlays, unclipped WCAG focus ring via `basisFocusRing` (keyboard-only), `performKeyInput` traversal/activation/Escape + `performMouseInput` hover + `PointerIcon` verified.

## 11. Adversarial Self-Review & Verification Sequence

Run in exact order:
1. `python3 scripts/agent/agent_gate.py check-edit <all_touched_files>`
2. `./gradlew fixAll && ./gradlew ktlintCheck && ./gradlew detekt`
3. `./gradlew releaseApiDump` — inspect `*.api` diff line-by-line
4. `./gradlew :docs:docs-extract:generateDocsJson && npm test --prefix docs/docs-model && npm test --workspace @basis/docs-fumadocs`
5. `./gradlew :basis-components:connectedDebugAndroidTest` (when device attached), `./gradlew :basis-components:syncComponentScreenshots`, and full `basis-evaluate-component` hardware loop
6. Execute [`.agents/skills/basis-self-review/SKILL.md`](../basis-self-review/SKILL.md) (`W8`) across all 8 lenses
7. Run `python3 scripts/agent/agent_gate.py signoff` (`audit_zero_defect.py` + `verifyComposeStability` (§8.3/Phase 1) + `verifyAll` + `unitTests` + `docsTests`)

## 12. Mandatory Sign-Off Report

```markdown
Component: <name>   Classification: <foundational|compound|public>   Public API: <yes|no>

| Gate | Status | Evidence / N/A reason |
|------|--------|-----------------------|
| G1 Skeleton | | |
| G2 Accessibility | | |
| G3 Tests | | |
| G4 Screenshots + anatomy (a|b) | | |
| G5 Previews | | |
| G6 Stable API | | |
| G7 Web docs | | |
| G8 Demo entry | | |
| G9 Theme + overrides | | |
| G10 Performance (60/120 fps) + state | | P50/P95/P99 UI & GPU ms on <device>, build type |
| G11 Keyboard + pointer | | |

W8 Self-Review (8 Lenses): PASS (0 findings remaining)
HUMAN items: <list, e.g. TalkBack pass, hardware keyboard pass>
Evaluate flags: <none | accepted lower-layer deferrals>
Decisions needed: <none | list>
Theme proposals: <none | concrete basis-theme proposals>
Graph impact: <nodes/edges added or updated>
Sign-Off Receipt: `BASIS-SIGNOFF-SHA256:<digest>`
Verdict: DONE | NOT DONE
```

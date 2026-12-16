---
name: basis-api-steward
description: Design, review, and safeguard public Kotlin and Jetpack Compose APIs across `basis-theme`, `basis-components`, and `docs-runtime`. Enforces progressive disclosure ergonomics, binary compatibility (`.api`), Compose compiler skippability, `@Lifecycle` governance, and AndroidX-bar KDoc.
---

# Basis Public API Steward (Workflow W5)

Governs every `public` symbol in Basis so consumer call sites stay concise, strongly typed, skippable by the Compose compiler, and binary-compatible across minor releases.

---

## 1. Progressive Disclosure API Ergonomics

1. **Tier 1 (1-Line Common Case):** Provide concise overloads/builders (`BasisButton(text = "Save", onClick = ...)`, `basisIntent { ... }`, `BasisBackdropBox(...)`) so 80% of consumer call sites require minimal imports and zero ceremony.
2. **Tier 2 (Composable Slots):** Provide slot-based overloads (`leadingIcon`, `trailingIcon`, `content: @Composable RowScope.() -> Unit`) propagating `LocalBasisContentColor`, `LocalBasisTextStyle`, and `LocalBasisIconSize`.
3. **Tier 3 (System & Scoped Theme Overrides):** Route all visual customization through `BasisIntent.control.components` (`ComponentRule` + `ComponentStylePatch`) or `BasisThemeOverlay`—never add `backgroundColor`, `contentColor`, `cornerRadius`, `padding`, or `elevation` parameters to components.

---

## 2. Binary Compatibility & Compose Stability Rules

1. **Zero `public data class` in `basis-components`:** Kotlin `data class` generates `copy$default` and `componentN()`, breaking binary compatibility whenever a property is added. Use `@Immutable` or `@Stable` `public class` with `internal` constructors (or explicit `equals`/`hashCode`/`toString` and explicit `copy` only when consumer-constructed).
2. **Seal Ambient & Diagnostic Constructors:** Keep constructors on `BasisThemeAmbient`, `Basis*Locals`, `Basis*Type`, and `BasisDiagnostics` `internal`. Keep doc-extraction annotations (`@BasisComponentDoc`, `@BasisModifierDoc`) `internal`.
3. **Zero Unstabilized Collection Parameters:** Never expose raw `List<T>`, `Set<T>`, or `Map<K, V>` on `@Composable` parameters unless stabilized in `compose-stability.conf` or wrapped in an `@Immutable` value/holder class.
4. **Non-Composable Modifier Factories:** Author `Modifier.basis*` extensions as plain `fun Modifier.basis*(...)` backed by `ModifierNodeElement` + `CompositionLocalConsumerModifierNode` (`DelegatingNode`) so callers can hoist and combine modifiers outside `@Composable` scopes.
5. **State Holders & Savers:** Pair stateful gesture/overlay components with `@Stable public class Basis<Name>State` + `@Composable public fun rememberBasis<Name>State(...)` backed by `Saver`.
6. **Deprecation & `@Lifecycle`:** Never delete, reorder, or narrow published signatures. Mark superseded declarations with `@Lifecycle(addedIn = "...", deprecatedIn = "...")` + `@Deprecated(message = "...", replaceWith = ReplaceWith("..."))`.

---

## 3. Verification Sequence & Report

1. `./gradlew releaseApiDump`
2. Inspect `*.api` diff line-by-line (zero unintended removals/mutations; zero leaked `public <init>` or `copy$default`).
3. `./gradlew :basis-components:assembleRelease` + `python3 scripts/agent/check_compose_stability.py`
4. Execute `.agents/skills/basis-self-review/SKILL.md` (`W8`) and `python3 scripts/agent/agent_gate.py signoff`.

```markdown
## Public API Review: <Scope>
- **Call-Site Ergonomics:** <before vs after line/import count>
- **BCV `.api` Diff:** <strictly additive | none>
- **Compose Stability:** <0 unstable public classes; 100% skippable unit composables>
- **KDoc Accuracy:** <100% coverage, units/ranges/@throws verified>
- **Sign-Off Receipt:** `BASIS-SIGNOFF-SHA256:<digest>`
```

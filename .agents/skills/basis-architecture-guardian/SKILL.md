---
name: basis-architecture-guardian
description: Maintain and audit Basis module DAG boundaries, package layering, 1:1 file-declaration discipline, visibility hygiene, complexity splitting, and knowledge/context graph synchronization. Use when adding/moving packages or modules, refactoring shared logic, fixing Detekt structural violations, or auditing codebase health.
---

# Basis Architecture Guardian (Workflow W1)

Maintains strict structural integrity across all Basis modules so zero circular dependencies, visibility leaks, god classes, or dead files accumulate.

---

## 1. Module DAG Contract (Strictly One-Way)

```text
:basis-theme (Pure KMP: commonMain / jvm / js — ZERO Android or Compose imports)
   ├──► :basis-components (Android Compose library; lintPublish(:basis-lint))
   │       └──► :demo-app (Android app) ◄── :basis-benchmark / :basis-baseline-profile (com.android.test)
   ├──► :docs-runtime (KMP JS/JVM CSS bridge) ──► docs/docs-fumadocs
   └──► :docs:docs-extract (JVM source/KSP extractor) ──► docs/docs-data ──► docs/docs-model ──► docs/docs-fumadocs
```

- **Forbidden:** `:basis-theme` importing `android.*` or `androidx.*`; `:basis-lint` having runtime dependencies from consumer apps; `:basis-components` importing from `:demo-app` or `:docs-extract`.

---

## 2. Internal `basis-components` Package Hierarchy

One-way top-down dependency order inside `io.github.alph_a07.basis.components`:
1. `annotation/` — `internal` doc-extraction annotations (`@BasisComponentDoc`, `@BasisModifierDoc`, `@BasisSample`).
2. `theme/` — `BasisTheme`, `conversion/`, `font/`, `locals/` (`internal` constructors on ambient/local holders).
3. `providers/` — Genuine `CompositionLocal` declarations only (`LocalBasis*`). Never suffix non-`CompositionLocal` types with `Provider`.
4. `modifiers/` — Flat package of reusable public `Modifier.basis<Name>` factories co-located with their `ModifierNodeElement` and `Modifier.Node`. Zero imports from component packages.
5. `primitives/` — Flat package of `internal`, unprefixed low-level `Modifier.Node` and layout building blocks.
6. `<component>/` — Domain packages (`surface/`, `button/`, `text/`, etc.) containing `Basis<Name>.kt` (with inline `Basis<Name>Defaults`) and `<Name>Variant.kt`.

---

## 3. Structural & Naming Enforcement Checklist

1. **Preflight & Graph Query:**
   - Run `python3 scripts/agent/agent_gate.py preflight`.
   - Run `python3 scripts/agent/query_graphs.py --audit-architecture` to inspect god-node coupling, isolated files, and cross-layer edges in `.ua/knowledge-graph.json` and `graphify-out/graph.json`.
2. **1:1 File-to-Declaration Discipline:**
   - Primary public declaration matches filename (`BasisSurface.kt` → `BasisSurface`).
   - Cohesive top-level extension/stage files use domain nouns (`ColorConversions.kt`, `ScalarEnforcement.kt`).
   - **Banned suffixes:** `*Utils.kt`, `*Helper.kt`, `*ExtensionFunctions.kt`.
3. **Complexity Decomposition (Zero `@Suppress`):**
   - Respect `config/detekt/detekt.yml` limits (`LargeClass: 600`, `LongMethod: 60`, `TooManyFunctions: 11`, `CyclomaticComplexMethod: 15`).
   - Split growing classes/screens into cohesive `internal` stage/section files rather than adding `@Suppress`.
4. **Explicit Visibility Audit:**
   - Every module uses `explicitApi()`. Default new helpers to `internal` or `private`.
   - Reserve `Basis` prefix strictly for public entrypoints, composables, and public contracts.
5. **Graph Synchronization:**
   - After moving/adding modules, packages, or public components, refresh `.ua/knowledge-graph.json` and `graphify-out/graph.json` when host graph CLIs are available, and report exact node/edge deltas.
6. **Mandatory Adversarial Self-Review & Sign-Off:**
   - Execute `.agents/skills/basis-self-review/SKILL.md` (`W8`) and run `python3 scripts/agent/agent_gate.py signoff`.

---

## 4. Output Report

```markdown
## Architecture Audit / Refactor: <Scope>
- **DAG & Layering:** PASS | FAIL (<details>)
- **Visibility & Naming Parity:** PASS | FAIL (<details>)
- **Graph Delta:** <added/removed/updated nodes & edges>
- **Sign-Off Receipt:** `BASIS-SIGNOFF-SHA256:<digest>`
```

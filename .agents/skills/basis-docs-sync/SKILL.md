---
name: basis-docs-sync
description: Synchronize Basis documentation pipelines across Kotlin KDoc/`@Basis*Doc`, KSP metadata, `docs-extract` JSONs, `docs-model` schemas and sidecars, `docs-runtime` CSS, Fumadocs guides/Studio, `README.md`, and `CONTRIBUTING.md`.
---

# Basis Documentation & Studio SSoT Sync (Workflow W6)

Maintains 100% mechanical parity between Kotlin source code, generated `docs/docs-data/*.json`, MDX sidecars/guides, the interactive Studio workbench, and root repository markdown.

---

## 1. End-to-End SSoT Pipeline

1. **Kotlin Source Annotations & KDoc:** `@BasisTokenPathFamily` (`basis-theme`), `@BasisComponentDoc` & `@BasisModifierDoc` (`basis-components`), and `@BasisSample` (`DocSnippets.kt`).
2. **Extraction (`:docs:docs-extract:generateDocsJson`):** Regenerates `docs/docs-data/{intent,tokens,patch-vocabulary,components,modifiers,samples,references}.json`. Never edit these JSON files manually.
3. **Compile-Verified Samples (`:demo-app:generateSampleWrappers`):** Compiles every extracted snippet against `:basis-components` and `:basis-theme`.
4. **Model & Sidecar Validation (`npm test --prefix docs/docs-model`):** Validates AJV schemas, `SemanticValidator`, and 1:1 `docs/docs-model/sidecars/<id>.sidecar.mdx` parity.
5. **Site, Studio & Contrast Validation (`npm test --workspace @basis/docs-fumadocs`):** Builds `:docs-runtime` JS bundle, emits `basis-theme.css`, runs `check-theme-contrast.mjs`, runs `ssot-lint`, and validates Studio UI/scope parity.
6. **Root Markdown SSoT (`node scripts/agent/check_root_markdown_ssot.mjs`):** Validates every `Basis*` symbol, `ComponentId.*`, and dotted token path in `README.md` and `CONTRIBUTING.md`.

---

## 2. Editorial & Snippet Rules (`docs/STYLE_GUIDE.md`)

- **Zero Banned Marketing Phrases:** Never use *seamlessly*, *surgical*, *non-negotiable*, *guaranteed*, *zero drift*, *cohesive*, *calibrated*, *luminous*, *natural physical depth*, *gently*, *perceptual lightness parity*, or *under five minutes*.
- **Zero Phantom Symbols:** Never mention unimplemented components or deleted legacy types (`MoodIntent`, `DomainIntent`, `Modifier.basisSurface`). Pre-implementation specs live only in `docs/architecture/specs/<id>.spec.md`.
- **Zero Snippet Anti-Patterns:** Use `BasicText` (never `androidx.compose.material3.*`), never stack `.basisFocusRing`/`.basisMinTouchTarget`/`.basisIndication` onto `.basisClickable`, and never pair `colors.content.inverse` onto `colors.brand.primary`.
- **Studio CSS Scope:** Studio chrome consumes `--docs-*` (mapped from `--d-*`); `SceneFrame` consumes `--b-*` exclusively.

---

## 3. Verification Sequence & Report

1. `./gradlew :docs:docs-extract:generateDocsJson`
2. `./gradlew :docs:docs-extract:verifyDocsJson`
3. `./gradlew :demo-app:assembleDebug`
4. `npm test --prefix docs/docs-model`
5. `npm run check --workspace @basis/docs-fumadocs && npm test --workspace @basis/docs-fumadocs`
6. `node scripts/agent/check_root_markdown_ssot.mjs`
7. Execute `.agents/skills/basis-self-review/SKILL.md` (`W8`) and `python3 scripts/agent/agent_gate.py signoff`.

```markdown
## Docs & Studio Sync Report: <Scope>
- **`verifyDocsJson` & Schema Parity:** PASS
- **Sample Compilation (`:demo-app:assembleDebug`):** PASS
- **Root & MDX SSoT + Style Guide Scan:** PASS (0 banned words, 0 unknown symbols)
- **Studio Contrast & Scope Tests:** PASS
- **Sign-Off Receipt:** `BASIS-SIGNOFF-SHA256:<digest>`
```

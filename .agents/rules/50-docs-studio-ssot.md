# Rule 50: Documentation, Style Guide & Studio Workbench SSoT
**Scope:** `docs/**/*`, `README.md`, `CONTRIBUTING.md`

- **Zero Hand-Edits to Generated Data:** Never edit `docs/docs-data/*.json` or `*.schema.json` directly. Run `./gradlew :docs:docs-extract:generateDocsJson` and verify with `npm test --prefix docs/docs-model` + `npm test --workspace @basis/docs-fumadocs`.
- **Zero Phantom or Stale Symbols:** Every `Basis*` symbol, `ComponentId.*`, and dotted token path in `.mdx`, `README.md`, and `CONTRIBUTING.md` must exist in `docs/docs-data/*.json` (`check_root_markdown_ssot.mjs`). Never hardcode component/modifier inventory lists in prose.
- **Snippet Safety:** Every Kotlin snippet must compile via `:demo-app:generateSampleWrappers`, use `BasicText` (never `androidx.compose.material3.*`), obey Rule 20 (no duplicate interaction modifiers), and never pair `colors.content.inverse` onto `colors.brand.primary`.
- **Banned Marketing Phrases:** Never use phrases banned in `docs/STYLE_GUIDE.md` §4 (canonical list owned there — don't copy it here).
- **Studio Token Boundary:** Studio chrome consumes `--docs-*` (from `--d-*`); `SceneFrame` stage consumes `--b-*` exclusively.

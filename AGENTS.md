# AGENTS.md: Basis

Basis — Jetpack Compose design system & Kotlin Multiplatform OKLCH theme engine. Public API `Basis`-prefixed. Apache 2.0. `minSdk = 24`, `targetSdk = 36`, `compileSdk = 37`, `jvmToolchain = 21`.

---

## 1. Mandatory Session Start & Progressive Rule Loading

Before reading or editing any repository file, execute in order:

1. **Preflight:** Run `python3 scripts/agent/agent_gate.py preflight` to inspect JDK 21, Node 22+, `adb` hardware status, `.git`, and graph freshness.
2. **Graph Navigation (Strict — Never Walk Directories Blindly):**
   - Query `.ua/knowledge-graph.json` and `graphify-out/graph.json` first via `python3 scripts/agent/query_graphs.py --symbol <Name> --neighbors` (or `--file <path>`).
3. **Load Only Matching Progressive Rule Cards (`.agents/rules/`):**
   - Always load `.agents/rules/00-core-protocol.md`.
   - Touching `basis-theme/**` or `docs/docs-runtime/**` → load `.agents/rules/10-theme-engine-kmp.md`.
   - Touching `basis-components/src/main/**` → load `.agents/rules/20-compose-components.md`.
   - Touching `**/modifiers/**`, `**/primitives/**`, or `**/surface/**` → load `.agents/rules/30-modifier-nodes-perf.md`.
   - Touching any `public` symbol, KDoc, or `*.api` → load `.agents/rules/40-public-api-kdoc.md`.
   - Touching `docs/**`, `README.md`, or `CONTRIBUTING.md` → load `.agents/rules/50-docs-studio-ssot.md`.
   - Touching `**/src/*Test/**`, `demo-app/**`, or `*benchmark*` → load `.agents/rules/60-testing-benchmarks.md`.
4. **Activate the Matching Domain Skill (`.agents/skills/`):**
   - Architecture / module DAG / package hygiene → `.agents/skills/basis-architecture-guardian/SKILL.md`
   - Theme engine / OKLCH / consumer personas → `.agents/skills/basis-theme-reviewer/SKILL.md`
   - New/modified component or modifier → `.agents/skills/basis-create-component/SKILL.md`
   - Visual Light/Dark + `adb` + Perfetto evaluation → `.agents/skills/basis-evaluate-component/SKILL.md`
   - Public API / stability / binary compatibility → `.agents/skills/basis-api-steward/SKILL.md`
   - Docs extraction / sidecars / Studio sync → `.agents/skills/basis-docs-sync/SKILL.md`
   - Build logic / CI / benchmarks / release → `.agents/skills/basis-ci-release/SKILL.md`
   - **Pre-exit adversarial audit (MANDATORY on every task)** → `.agents/skills/basis-self-review/SKILL.md`

---

## 2. Non-Negotiable Repository Invariants

- **Formatting & Static Analysis:** `.editorconfig` (`utf-8`, `lf`, 4-space indent, `max_line_length = 120`; owners `.editorconfig` / `config/detekt/detekt.yml` — reference, don't copy values). Format via `./gradlew ktlintFormat`; check via `./gradlew ktlintCheck` and `./gradlew detekt` (`config/detekt/detekt.yml`, `maxIssues: 0`). Never add `@Suppress` in source files—fix the root structure or update `config/detekt/detekt.yml` with explicit justification. Analyse Detekt violations first: if source complies and the rule looks wrong, treat as false positive—tweak the rule (targeted but generalised) or except the file in `detekt.yml`; don't disable rules locally.
- **3-File Micro-Batches:** Edit at most 3 files before running `python3 scripts/agent/agent_gate.py check-edit <files>` and compiling the touched module.
- **Owning-Layer Single Source of Truth:** Fix issues in their lowest owning layer (`basis-theme` → `basis-components` → `demo-app` / `docs`). Tight scope; zero drive-by refactors.
- **Naming & Suffixes:** `Basis` prefix strictly reserved for public API root entrypoints, composables, and public contracts. Internal types stay unprefixed. 1:1 filename-to-declaration match (extension/top-level files take receiver or domain noun, e.g. `ColorConversions.kt`). Suffixes declare layer role (`<Domain>Tokens` models, `<Dimension>Value` units, `<Domain>Intent|Control|Overrides` contracts, `<Domain><Stage>` pipeline); `*Utils`, `*Helper`, `*ExtensionFunctions`, and non-`CompositionLocal` `*Provider` are banned. Constants use `SCREAMING_SNAKE_CASE` (existing spacing/motion/shape constants predate this—don't mass-rename). Use **"token"**—never **"leaf"**.
- **Extension Functions:** Prefer extensions for single-parameter functions on existing types; exceptions are primitives and `String`—prefer top-level functions there.
- **Comments & Ordering:** Sophisticated comments only when needed; no personal notes or change-tracking. Order public → internal → private, higher- to lower-level; private constants at file bottom, after public API.
- **Generated Content Transparency:** Never manually edit `**/generated/**`, `docs/docs-data/*.json`, `docs/docs-model/schemas/*.schema.json`, `**/*.api`, or `baseline-prof.txt`. Always run their owning Gradle generator (`:docs:docs-extract:generateDocsJson`, `releaseApiDump`, `syncBaselineProfile`). Generated files live under a `generated/` directory in their owning package/module; generated sources carry an `AUTO-GENERATED FILE. DO NOT MODIFY DIRECTLY.` header, generated JSON declares provenance via schema-backed metadata.
- **Zero Dead Knobs & Zero Phantom Components:** Every public `BasisIntent` / `BasisEnvironment` knob must have a downstream consumer and a differential test. Every documented component or modifier must exist as implemented, tested source code. Pre-implementation specs live exclusively in `docs/architecture/specs/<id>.spec.md`.
- **Mandatory Sign-Off Gate:** No task is complete until `.agents/skills/basis-self-review/SKILL.md` finds `0` defects AND `python3 scripts/agent/agent_gate.py signoff` (which executes `audit_zero_defect.py`, `./gradlew verifyAll`, `./gradlew unitTests`, and `docsTests` when applicable) emits a valid `BASIS-SIGNOFF-SHA256:<digest>` receipt.

---

## 3. Module Map

Orientation only—module roles are owned by `settings.gradle.kts` / `build-logic`; don't restate volatile detail here.

- `:basis-theme` — Pure Kotlin Multiplatform (`jvm` + `js`) + KSP (`:basis-theme-ksp`); OKLCH resolution pipeline (`BasisIntent` → `ResolvedThemePair`). Zero Android/Compose dependencies.
- `:basis-lint` — Kotlin JVM Android Lint rules, consumed by `:basis-components` via `lintChecks(project(":basis-lint"))`.
- `:basis-components` — Android Jetpack Compose library (`io.github.alph_a07.basis.components`), `BasisTheme`, foundation modifiers, primitives, and `Basis*` components.
- `:docs-runtime` — KMP (`js` + `jvm`) CSS custom-property emitter (`--b-*`, `--d-*`) backed by `:basis-theme`.
- `:docs:docs-extract` + `docs/docs-model` + `docs/docs-fumadocs` — Kotlin AST/KDoc JSON extractor, AJV schema + sidecar MDX validator, Next.js + Fumadocs site & Studio workbench.
- `:demo-app` — Physical-device showcase & compile-verified sample harness.
- `:basis-benchmark` & `:basis-baseline-profile` — Hardware Macrobenchmark & ART baseline profile generators.
- `build-logic` — Gradle conventions (`verify-all-conventions`, `test-conventions`, `verify-identifier-parity`, `sync-screenshots`) + `:basis-detekt-rules` + `:basis-theme-ksp`.

---

## 4. Rule Conflict & Escalation Protocol

If a request conflicts with any invariant above or requires a breaking change to an existing public contract:
1. **Stop before writing code.**
2. Name the exact rule/contract and explain what the request breaks + its blast radius.
3. Present concrete compliant alternatives and wait for the user's decision. Never silently work around a rule or edit `AGENTS.md` to weaken enforcement.

If you think a rule is wrong or outdated: say so. Don't edit this file to resolve it.

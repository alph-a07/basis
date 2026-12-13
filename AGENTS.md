# AGENTS.md: Basis

Basis — Jetpack Compose design system. Public API `Basis`-prefixed. Apache 2.0. minSdk 24, targetSdk 36, compileSdk 37.

---

## 1. Source-stage conventions (tight — enforce at source, not config copy)

Pointer `Conventions` branch: always load; `KDoc` / `Architecture` branches: only on relevant tasks.

Enforcement lives in source — reference, don't copy:

- **Editor / format:** `.editorconfig` (`utf-8`, `lf`, 4-space indent, `ktlint_code_style = android_studio`,
  `max_line_length = 120`, trailing commas allowed, `ktlint_standard_filename = disabled` for `basis/tokens/**`). Format
  with `./gradlew ktlintFormat`; check with `ktlintCheck`.
- **Detekt (current rules):** `config/detekt/detekt.yml` — `maxIssues: 0`, exclusions `basis|basis>.*`, custom rulesets
  active (see exclusions for `OklchDerivation.kt`, `FontAssignment.kt`, etc.). Check with `./gradlew detekt`. **Analyse
  violations:** if source complies and rule looks wrong, treat as false positive; for custom rules, tweak the rule (
  targeted but generalised) to avoid recurring false positives. If special-case exemptions are required, suppress or
  except files in `detekt.yml` (best suited: `excludes` or module-level `exclude`). Don't disable rules locally; fix
  source or update rule/config.
- **Compliance gate:** conclude only after `./gradlew verifyAll` passes (assemble / test / lint / detekt / ktlintCheck /
  releaseApiCheck across all modules + build-logic). Single command, not piecemeal.
- **Testing tasks:** `./gradlew test` runs unit tests across all modules. `./gradlew tests` runs both unit tests and
  Android instrumentation tests on the first available connected device (auto-targeted via `adb` or `ANDROID_SERIAL`).
- **Source of truth / tight scope:** One owner per constant / logic (`Single source`). Changes stay tight — scoped, no
  drive-by renames / refactors. If a fix duplicates logic, fix the root or ask.
- **Public API & naming:** `Basis` prefix reserved strictly for public API root entrypoints, composables, and public
  contracts. Internal types, pipeline stages, and internal files remain unprefixed. Constants `SCREAMING_SNAKE_CASE`.
  Existing spacing/motion/shape constants predate convention; don't mass-rename.
- **Files & declarations:** 1:1 match between file name and primary declaration (`ClassName.kt`). Extension and
  top-level function files take the receiver type or cohesive domain noun (`IntentValidation.kt`,
  `ColorConversions.kt`). Suffixes `*ExtensionFunctions`, `*Utils`, `*Helper` are banned.
- **Suffix consistency:** Suffixes declare layer role: `<Domain>Tokens` (models), `<Dimension>Value` (units),
  `<Domain>Intent` / `<Domain>Control` / `<Domain>Overrides` (contracts), `<Domain><Stage>` (pipeline), `Basis<Name>` /
  `Basis<Name>Defaults` / `<Name>Tokens` (components).
- **Extension Functions:** Prefer extension functions for single-parameter functions on existing types. Exceptions:
  Primitive types (`Int`, `Float`, `Double`, `Long`, `Short`, `Byte`, `Char`, `Boolean`) and `String` — prefer top-level
  functions.
- **Terminology:** Use "token" — never "leaf" — across KDoc, comments, test names, identifiers, and compiler plugins.
- **Comments & readability (co-located):** Sophisticated, production-ready comments only when needed; concise; no
  personal notes / change-tracking. Order APIs public → internal → private; higher-level to lower-level; top to bottom.
  Put private constants at bottom of file, after public API, to avoid cluttering the top. No explanatory comments
  tracking this edit.
- **Generated content & transparency:** Code generators are the single source of truth for their targets; never
  manually edit generated files. Generated files must consistently live under a `generated/` directory within their
  owning package or module. Generated source files (`.kt`, `.ts`, `.css`, `.mdx`) must include an
  `AUTO-GENERATED FILE. DO NOT MODIFY DIRECTLY.` header comment. Generated JSON files must declare provenance via
  schema-backed metadata (`"provenance"`, `"$comment"`, or `"source"`) rather than unsupported raw comment syntax.
- **Documentation synchronization & Zero phantom components:** Every developed or modified component, modifier, or
  public API in `basis-components` must have its corresponding documentation metadata (`@BasisModifierDoc`,
  `@BasisComponentDoc`), extraction pipeline entry, and sidecar MDX created or updated in lockstep in the same task.
  Undeveloped, proposed, or phantom components must NEVER be documented in the catalog, sidebar, models, sidecars, or site;
  documentation must strictly reflect real, implemented, and tested source code. Conclude component tasks only after
  running `./gradlew :docs:docs-extract:generateDocsJson` and validating with `npm test --prefix docs/docs-model`.

**Done when (conventions):** `Basis` prefix verified for public API only → 1:1 declaration match → suffix consistency
verified → no 'leaf' terminology (use 'token') → `SCREAMING_SNAKE_CASE` for new constants → no duplication (single
source) → tight, no drive-by → generated content transparency verified → documentation synchronized (zero phantom
components, sidecars updated) → `./gradlew verifyAll` passes.

---

## 2. KDoc (tight — observations from source)

Pointer `KDoc` branch: only when adding/changing public composables, tokens, or config.

Rules (tight):

- **Coverage:** every public symbol (class, enum, interface, object, annotation, value/data class,
  public fun with contract, public property) has KDoc. Zero exceptions. Internal / private excluded.
- **Structure:** `/** One-line standalone summary. */` mandatory for enums / simple types. For complex
  types, brief paragraph only if contract is non-obvious. `@property` for primary-constructor properties;
  never redundant `@param` for same props. Brief `@param` / `@return` / `@throws` only when they carry
  non-obvious contracts (units, ranges, coercion vs reject, `null` meaning, required vs optional).
- **Contracts at property level:** `@property` must include unit (`dp`, `em`, `ms`), range (`>= 0`),
  coercion (`Float` truncated), or `null` meaning when applicable — observe `DpValue` (`>= 0`, finite).
- **Init / require:** `@throws` documents every `require` / `check` condition in init block.
- **References:** references to other sources must be explicitly put between squared braces (`[DpValue]`), not just
  mentioned in text. Don't invent references; only reference existing public symbols. Add import to the referenced
  symbol if needed, do not put entire path inline in KDoc.
- **Usage examples:** minimal fenced `kotlin` when adding new public component; `@sample` only if
  `build-logic` samples source set exists (observed: none yet — do not invent).
- **Voice:** third person, present, neutral (`Reports loop bodies...`, `Value wrapper for...`).
  Never first/second person (`we`, `your`), never imperative (`Use this...`), never marketing
  (`beautiful`, `elegant`).
- **Release-ready:** must pass Google / JetBrains / AndroidX KDoc bar. If not, ask.

Reference (disclosed — only load on `KDoc` branch): `basis-theme` source (`DpValue`, `ThemeMode`,
`BasisTokenPathFamily`) and `basis-components` / `basis-lint` public detectors for live patterns.
Don't restate token values; Governance / token docs own them.

---

## 3. Architecture & Context Navigation (strictly enforced via graphs)

Pointer `Architecture deep-dive` / `Context navigation` branch: consult graphs before exploring or modifying code.
Deeper layer/DAG, pipeline stage symmetry, and domain breakdown are volatile — do not guess or restate here.

- **Strict graph navigation rule:** Always gather context through graphs rather than unguided directory walking:
  - **Knowledge graph (`/understand`):** Primary source of truth for architectural layers, domain flows, and conceptual
    tours (`.ua/knowledge-graph.json`). Use `/understand-*` skills (`understand-explain`, `understand-domain`,
    `understand-diff`, `understand-chat`) for architectural questions, layer boundaries, and domain invariants.
  - **Context graph (`/graphify`):** Primary source of truth for structural relationships, AST call paths, and
    cross-module dependencies (`graphify-out/graph.json`). Use `/graphify query`, `/graphify path`, and
    `/graphify explain` to trace symbols, explore connections, and plan changes before touching code.
  - **Sync requirement:** Keep graphs refreshed (`/understand` and `/graphify --update`) when completing substantial
    refactors, moving modules, or adding components.

Modules (module-level only; see `build-logic` / `settings.gradle.kts` for exact roles):

- `basis-components`: Android library (`android.library`), Compose compiler, namespace
  `io.github.alph_a07.basis.components`, public API `Basis*` composables.
- `basis-theme`: Kotlin Multiplatform (`kotlin.multiplatform` JVM + JS) + KSP (`ksp`),
  resolution / codegen (`ThemeMode`, `ResolvedTheme`, tokens), conventions `detekt-conventions` / `ktlint-conventions`.
- `basis-lint`: Kotlin JVM, detekt rules (`io.github.alph-a07:basis-detekt-rules`); custom ruleset at
  `config/detekt/detekt.yml`.
- `docs-runtime`: Kotlin Multiplatform (`kotlin.multiplatform`), docs theme resolution and CSS emission.
- `docs/docs-data` + `docs/docs-extract` + `docs/docs-model`: generated docs data contract (JSON from Kotlin
  sources), extractor pipeline (`generateDocsJson` / `verifyDocsJson`), and schema validators + sidecars.
- `docs/docs-fumadocs`: Next.js + Fumadocs static site (`@basis/docs-fumadocs`) — generated reference pages
  from `docs/docs-data`, narrative content, Studio workbench, static search, and `llms.txt` surfaces.
- `demo-app`: Android application (`android.application`), Compose compiler, namespace `io.github.alph_a07.basis.demo`;
  SDK `compileSdk = 37`, `minSdk = 24`, `targetSdk = 36`.
- `build-logic`: convention plugins (`verify-all-conventions`, `detekt-conventions`, `ktlint-conventions`).

---

## 4. Conflict with a rule

Stop before writing. Name rule. Say what the request breaks. Offer compliant alternative or options. Wait
for answer. Don't silently comply, don't work around.

If you think a rule is wrong / outdated: say so. Don't edit this file to resolve it.


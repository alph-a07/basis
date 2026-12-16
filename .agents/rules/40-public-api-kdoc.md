# Rule 40: Public API Stability, ABI Hygiene & Release-Bar KDoc
**Scope:** `basis-theme/src/commonMain/**/*.kt`, `basis-components/src/main/**/*.kt`, `**/*.api`

- **100% Public KDoc Coverage:** Every public class, enum, entry, object, function, and property requires third-person neutral present-tense KDoc (`/** Resolves ... */`). Never use first/second person (`we`, `your`), imperatives (`Use this...`), marketing words, or "leaf" (use "token").
- **Exact Behavioral Truthfulness:** Document units (`dp`, `em`, `ms`), valid ranges (`>= 0`, finite), `null` semantics, hit-slop vs visual size behavior, `@property` on primary-constructor props (never duplicate `@param`), `@throws` for every `require`/`check`, and `[Bracketed]` links with imports.
- **Contract Precision & References:** Brief `@param`/`@return` only for non-obvious contracts—coercion vs reject (e.g. `Float` truncated), ranges, `null` fallback. Only reference existing public symbols (add the import; never inline a full path or invent a symbol). Live patterns: `DpValue` (`>= 0`, finite), `ThemeMode`, `BasisTokenPathFamily` in `basis-theme`. New public components carry a minimal fenced `kotlin` usage example; no `@sample` yet (no samples source set in `build-logic`—don't invent one). If KDoc cannot meet the release bar, ask instead of shipping.
- **Binary Compatibility (`*.api`):**
  - Zero `public data class` in `basis-components` (`copy$default` breaks binary evolution).
  - Mark constructors on `*Ambient`, `*Locals`, and `BasisDiagnostics` `internal`.
  - Keep build-time doc annotations (`@BasisComponentDoc`, `@BasisModifierDoc`) `internal`.
  - Never accept bare `List<T>`, `Set<T>`, or `Map<K, V>` on `@Composable` APIs unless stabilized.
  - Deprecations require `@Lifecycle(addedIn = "...", deprecatedIn = "...")` + `@Deprecated(..., ReplaceWith(...))`.

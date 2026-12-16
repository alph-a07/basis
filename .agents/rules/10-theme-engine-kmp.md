# Rule 10: KMP Theme Engine & Resolution Pipeline
**Scope:** `basis-theme/**/*.kt`, `docs/docs-runtime/**/*.kt`

- **Pure KMP (`explicitApi()`):** Zero `android.*` or `androidx.compose.*` imports. Use `formatDeterministic` (never `String.format` or `Locale`-dependent formatting) so JVM and JS outputs match bit-for-bit.
- **10-Stage Boundaries:** Keep `NormalizeStage` (sanitization), `IdentityStage` (brand OKLCH), `FontStage`, `BaseStage`, `DeriveStage` (feel modulation), `ControlStage` (`TokenOverrides`), `ComponentStage` (specificity cascade), and `EnforceStage` (WCAG contrast & floor clamps) strictly separated.
- **Zero Silent No-Op Knobs:** Every public property added to `BasisIntent`, `BasisEnvironment`, or `ColorTokens` MUST be consumed in a resolution stage, exposed in `BasisTheme` (`basis-components`) + `docs-runtime`, and proven with a differential test (`knob = A != knob = B`).
- **Token Codegen:** Annotate token models with `@BasisTokenPathFamily` so `:basis-theme-ksp` generates `*TokenPath` and `DocsMetadata`—never hand-write `generated/` files.

```kotlin
// ❌ BAD: Intake property sanitized in NormalizeStage but never read in DeriveStage/EnforceStage/FontStage
public class FontControl(public val features: Map<TypographyTokenPath, FontFeatureSpec> = emptyMap())

// ✅ GOOD: Wired through FontStage -> TypeRole.features -> CSS font-feature-settings & Compose TextStyle
```

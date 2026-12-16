# Rule 20: Jetpack Compose Components & Ambient Contracts
**Scope:** `basis-components/src/main/**/*.kt`

- **Semantic API Only:** `Basis` prefix on public composables/contracts only (`explicitApi()`). Never expose raw styling parameters (`backgroundColor`, `contentColor`, `cornerRadius`, `padding`, `elevation`).
- **Pre-Resolved Component Styles:** Read styles via `BasisTheme.components.lookup(ComponentId.<Name>, variant, stateId)`—never run contrast math or unmemoized derivation inside `@Composable` bodies.
- **Ambient Content Propagation:** Containers provide `LocalBasisContentColor` (and, from §7.2/Phase 2, `LocalBasisTextStyle` / `LocalBasisIconSize`); child text/icons inherit `LocalBasisContentColor.current` so `Inverse`, `Glass`, and `Brand` surfaces never render dark-on-dark ink.
- **Zero Duplicate Interaction Modifiers:** `basisClickable`, `basisSelectable`, and `basisToggleable` already include `basisFocusRing`, indication, and `basisMinTouchTarget`.

```kotlin
// ❌ BAD: Duplicate focus ring + touch target nodes, and unreadable BasicText on Inverse surface
BasisSurface(variant = SurfaceVariant.Inverse, modifier = Modifier.basisMinTouchTarget().basisClickable(onClick = onClick)) {
    BasicText("Save", style = BasisTheme.typography.content.level1)
}

// ✅ GOOD: Single interaction modifier (or interactive BasisSurface) + LocalBasisContentColor-aware ink
BasisSurface(variant = SurfaceVariant.Inverse, modifier = Modifier.basisClickable(onClick = onClick)) {
    BasicText("Save", style = BasisTheme.typography.content.level1.copy(color = LocalBasisContentColor.current))
}
```

# Rule 30: Modifier.Node Architecture & Zero-Allocation Draw Phase
**Scope:** `basis-components/src/main/**/modifiers/**/*.kt`, `**/primitives/**/*.kt`, `**/surface/**/*.kt`

- **Co-Located `Modifier.Node`:** Co-locate non-composable `fun Modifier.basis<Name>(...)` factory + `private class <Name>Element : ModifierNodeElement` + `private class <Name>Node : Modifier.Node` in a single file. Never use `Modifier.composed {}`.
- **Zero Allocations in `ContentDrawScope.draw()`:** Never instantiate `Path()`, `Paint()`, `Stroke()`, `Matrix()`, `RoundedCornerShape()`, `Brush.*Gradient()`, or call `shape.createOutline(...)` unconditionally per frame. Cache geometry/brushes keyed on `(size, layoutDirection, density, shape, params)` (surface nodes also key on radius/depth/language — see `basis-evaluate-component` DEVICE-PROFILING §4).
- **Per-Node Resource Lifecycle:** Own `Paint` per node instance (never mutate a top-level singleton `Paint`). Acquire `GraphicsLayer` via `requireGraphicsContext().obtainGraphicsLayer()` and always release it in `override fun onDetach()`.
- **Reduced Motion:** Short-circuit animations immediately when `BasisTheme.motion.preferReducedMotion` is `true`; never block input behind `delay()` or `job.join()`.

```kotlin
// ❌ BAD: Allocates Outline + Stroke every frame at 120 Hz
override fun ContentDrawScope.draw() {
    drawOutline(shape.createOutline(size, layoutDirection, this), color, style = Stroke(width.toPx()))
}

// ✅ GOOD: Recomputes cached Outline + Stroke only when size, direction, density, shape, or width changes
```

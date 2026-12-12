package io.github.alph_a07.basis.components.modifiers

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DpTouchBoundsExpansion
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.TouchBoundsExpansion
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import io.github.alph_a07.basis.components.annotation.BasisModifierDoc
import io.github.alph_a07.basis.components.theme.BasisTheme
import io.github.alph_a07.basis.components.theme.conversion.toDp
import io.github.alph_a07.basis.components.theme.locals.LocalBasisTheme
import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl

private val DEFAULT_MIN_TOUCH_TARGET_DP: Dp = 48.dp

/**
 * Enforces a minimum accessible touch target size on the modified element without altering visual size.
 *
 * The visual layout size is left exactly as measured; only the pointer hit bounds expand
 * symmetrically (via [PointerInputModifierNode.touchBoundsExpansion]) until the hit target
 * reaches the effective minimum. The effective minimum is the larger of the call-site [min]
 * and the theme constraint from [ConstraintsControl.minTouchTarget] (via
 * [BasisTheme.minTouchTarget]), and is never below the `48.dp` floor: a call-site or theme
 * value below `48.dp` is clamped up to `48.dp`. When [min] is unspecified ([Dp.Unspecified]),
 * the minimum target dimension is driven by the theme constraint, falling back to `48.dp`.
 *
 * @param min Minimum touch target dimension in [Dp], defaults to [Dp.Unspecified] to follow theme constraints.
 * @return Configured [Modifier].
 */
@BasisModifierDoc(
    id = "basis-min-touch-target",
    role = "None",
    minTouchTargetDp = 48,
    touchTargetEnforced = true,
    respectsReducedMotion = false,
    sampleCode =
        "// Visual size stays 24.dp; the hit target expands to at least 48.dp.\n" +
            "Box(\n" +
            "    modifier = Modifier\n" +
            "        .size(24.dp)\n" +
            "        .basisMinTouchTarget()\n" +
            "        .basisClickable { /* action */ }\n" +
            ") {\n" +
            "    BasicText(\"Close\")\n" +
            "}",
)
public fun Modifier.basisMinTouchTarget(min: Dp = Dp.Unspecified): Modifier =
    basisModifier() then TouchTargetElement(min)

/**
 * Enforces a minimum accessible touch target size on the modified element using a Basis token dimension.
 *
 * @param min Minimum touch target dimension in [DpValue].
 * @return Configured [Modifier].
 */
public fun Modifier.basisMinTouchTarget(min: DpValue): Modifier = basisMinTouchTarget(min.toDp())

private data class TouchTargetElement(
    val min: Dp,
) : ModifierNodeElement<TouchTargetModifierNode>() {

    override fun create(): TouchTargetModifierNode = TouchTargetModifierNode(min)

    override fun update(node: TouchTargetModifierNode) {
        node.minSize = min
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "basisMinTouchTarget"

        properties["min"] = min
    }
}

/**
 * Resolves the effective minimum touch target in [Dp]: the larger of the call-site [callSiteMin]
 * (`0.dp` when unspecified) and the theme constraint [themeConstraintMin], clamped to at least
 * the `48.dp` floor. A `null` [themeConstraintMin] falls back to the floor.
 */
internal fun effectiveMinTouchTargetDp(
    callSiteMin: Dp,
    themeConstraintMin: Dp?,
): Dp {
    val floor =
        maxOf(
            themeConstraintMin ?: DEFAULT_MIN_TOUCH_TARGET_DP,
            DEFAULT_MIN_TOUCH_TARGET_DP,
        )
    val requested = if (callSiteMin.isSpecified) callSiteMin else 0.dp

    return maxOf(requested, floor)
}

private class TouchTargetModifierNode(
    var minSize: Dp,
) : Modifier.Node(), LayoutModifierNode, PointerInputModifierNode, CompositionLocalConsumerModifierNode {

    private var expansion: TouchBoundsExpansion = TouchBoundsExpansion.None

    override val touchBoundsExpansion: TouchBoundsExpansion
        get() = expansion

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        // Hit bounds only: this node consumes no pointer events itself.
    }

    override fun onCancelPointerInput() {
        // Hit bounds only: this node consumes no pointer events itself.
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        val themeConstraintMin =
            currentValueOf(LocalBasisTheme)?.constraints?.minTouchTarget?.minSize?.toDp()
        val effectiveMin = effectiveMinTouchTargetDp(minSize, themeConstraintMin)

        val horizontalShortfall = (effectiveMin - placeable.width.toDp()).coerceAtLeast(0.dp)
        val verticalShortfall = (effectiveMin - placeable.height.toDp()).coerceAtLeast(0.dp)
        val halfHorizontal = horizontalShortfall / 2
        val halfVertical = verticalShortfall / 2
        expansion =
            DpTouchBoundsExpansion
                .Absolute(
                    left = halfHorizontal,
                    top = halfVertical,
                    right = halfHorizontal,
                    bottom = halfVertical,
                )
                .roundToTouchBoundsExpansion(this)

        return layout(placeable.width, placeable.height) {
            placeable.place(0, 0)
        }
    }
}

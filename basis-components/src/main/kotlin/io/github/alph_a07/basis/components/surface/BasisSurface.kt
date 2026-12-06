package io.github.alph_a07.basis.components.surface

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.dp
import io.github.alph_a07.basis.components.annotation.BasisComponentDoc
import io.github.alph_a07.basis.components.modifiers.basisSurface
import io.github.alph_a07.basis.components.theme.BasisTheme
import io.github.alph_a07.basis.components.theme.conversion.toComposeUniversalStyle
import io.github.alph_a07.basis.components.theme.conversion.toDp
import io.github.alph_a07.basis.components.theme.locals.LocalBasisContentColor
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentExtraPatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.resolution.component.resolveComponentStyle as resolveThemeComponentStyle
import io.github.alph_a07.basis.theme.tokens.core.resolveIn
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec

/**
 * Renders a foundational surface container with semantic presentation styling.
 *
 * Coordinates corner shape, background fill, boundary border, elevation depth shadow, and
 * ambient [LocalBasisContentColor] for descendant content.
 *
 * @param modifier Composable [Modifier] applied to the outer container.
 * @param variant Semantic presentation variant defining surface and content styling.
 * @param shape Corner [Shape] conforming to the surface container.
 * @param color Explicit background fill color overriding variant styling when specified.
 * @param contentColor Explicit content color overriding variant styling when specified.
 * @param border Boundary [BorderStroke] framing the perimeter of the surface container.
 * @param depth Elevation [DepthSpec] casting ambient shadow beneath the surface container.
 * @param clip Whether to clip container children to [shape]. Defaults to true.
 * @param content Composable slot hosted within the surface container.
 */
@BasisComponentDoc(
    id = "surface",
    family = "Foundation",
    role = "None",
    minTouchTargetDp = 0,
    respectsReducedMotion = true,
    quickStartSample =
        "BasisSurface(\n" +
            "    variant = SurfaceVariant.Elevated,\n" +
            ") {\n" +
            "    BasicText(\"Elevated Surface\")\n" +
            "}",
)
@Composable
public fun BasisSurface(
    modifier: Modifier = Modifier,
    variant: SurfaceVariant = SurfaceVariant.Default,
    shape: Shape = BasisSurfaceDefaults.shape(variant),
    color: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    border: BorderStroke? = null,
    depth: DepthSpec? = null,
    clip: Boolean = true,
    content: @Composable () -> Unit,
) {
    val currentTheme = BasisTheme.current.theme
    val overrides = BasisTheme.componentOverrides
    val resolvedStyle =
        remember(variant, currentTheme, overrides) {
            val style =
                resolveThemeComponentStyle(
                    id = ComponentId.Surface,
                    variant = variant,
                    overrides = overrides,
                    theme = currentTheme,
                )
            val universal = style.universal.toComposeUniversalStyle(currentTheme)
            val extra = style.extra as? ComponentExtraPatch.Surface

            Pair(universal, extra)
        }
    val resolvedUniversal = resolvedStyle.first
    val resolvedExtra = resolvedStyle.second

    val surfaceColor = resolveSurfaceColor(color, variant, resolvedUniversal.surface)
    val effectiveContentColor = resolveContentColor(contentColor, variant, resolvedUniversal.content)
    val resolvedBorder = resolveBorder(border, variant, resolvedUniversal.border, resolvedExtra)
    val depthSpec = resolveDepth(depth, variant, resolvedUniversal.depth, resolvedExtra)
    val effectiveShape = resolveShape(shape, resolvedUniversal.radius)

    CompositionLocalProvider(LocalBasisContentColor provides effectiveContentColor) {
        Box(
            modifier =
                modifier.basisSurface(
                    shape = effectiveShape,
                    color = surfaceColor,
                    border = resolvedBorder,
                    depth = depthSpec,
                    clip = clip,
                ),
            propagateMinConstraints = false,
        ) {
            content()
        }
    }
}

@Composable
@ReadOnlyComposable
private fun resolveSurfaceColor(color: Color, variant: SurfaceVariant, universal: Color?): Color {
    if (color.isSpecified) {
        return color
    }

    return universal ?: BasisSurfaceDefaults.color(variant)
}

@Composable
@ReadOnlyComposable
private fun resolveContentColor(contentColor: Color, variant: SurfaceVariant, universal: Color?): Color {
    if (contentColor.isSpecified) {
        return contentColor
    }

    return universal ?: BasisSurfaceDefaults.contentColor(variant)
}

@Composable
@ReadOnlyComposable
private fun resolveBorder(
    border: BorderStroke?,
    variant: SurfaceVariant,
    universal: Color?,
    extra: ComponentExtraPatch.Surface?,
): BorderStroke? {
    if (border != null) {
        return border
    }
    if (universal != null) {
        val width =
            extra?.borderWidth?.let {
                it.resolveIn(BasisTheme.current.theme.spacing).toDp()
            } ?: 1.dp

        return BorderStroke(width, universal)
    }

    return BasisSurfaceDefaults.border(variant)
}

@Composable
@ReadOnlyComposable
private fun resolveDepth(
    depth: DepthSpec?,
    variant: SurfaceVariant,
    universal: DepthSpec?,
    extra: ComponentExtraPatch.Surface?,
): DepthSpec? {
    if (depth != null) {
        return depth
    }

    return extra?.depth?.let { it.resolveIn(BasisTheme.current.theme.depth) }
        ?: universal
        ?: BasisSurfaceDefaults.depth(variant)
}

private fun resolveShape(shape: Shape, radius: androidx.compose.ui.unit.Dp?): Shape {
    if (radius != null) {
        return RoundedCornerShape(radius)
    }

    return shape
}

/**
 * Default values and token resolution strategies for [BasisSurface].
 */
public object BasisSurfaceDefaults {

    /**
     * Default corner radius applied to surface containers when not overridden by theme.
     *
     * @param variant Semantic presentation variant.
     * @return Corner [Shape] configured for [variant].
     */
    @Suppress("UnusedParameter")
    @Composable
    @ReadOnlyComposable
    public fun shape(variant: SurfaceVariant = SurfaceVariant.Default): Shape =
        RoundedCornerShape(BasisTheme.radius.level2.toDp())

    /**
     * Default surface background fill color for [variant].
     *
     * @param variant Semantic presentation variant.
     * @return Fill [Color] for [variant].
     */
    @Composable
    @ReadOnlyComposable
    public fun color(variant: SurfaceVariant = SurfaceVariant.Default): Color =
        when (variant) {
            SurfaceVariant.Default -> BasisTheme.colors.surface.default
            SurfaceVariant.Elevated -> BasisTheme.colors.surface.elevated
            SurfaceVariant.Recessed -> BasisTheme.colors.surface.recessed
            SurfaceVariant.Outlined -> BasisTheme.colors.surface.default
            SurfaceVariant.Inverse -> BasisTheme.colors.surface.inverse
        }

    /**
     * Default preferred content color for [variant].
     *
     * @param variant Semantic presentation variant.
     * @return Content [Color] for [variant].
     */
    @Composable
    @ReadOnlyComposable
    public fun contentColor(variant: SurfaceVariant = SurfaceVariant.Default): Color =
        when (variant) {
            SurfaceVariant.Inverse -> BasisTheme.colors.content.inverse
            else -> BasisTheme.colors.content.default
        }

    /**
     * Default border stroke for [variant].
     *
     * @param variant Semantic presentation variant.
     * @return [BorderStroke] or `null` if [variant] has no border.
     */
    @Composable
    @ReadOnlyComposable
    public fun border(variant: SurfaceVariant = SurfaceVariant.Default): BorderStroke? =
        when (variant) {
            SurfaceVariant.Outlined -> BorderStroke(1.dp, BasisTheme.colors.border.default)
            else -> null
        }

    /**
     * Default depth elevation and shadow spec for [variant].
     *
     * @param variant Semantic presentation variant.
     * @return [DepthSpec] or `null` if [variant] is not elevated.
     */
    @Composable
    @ReadOnlyComposable
    public fun depth(variant: SurfaceVariant = SurfaceVariant.Default): DepthSpec? =
        when (variant) {
            SurfaceVariant.Elevated -> BasisTheme.depth.level1
            else -> null
        }
}

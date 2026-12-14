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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import io.github.alph_a07.basis.components.annotation.BasisComponentDoc
import io.github.alph_a07.basis.components.modifiers.basisSurface
import io.github.alph_a07.basis.components.theme.BasisTheme
import io.github.alph_a07.basis.components.theme.conversion.ComposedStyle
import io.github.alph_a07.basis.components.theme.conversion.toColor
import io.github.alph_a07.basis.components.theme.conversion.toComposedStyle
import io.github.alph_a07.basis.components.theme.conversion.toDp
import io.github.alph_a07.basis.components.theme.locals.LocalBasisBackdropColor
import io.github.alph_a07.basis.components.theme.locals.LocalBasisContentColor
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish

/**
 * Renders a foundational surface container with semantic presentation styling.
 *
 * Coordinates corner shape, background fill, boundary border, elevation depth shadow, and
 * ambient [LocalBasisContentColor] for descendant content. Styling comes from the pre-resolved
 * component table compiled during theme resolution; this composable never re-runs rule resolution.
 *
 * @param modifier Composable [Modifier] applied to the outer container.
 * @param variant Semantic presentation variant defining surface and content styling.
 * @param shape Corner [Shape] conforming to the surface container, or null to use the resolved
 * radius (falling back to [BasisSurfaceDefaults.shape]).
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
    states = [StateId.Default],
)
@Composable
public fun BasisSurface(
    modifier: Modifier = Modifier,
    variant: SurfaceVariant = SurfaceVariant.Default,
    shape: Shape? = null,
    color: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    border: BorderStroke? = null,
    depth: DepthSpec? = null,
    clip: Boolean = true,
    content: @Composable () -> Unit,
) {
    val components = BasisTheme.components
    val colors = BasisTheme.colors
    val fontRegistry = BasisTheme.fontRegistry
    val resolvedStyle =
        remember(variant, components, colors, fontRegistry) {
            components.lookup(ComponentId.Surface, variant)?.toComposedStyle(colors, fontRegistry) ?: ComposedStyle()
        }

    val surfaceColor = resolveSurfaceColor(color, variant, resolvedStyle.surface)
    val resolvedContent = resolveContentColor(contentColor, variant, resolvedStyle.content)
    val finish = resolvedStyle.finish
    val parentBackdrop = LocalBasisBackdropColor.current.takeIf { it.isSpecified } ?: colors.surface.default
    val effectiveContentColor =
        if (!contentColor.isSpecified && finish is SurfaceFinish.Translucent) {
            resolveTranslucentContentColor(finish, parentBackdrop, resolvedContent, colors.content.inverse)
        } else {
            resolvedContent
        }
    val effectiveBackdrop =
        if (finish is SurfaceFinish.Translucent) {
            compositeOver(finish.fallbackSurface.toColor().copy(alpha = finish.alpha), parentBackdrop)
        } else {
            surfaceColor
        }
    val resolvedBorder = resolveBorder(border, variant, resolvedStyle.border)
    val depthSpec = resolveDepth(depth, variant, resolvedStyle.depth)
    val effectiveShape = resolveShape(shape, variant, resolvedStyle.radius)

    CompositionLocalProvider(
        LocalBasisContentColor provides effectiveContentColor,
        LocalBasisBackdropColor provides effectiveBackdrop,
    ) {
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
): BorderStroke? {
    if (border != null) {
        return border
    }
    if (universal != null) {
        return BorderStroke(1.dp, universal)
    }

    return BasisSurfaceDefaults.border(variant)
}

@Composable
@ReadOnlyComposable
private fun resolveDepth(
    depth: DepthSpec?,
    variant: SurfaceVariant,
    universal: DepthSpec?,
): DepthSpec? =
    depth ?: universal ?: BasisSurfaceDefaults.depth(variant)

@Composable
@ReadOnlyComposable
private fun resolveShape(shape: Shape?, variant: SurfaceVariant, radius: androidx.compose.ui.unit.Dp?): Shape {
    if (shape != null) {
        return shape
    }
    if (radius != null) {
        return RoundedCornerShape(radius)
    }

    return BasisSurfaceDefaults.shape(variant)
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

/** Composites [foreground] over [backdrop] per channel, returning an opaque color. */
internal fun compositeOver(foreground: Color, backdrop: Color): Color {
    val alpha = foreground.alpha

    return Color(
        red = foreground.red * alpha + backdrop.red * (1f - alpha),
        green = foreground.green * alpha + backdrop.green * (1f - alpha),
        blue = foreground.blue * alpha + backdrop.blue * (1f - alpha),
    )
}

/**
 * Picks the content color that contrasts better against a translucent finish composited
 * over the actual [backdrop] behind this surface.
 */
internal fun resolveTranslucentContentColor(
    finish: SurfaceFinish.Translucent,
    backdrop: Color,
    resolvedContent: Color,
    inverseContent: Color,
): Color {
    val effective = compositeOver(finish.fallbackSurface.toColor().copy(alpha = finish.alpha), backdrop)

    fun ratio(candidate: Color): Float {
        val high = maxOf(candidate.luminance(), effective.luminance())
        val low = minOf(candidate.luminance(), effective.luminance())

        return (high + CONTRAST_EPSILON) / (low + CONTRAST_EPSILON)
    }

    return if (ratio(resolvedContent) >= ratio(inverseContent)) resolvedContent else inverseContent
}

/** Luminance offset in the WCAG contrast ratio formula. */
private const val CONTRAST_EPSILON: Float = 0.05f

package io.github.alph_a07.basis.components.surface

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alph_a07.basis.components.theme.conversion.toColor
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish

/** Bundled inputs for resolving the content color of one surface instance. */
internal data class ContentColorInputs(
    val language: DesignLanguage,
    val glassSurfaceColor: Color,
    val finish: SurfaceFinish?,
    val backdrop: Color,
    val resolvedContent: Color,
    val inverseContent: Color,
    val defaultContent: Color,
)

/** Border color and width selected for one surface instance. */
internal data class BorderSelection(
    val color: Color?,
    val width: Dp?,
)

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
 * Resolves the glass frost surface color: uses [DesignLanguage.Glass.fallbackSurface] when
 * specified, otherwise selects a luminous light or smoked dark tint from polarity.
 */
internal fun resolveGlassSurfaceColor(
    language: DesignLanguage,
    isDark: Boolean,
    elevatedSurface: Color,
): Color {
    val explicit = (language as? DesignLanguage.Glass)?.fallbackSurface?.toColor()
    if (explicit != null) {
        return explicit
    }

    return if (isDark) {
        Color(DARK_GLASS_FROST_ARGB)
    } else {
        compositeOver(Color(LIGHT_GLASS_FROST_ARGB).copy(alpha = GLASS_FROST_ELEVATION_MIX), elevatedSurface)
    }
}

/**
 * Picks the content color that contrasts best against a glass language composited
 * over the actual [backdrop] behind this surface. [defaultContent] joins the candidate
 * set because variants such as Inverse resolve both primary inks to the same color.
 */
internal fun resolveGlassContentColor(
    language: DesignLanguage.Glass,
    backdrop: Color,
    resolvedContent: Color,
    inverseContent: Color,
    defaultContent: Color,
): Color {
    val frost = language.fallbackSurface?.toColor() ?: Color(LIGHT_GLASS_FROST_ARGB)
    val effective = compositeOver(frost.copy(alpha = language.alpha), backdrop)

    return pickContrastingContent(effective, listOf(resolvedContent, inverseContent, defaultContent))
}

/**
 * Picks the content color whose worst contrast across a gradient finish's stops is
 * highest, so ink remains legible at the least favorable point of the gradient.
 */
internal fun resolveGradientContentColor(
    finish: SurfaceFinish.Gradient,
    resolvedContent: Color,
    inverseContent: Color,
    defaultContent: Color,
): Color {
    val stops = finish.stops.map { it.color.toColor() }

    if (stops.isEmpty()) {
        return resolvedContent
    }

    val candidates = listOf(resolvedContent, inverseContent, defaultContent)

    return candidates.maxByOrNull { candidate -> stops.minOf { stop -> ratioBetween(candidate, stop) } }
        ?: resolvedContent
}

/** Returns the content color for this surface's language and finish. */
internal fun resolveEffectiveContentColor(inputs: ContentColorInputs): Color =
    when {
        inputs.language is DesignLanguage.Glass -> {
            val effective =
                compositeOver(inputs.glassSurfaceColor.copy(alpha = inputs.language.alpha), inputs.backdrop)

            pickContrastingContent(
                effective,
                listOf(inputs.resolvedContent, inputs.inverseContent, inputs.defaultContent),
            )
        }

        inputs.finish is SurfaceFinish.Gradient ->
            resolveGradientContentColor(
                finish = inputs.finish,
                resolvedContent = inputs.resolvedContent,
                inverseContent = inputs.inverseContent,
                defaultContent = inputs.defaultContent,
            )

        else -> inputs.resolvedContent
    }

/** Returns the backdrop color nested content composites over for this surface. */
internal fun resolveEffectiveBackdrop(
    language: DesignLanguage,
    parentBackdrop: Color,
    glassSurfaceColor: Color,
    surfaceColor: Color,
): Color =
    if (language is DesignLanguage.Glass) {
        compositeOver(glassSurfaceColor.copy(alpha = language.alpha), parentBackdrop)
    } else {
        surfaceColor
    }

/**
 * Selects the border for one surface: for Neo, preserves its bold high-contrast perimeter
 * even over Outlined defaults while honoring custom explicit border overrides; for other
 * languages an explicit resolved border wins, and Flat synthesizes hairline separation.
 */
internal fun resolveBorderSelection(
    styleBorder: Color?,
    styleBorderWidth: Dp?,
    language: DesignLanguage,
    flatBorder: Color,
    neoBorderContent: Color,
): BorderSelection {
    if (language is DesignLanguage.Neo) {
        val neoColor = if (styleBorder != null && styleBorder != flatBorder) styleBorder else neoBorderContent
        val width = maxOf(styleBorderWidth ?: NEO_BORDER_WIDTH, NEO_BORDER_WIDTH)

        return BorderSelection(color = neoColor, width = width)
    }

    if (styleBorder != null) {
        return BorderSelection(color = styleBorder, width = styleBorderWidth)
    }

    return when (language) {
        is DesignLanguage.Flat -> BorderSelection(color = flatBorder, width = styleBorderWidth)
        else -> BorderSelection(color = null, width = styleBorderWidth)
    }
}

/** Returns the candidate with the highest WCAG contrast ratio against [backdrop]. */
private fun pickContrastingContent(
    backdrop: Color,
    candidates: List<Color>,
): Color = candidates.maxByOrNull { candidate -> ratioBetween(candidate, backdrop) } ?: candidates.first()

/** Returns the WCAG contrast ratio between [foreground] and [background]. */
private fun ratioBetween(
    foreground: Color,
    background: Color,
): Float {
    val high = maxOf(foreground.luminance(), background.luminance())
    val low = minOf(foreground.luminance(), background.luminance())

    return (high + CONTRAST_EPSILON) / (low + CONTRAST_EPSILON)
}

/** Luminance threshold below which the ambient theme surface is treated as dark polarity. */
internal const val DARK_SURFACE_LUMINANCE_THRESHOLD: Float = 0.5f

/** Luminance offset in the WCAG contrast ratio formula. */
private const val CONTRAST_EPSILON: Float = 0.05f

/** Perimeter stroke width synthesized for the neo language. */
private val NEO_BORDER_WIDTH: Dp = 2.dp

/** Luminous cool-tinted white frost fallback for light polarity glass. */
private const val LIGHT_GLASS_FROST_ARGB: Long = 0xFFF7F9FC

/** Smoked cool slate frost fallback for dark polarity glass. */
private const val DARK_GLASS_FROST_ARGB: Long = 0xFF262C38

/** Fraction of light frost blended into elevated light surfaces when resolving default frost. */
private const val GLASS_FROST_ELEVATION_MIX: Float = 0.7f

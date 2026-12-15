package io.github.alph_a07.basis.components.theme.conversion

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import io.github.alph_a07.basis.components.theme.font.FontFamilyRegistry
import io.github.alph_a07.basis.components.theme.locals.BasisColorLocals
import io.github.alph_a07.basis.theme.resolution.component.ResolvedStyle
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish

/**
 * Compose-ready representation of a [ResolvedStyle].
 *
 * Produced only from styles already resolved during theme resolution; conversion never
 * re-runs rule resolution in composition.
 *
 * @property surface Surface fill color.
 * @property content Foreground content color.
 * @property border Border stroke color.
 * @property radius Corner radius dimension.
 * @property typography Typography text style.
 * @property padding Outer content padding dimension.
 * @property gap Inner slot spacing dimension.
 * @property depth Elevation and shadow spec.
 * @property borderWidth Border stroke width dimension.
 * @property finish Rendering finish for the surface fill, or null for the language default.
 * @property language Resolved design language for this style.
 */
internal data class ComposedStyle(
    val surface: Color? = null,
    val content: Color? = null,
    val border: Color? = null,
    val radius: Dp? = null,
    val typography: TextStyle? = null,
    val padding: Dp? = null,
    val gap: Dp? = null,
    val depth: DepthSpec? = null,
    val borderWidth: Dp? = null,
    val finish: SurfaceFinish? = null,
    val language: DesignLanguage = DesignLanguage.Tonal,
)

/**
 * Converts this [ResolvedStyle] to a Compose-ready [ComposedStyle] using preconverted
 * [colors] and the theme [fontRegistry].
 *
 * @param colors Preconverted Compose color locals for semantic color dereference.
 * @param fontRegistry The registry used to resolve custom and catalog font families.
 * @return Mapped composed style.
 */
internal fun ResolvedStyle.toComposedStyle(
    colors: BasisColorLocals,
    fontRegistry: FontFamilyRegistry = FontFamilyRegistry.Default,
): ComposedStyle = ComposedStyle(
    surface = surface?.toColor(),
    content = content?.toColor(),
    border = border?.toColor(),
    radius = radius?.toDp(),
    typography = typography?.toTextStyle(colors, fontRegistry),
    padding = padding?.toDp(),
    gap = gap?.toDp(),
    depth = depth,
    borderWidth = borderWidth?.toDp(),
    finish = finish,
    language = language,
)

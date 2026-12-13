package io.github.alph_a07.basis.theme.resolution.base

import io.github.alph_a07.basis.theme.core.format.coerceToFloat32
import io.github.alph_a07.basis.theme.core.format.toFloat32
import io.github.alph_a07.basis.theme.resolution.constants.MAX_BORDER_CHROMA
import io.github.alph_a07.basis.theme.resolution.constants.MAX_BRAND_CHROMA
import io.github.alph_a07.basis.theme.resolution.constants.MAX_CONTENT_CHROMA
import io.github.alph_a07.basis.theme.resolution.constants.MAX_FOCUS_CHROMA
import io.github.alph_a07.basis.theme.resolution.constants.MAX_ICON_CHROMA
import io.github.alph_a07.basis.theme.resolution.constants.MAX_SELECTION_CHROMA
import io.github.alph_a07.basis.theme.resolution.constants.MAX_SURFACE_CHROMA

/**
 * Synthesizes chromas across ColorTokens role axes from the effective neutral chroma axis.
 *
 * @param effectiveChroma Chroma setting in `[-1.0, 1.0]`.
 * @return Synthesized chroma values for all role axes.
 */
internal fun synthesizeNeutralChroma(effectiveChroma: Float): SynthesizedChroma {
    val t = ((effectiveChroma.coerceToFloat32().toDouble() + 1.0) / 2.0).coerceIn(0.0, 1.0)
    val surface = (MAX_SURFACE_CHROMA.coerceToFloat32().toDouble() * t).toFloat32()
    val content = (MAX_CONTENT_CHROMA.coerceToFloat32().toDouble() * t).toFloat32()
    val icon = (MAX_ICON_CHROMA.coerceToFloat32().toDouble() * t).toFloat32()
    val border = (MAX_BORDER_CHROMA.coerceToFloat32().toDouble() * t).toFloat32()
    val selection = (MAX_SELECTION_CHROMA.coerceToFloat32().toDouble() * t).toFloat32()
    val focus = (MAX_FOCUS_CHROMA.coerceToFloat32().toDouble() * t).toFloat32()
    val brand = (MAX_BRAND_CHROMA.coerceToFloat32().toDouble() * t).toFloat32()

    return SynthesizedChroma(
        surface = surface,
        content = content,
        icon = icon,
        border = border,
        selection = selection,
        focus = focus,
        brand = brand,
    )
}

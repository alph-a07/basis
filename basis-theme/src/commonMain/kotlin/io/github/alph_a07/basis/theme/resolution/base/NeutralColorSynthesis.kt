package io.github.alph_a07.basis.theme.resolution.base

import io.github.alph_a07.basis.theme.core.format.coerceToFloat32
import io.github.alph_a07.basis.theme.core.format.toFloat32
import io.github.alph_a07.basis.theme.intent.NeutralTone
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

/**
 * Effective neutral chroma axis for a [NeutralTone].
 *
 * `Auto` and unspecified tones center the axis; `Pure` drives every synthesized chroma to
 * zero; `Cool` and `Warm` raise chroma moderately so the temperature family stays visible.
 *
 * @param tone Neutral temperature family as specified, or null when unspecified.
 * @return Chroma axis in `[-1.0, 1.0]`.
 */
internal fun neutralToneChromaAxis(tone: NeutralTone?): Float = when (tone) {
    NeutralTone.Cool -> COOL_CHROMA_AXIS
    NeutralTone.Warm -> WARM_CHROMA_AXIS
    NeutralTone.Pure -> PURE_CHROMA_AXIS
    else -> CENTERED_CHROMA_AXIS
}

/**
 * Neutral hue for a [NeutralTone], shifted from [baseHue] toward the tone family.
 *
 * `Warm` rotates toward the warm amber anchor along the shortest circular arc; `Cool` rotates
 * away from it toward cyan; `Pure` and unspecified tones keep the base hue.
 *
 * @param baseHue Neutral hue in degrees before tone shifting.
 * @param tone Neutral temperature family as specified, or null when unspecified.
 * @return Shifted neutral hue in degrees, wrapped into `[0, 360)`.
 */
internal fun neutralToneHue(
    baseHue: Float,
    tone: NeutralTone?,
): Float = when (tone) {
    NeutralTone.Cool -> wrapHue(baseHue - COOL_HUE_SHIFT_DEGREES)
    NeutralTone.Warm -> wrapHue(baseHue + warmHueStep(baseHue))
    else -> wrapHue(baseHue)
}

private fun warmHueStep(baseHue: Float): Float {
    val delta = shortestAngleDelta(baseHue, WARM_HUE_ANCHOR)

    return if (delta >= 0f) WARM_HUE_SHIFT_DEGREES else -WARM_HUE_SHIFT_DEGREES
}

private fun shortestAngleDelta(from: Float, to: Float): Float {
    val diff = (to - from) % DEGREES_FULL_CIRCLE

    return when {
        diff > DEGREES_HALF_CIRCLE -> diff - DEGREES_FULL_CIRCLE
        diff < -DEGREES_HALF_CIRCLE -> diff + DEGREES_FULL_CIRCLE
        else -> diff
    }
}

private fun wrapHue(hue: Float): Float = ((hue % DEGREES_FULL_CIRCLE) + DEGREES_FULL_CIRCLE) % DEGREES_FULL_CIRCLE

/** Chroma axis for the cool neutral family. */
private const val COOL_CHROMA_AXIS: Float = 0.5f

/** Chroma axis for the warm neutral family. */
private const val WARM_CHROMA_AXIS: Float = 0.5f

/** Chroma axis for the pure (achromatic) neutral family. */
private const val PURE_CHROMA_AXIS: Float = -1f

/** Chroma axis for automatic or unspecified neutral tones. */
private const val CENTERED_CHROMA_AXIS: Float = 0f

/** Degrees the cool family rotates away from the warm anchor. */
private const val COOL_HUE_SHIFT_DEGREES: Float = 25f

/** Degrees the warm family rotates toward the warm anchor. */
private const val WARM_HUE_SHIFT_DEGREES: Float = 25f

/** Warm amber anchor hue in degrees (OKLCH). */
private const val WARM_HUE_ANCHOR: Float = 65f

/** Full circle in degrees. */
private const val DEGREES_FULL_CIRCLE: Float = 360f

/** Half circle in degrees. */
private const val DEGREES_HALF_CIRCLE: Float = 180f

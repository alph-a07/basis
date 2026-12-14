package io.github.alph_a07.basis.theme.resolution.derive

import io.github.alph_a07.basis.theme.core.format.coerceToFloat32
import io.github.alph_a07.basis.theme.intent.DensityFeel
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.MotionFeel
import io.github.alph_a07.basis.theme.intent.RadiusFeel
import io.github.alph_a07.basis.theme.intent.TypographyFeel
import io.github.alph_a07.basis.theme.resolution.constants.DerivationConstants
import kotlin.math.pow
import kotlin.math.sqrt

/** Processable multipliers projected from the unified theme profile for the Derive stage. */
internal data class DerivationWeights(
    /** Hue shift in degrees for non-anchor neutrals, borders and surfaces. */
    val neutralHueShiftDegrees: Float,
    /** Max hue drift in degrees allowed for brand derivatives. */
    val brandDerivativeMaxShiftDegrees: Float,
    /** Accent and status chroma multiplier. */
    val accentChromaScale: Float,
    /** Neutral chroma multiplier. */
    val neutralChromaScale: Float,
    /** Surface-to-content lightness delta multiplier. */
    val lightnessDeltaScale: Float,
    /** Border strength multiplier from contrast preference. */
    val borderStrengthScale: Float,
    /** Status chroma multiplier after mood chroma. */
    val statusChromaScale: Float,
    /** Border strength multiplier after mood contrast. */
    val clarityBorderScale: Float,
    /** Spacing Level1-8 multiplier. */
    val spacingScale: Float,
    /** Radius Level1-8 multiplier; None and Full unchanged. */
    val radiusScale: Float,
    /** Depth ladder magnitude multiplier. */
    val depthScale: Float,
    /** Control visual scale; Enforce still guarantees the touch floor. */
    val controlScale: Float,
    /** Avatar scale. */
    val avatarScale: Float,
    /** Icon and dot density coupling. */
    val iconDotScale: Float,
    /** Structure L1-L2 size multiplier. */
    val structureDisplayScale: Float,
    /** Inter-level ratio multiplier. */
    val typeRatioScale: Float,
    /** Content body density coupling. */
    val contentBodyScale: Float,
    /** Structure tracking multiplier. */
    val structureTrackingScale: Float,
    /** Font-weight step bias on Structure, in weight units. */
    val structureWeightBias: Int,
    /** Duration multiplier. */
    val durationScale: Float,
    /** Emphasis and expansion boost. */
    val emphasisBoost: Float,
    /** Passthrough CTA hook for Derive. */
    val ctaEmphasis: Float,
    /** Passthrough focus hook for Derive. */
    val focusEmphasis: Float,
) {
    /** Combined border strength multiplier from mood contrast and influence clarity. */
    val borderScale: Float
        get() = borderStrengthScale * clarityBorderScale

    /** Combined chroma multiplier for status roles. */
    val statusScale: Float
        get() = accentChromaScale * statusChromaScale
}

/**
 * Builds [DerivationWeights] from the discrete [DesignIntent] feels, applying non-linear,
 * context-sensitive curves across all axes. Axes without a feel counterpart stay centered at `0`.
 *
 * @param design Design feels carrying density, radius, typography, and motion axes.
 */
@Suppress("LongMethod")
internal fun calculateDerivationWeights(design: DesignIntent): DerivationWeights {
    val warmth = 0f
    val chroma = 0f
    val contrast = 0f
    val density = design.density.axis
    val roundness = design.radius.axis
    val typographyExpressiveness = design.typography.axis
    val motionEnergy = design.motion.axis
    val playfulness = 0f
    val statusClarity = 0f
    val borderClarity = 0f
    val depthEmphasis = 0f
    val inputHeaviness = 0f
    val avatarBias = 0f
    val ctaEmphasisAxis = 0f
    val focusEmphasisAxis = 0f
    val typographyExpressiveness01 = (typographyExpressiveness + 1f) / 2f
    val densityT = (density + 1f) / 2f
    val roundnessT = (roundness + 1f) / 2f
    val motionT = (motionEnergy + 1f) / 2f

    return DerivationWeights(
        neutralHueShiftDegrees =
            (warmth * DerivationConstants.MAX_NEUTRAL_HUE_SHIFT_DEGREES).coerceToFloat32(),
        brandDerivativeMaxShiftDegrees =
            (warmth * DerivationConstants.MAX_BRAND_HUE_SHIFT_DEGREES).coerceToFloat32(),
        accentChromaScale = calculateAccentChroma(chroma, contrast).coerceToFloat32(),
        neutralChromaScale = (1f + chroma * DerivationConstants.NEUTRAL_CHROMA).coerceToFloat32(),
        lightnessDeltaScale = calculateLightnessDelta(contrast, chroma).coerceToFloat32(),
        borderStrengthScale = (1f + contrast * DerivationConstants.BORDER_CONTRAST).coerceToFloat32(),
        statusChromaScale = (1f + statusClarity * DerivationConstants.CLARITY_GAIN).coerceToFloat32(),
        clarityBorderScale = (1f + borderClarity * DerivationConstants.CLARITY_GAIN).coerceToFloat32(),
        spacingScale =
            lerp(
                DerivationConstants.SPACING_AIRY,
                DerivationConstants.SPACING_COMPACT,
                smoothstep(densityT),
            ).coerceToFloat32(),
        radiusScale = centeredRadiusScale(roundnessT).coerceToFloat32(),
        depthScale =
            calculateDepthScale(
                contrast,
                depthEmphasis,
                playfulness,
            ).coerceToFloat32(),
        controlScale =
            (
                1f + sqrt(inputHeaviness.coerceAtLeast(0f)) * DerivationConstants.CONTROL_INPUT -
                    density * DerivationConstants.CONTROL_DENSITY
                ).coerceToFloat32(),
        avatarScale = (1f + avatarBias * DerivationConstants.AVATAR_BIAS).coerceToFloat32(),
        iconDotScale = (1f - density * DerivationConstants.ICON_DENSITY).coerceToFloat32(),
        structureDisplayScale =
            (1f + typographyExpressiveness * DerivationConstants.DISPLAY_SCALE).coerceToFloat32(),
        typeRatioScale =
            (1f + typographyExpressiveness * DerivationConstants.RATIO_SCALE).coerceToFloat32(),
        contentBodyScale =
            (1f - density * DerivationConstants.BODY_DENSITY).coerceToFloat32(),
        structureTrackingScale =
            (1f - typographyExpressiveness * DerivationConstants.TRACKING_SCALE).coerceToFloat32(),
        structureWeightBias = calculateWeightBias(typographyExpressiveness01),
        durationScale =
            lerp(
                DerivationConstants.DURATION_QUIET,
                DerivationConstants.DURATION_LIVELY,
                smoothstep(motionT),
            ).coerceToFloat32(),
        emphasisBoost = calculateEmphasisBoost(motionEnergy, playfulness).coerceToFloat32(),
        ctaEmphasis = ctaEmphasisAxis.coerceToFloat32(),
        focusEmphasis = focusEmphasisAxis.coerceToFloat32(),
    )
}

private fun calculateAccentChroma(chroma: Float, contrast: Float): Float {
    val pullback =
        1f - contrast.coerceAtLeast(0f) * chroma.coerceAtLeast(0f) * DerivationConstants.ACCENT_CHROMA_PULLBACK
    return (1f + chroma * DerivationConstants.ACCENT_CHROMA) * pullback
}

private fun calculateLightnessDelta(contrast: Float, chroma: Float): Float {
    val deltaGain =
        DerivationConstants.LIGHTNESS_DELTA_BASE +
            DerivationConstants.LIGHTNESS_DELTA_CHROMA * chroma.coerceAtLeast(0f)
    return 1f + contrast * deltaGain * superlinear(contrast)
}

private fun calculateDepthScale(contrast: Float, depthEmphasis: Float, playfulness: Float): Float {
    val emphasisAmp = 1f + contrast.coerceAtLeast(0f) * DerivationConstants.DEPTH_CONTRAST_AMP
    return 1f + contrast * DerivationConstants.DEPTH_CONTRAST +
        depthEmphasis * DerivationConstants.DEPTH_EMPHASIS * emphasisAmp +
        playfulness * DerivationConstants.DEPTH_PLAY
}

private fun calculateEmphasisBoost(motionEnergy: Float, playfulness: Float): Float {
    val linear = motionEnergy * DerivationConstants.EMPHASIS_MOTION + playfulness * DerivationConstants.EMPHASIS_PLAY
    val cross = motionEnergy * playfulness * DerivationConstants.EMPHASIS_CROSS
    return (linear + cross).coerceIn(AXIS_MIN, AXIS_MAX)
}

/** Centered axis for [DensityFeel]: `Compact` is `1`, `Spacious` is `-1`, `Balanced` is `0`. */
internal val DensityFeel.axis: Float
    get() =
        when (this) {
            DensityFeel.Compact -> 1f
            DensityFeel.Balanced -> 0f
            DensityFeel.Spacious -> -1f
        }

/** Centered axis for [RadiusFeel]: `Sharp` is `-1`, `Balanced` is `0`, `Rounded` is `1`. */
internal val RadiusFeel.axis: Float
    get() =
        when (this) {
            RadiusFeel.Sharp -> -1f
            RadiusFeel.Balanced -> 0f
            RadiusFeel.Rounded -> 1f
        }

/** Centered axis for [TypographyFeel]: `Restrained` is `-1`, `Balanced` is `0`, `Editorial` is `1`. */
internal val TypographyFeel.axis: Float
    get() =
        when (this) {
            TypographyFeel.Restrained -> -1f
            TypographyFeel.Balanced -> 0f
            TypographyFeel.Editorial -> 1f
        }

/** Centered axis for [MotionFeel]: `Calm` is `-1`, `Snappy` is `0`, `Spring` is `1`. */
internal val MotionFeel.axis: Float
    get() =
        when (this) {
            MotionFeel.Calm -> -1f
            MotionFeel.Snappy -> 0f
            MotionFeel.Spring -> 1f
        }

private fun calculateWeightBias(exprT: Float): Int = when {
    exprT < DerivationConstants.WEIGHT_THRESHOLD_LOW -> -1
    exprT < DerivationConstants.WEIGHT_THRESHOLD_HIGH -> 0
    else -> 1
}

/**
 * Radius scale centered on `1.0` at the balanced t-value.
 *
 * The sharp and round halves curve independently from their endpoints toward the balanced
 * center, so `Balanced` resolves at exactly the base scale.
 */
private fun centeredRadiusScale(roundnessT: Float): Float {
    val t = roundnessT.coerceIn(0f, 1f)
    val curve = DerivationConstants.RADIUS_CURVE

    return if (t < 0.5f) {
        lerp(DerivationConstants.RADIUS_SHARP, 1f, (t * 2f).pow(curve))
    } else {
        lerp(1f, DerivationConstants.RADIUS_ROUND, ((t - 0.5f) * 2f).pow(curve))
    }
}

/** Smoothstep `3t²−2t³` — ease-in/ease-out at both extremes for perceptual uniformity. */
private fun smoothstep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/** Slight superlinearity at high values: `1 + |x| * 0.15`. Keeps output bounded near 1 for mid inputs. */
private fun superlinear(x: Float): Float = 1f + x.coerceAtLeast(0f) * DerivationConstants.SUPERLINEAR_GAIN

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

/** Lower bound of every weight axis. */
private const val AXIS_MIN: Float = -1f

/** Upper bound of every weight axis. */
private const val AXIS_MAX: Float = 1f

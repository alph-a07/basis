package io.github.alph_a07.basis.theme.resolution.derive

import io.github.alph_a07.basis.theme.core.format.toFloat32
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
    val warmth = 0.0
    val chroma = 0.0
    val contrast = 0.0
    val density = design.density.axis.toDouble()
    val roundness = design.radius.axis.toDouble()
    val typographyExpressiveness = design.typography.axis.toDouble()
    val motionEnergy = design.motion.axis.toDouble()
    val playfulness = 0.0
    val statusClarity = 0.0
    val borderClarity = 0.0
    val depthEmphasis = 0.0
    val inputHeaviness = 0.0
    val avatarBias = 0.0
    val ctaEmphasisAxis = 0.0
    val focusEmphasisAxis = 0.0
    val typographyExpressiveness01 = (typographyExpressiveness + 1.0) / 2.0
    val densityT = (density + 1.0) / 2.0
    val roundnessT = (roundness + 1.0) / 2.0
    val motionT = (motionEnergy + 1.0) / 2.0

    return DerivationWeights(
        neutralHueShiftDegrees =
            (warmth * DerivationConstants.MAX_NEUTRAL_HUE_SHIFT_DEGREES).toFloat32(),
        brandDerivativeMaxShiftDegrees =
            (warmth * DerivationConstants.MAX_BRAND_HUE_SHIFT_DEGREES).toFloat32(),
        accentChromaScale = calculateAccentChroma(chroma, contrast).toFloat32(),
        neutralChromaScale = (1.0 + chroma * DerivationConstants.NEUTRAL_CHROMA).toFloat32(),
        lightnessDeltaScale = calculateLightnessDelta(contrast, chroma).toFloat32(),
        borderStrengthScale = (1.0 + contrast * DerivationConstants.BORDER_CONTRAST).toFloat32(),
        statusChromaScale = (1.0 + statusClarity * DerivationConstants.CLARITY_GAIN).toFloat32(),
        clarityBorderScale = (1.0 + borderClarity * DerivationConstants.CLARITY_GAIN).toFloat32(),
        spacingScale =
            lerp(
                DerivationConstants.SPACING_AIRY,
                DerivationConstants.SPACING_COMPACT,
                smoothstep(densityT),
            ).toFloat32(),
        radiusScale = centeredRadiusScale(roundnessT).toFloat32(),
        depthScale =
            calculateDepthScale(
                contrast,
                depthEmphasis,
                playfulness,
            ).toFloat32(),
        controlScale =
            (
                1.0 + sqrt(inputHeaviness.coerceAtLeast(0.0)) * DerivationConstants.CONTROL_INPUT -
                    density * DerivationConstants.CONTROL_DENSITY
                ).toFloat32(),
        avatarScale = (1.0 + avatarBias * DerivationConstants.AVATAR_BIAS).toFloat32(),
        iconDotScale = (1f - density * DerivationConstants.ICON_DENSITY).toFloat32(),
        structureDisplayScale =
            (1.0 + typographyExpressiveness * DerivationConstants.DISPLAY_SCALE).toFloat32(),
        typeRatioScale =
            (1.0 + typographyExpressiveness * DerivationConstants.RATIO_SCALE).toFloat32(),
        contentBodyScale =
            (1f - density * DerivationConstants.BODY_DENSITY).toFloat32(),
        structureTrackingScale =
            (1f - typographyExpressiveness * DerivationConstants.TRACKING_SCALE).toFloat32(),
        structureWeightBias = calculateWeightBias(typographyExpressiveness01),
        durationScale =
            lerp(
                DerivationConstants.DURATION_QUIET,
                DerivationConstants.DURATION_LIVELY,
                smoothstep(motionT),
            ).toFloat32(),
        emphasisBoost = calculateEmphasisBoost(motionEnergy, playfulness).toFloat32(),
        ctaEmphasis = ctaEmphasisAxis.toFloat32(),
        focusEmphasis = focusEmphasisAxis.toFloat32(),
    )
}

private fun calculateAccentChroma(chroma: Double, contrast: Double): Double {
    val pullback =
        1.0 - contrast.coerceAtLeast(0.0) * chroma.coerceAtLeast(0.0) * DerivationConstants.ACCENT_CHROMA_PULLBACK
    return (1.0 + chroma * DerivationConstants.ACCENT_CHROMA) * pullback
}

private fun calculateLightnessDelta(contrast: Double, chroma: Double): Double {
    val deltaGain =
        DerivationConstants.LIGHTNESS_DELTA_BASE +
            DerivationConstants.LIGHTNESS_DELTA_CHROMA * chroma.coerceAtLeast(0.0)
    return 1.0 + contrast * deltaGain * superlinear(contrast)
}

private fun calculateDepthScale(contrast: Double, depthEmphasis: Double, playfulness: Double): Double {
    val emphasisAmp = 1.0 + contrast.coerceAtLeast(0.0) * DerivationConstants.DEPTH_CONTRAST_AMP
    return 1.0 + contrast * DerivationConstants.DEPTH_CONTRAST +
        depthEmphasis * DerivationConstants.DEPTH_EMPHASIS * emphasisAmp +
        playfulness * DerivationConstants.DEPTH_PLAY
}

private fun calculateEmphasisBoost(motionEnergy: Double, playfulness: Double): Double {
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

private fun calculateWeightBias(exprT: Double): Int = when {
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
private fun centeredRadiusScale(roundnessT: Double): Double {
    val t = roundnessT.coerceIn(0.0, 1.0)
    val curve = DerivationConstants.RADIUS_CURVE

    return if (t < 0.5) {
        lerp(DerivationConstants.RADIUS_SHARP, 1.0, (t * 2.0).pow(curve))
    } else {
        lerp(1.0, DerivationConstants.RADIUS_ROUND, ((t - 0.5) * 2.0).pow(curve))
    }
}

/** Smoothstep `3t²−2t³` — ease-in/ease-out at both extremes for perceptual uniformity. */
private fun smoothstep(t: Double): Double {
    val x = t.coerceIn(0.0, 1.0)
    return x * x * (3.0 - 2.0 * x)
}

/** Slight superlinearity at high values: `1 + |x| * 0.15`. Keeps output bounded near 1 for mid inputs. */
private fun superlinear(x: Double): Double = 1.0 + x.coerceAtLeast(0.0) * DerivationConstants.SUPERLINEAR_GAIN

private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t.coerceIn(0.0, 1.0)

/** Lower bound of every weight axis. */
private const val AXIS_MIN: Double = -1.0

/** Upper bound of every weight axis. */
private const val AXIS_MAX: Double = 1.0

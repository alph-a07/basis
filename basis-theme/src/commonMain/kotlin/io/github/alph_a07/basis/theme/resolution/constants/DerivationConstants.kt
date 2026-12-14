package io.github.alph_a07.basis.theme.resolution.constants

/** Mathematical coefficients and thresholds used in token derivation weights. */
internal object DerivationConstants {
    const val MAX_NEUTRAL_HUE_SHIFT_DEGREES: Double = 25.0
    const val MAX_BRAND_HUE_SHIFT_DEGREES: Double = 6.0
    const val ACCENT_CHROMA: Double = 0.40
    const val ACCENT_CHROMA_PULLBACK: Double = 0.12
    const val NEUTRAL_CHROMA: Double = 0.15
    const val LIGHTNESS_DELTA_BASE: Double = 0.20
    const val LIGHTNESS_DELTA_CHROMA: Double = 0.10
    const val SUPERLINEAR_GAIN: Double = 0.15
    const val BORDER_CONTRAST: Double = 0.20
    const val CLARITY_GAIN: Double = 0.25
    const val SPACING_AIRY: Double = 1.16
    const val SPACING_COMPACT: Double = 0.84
    const val RADIUS_SHARP: Double = 0.50
    const val RADIUS_ROUND: Double = 1.55
    const val RADIUS_CURVE: Double = 0.6
    const val DEPTH_CONTRAST: Double = 0.15
    const val DEPTH_EMPHASIS: Double = 0.25
    const val DEPTH_CONTRAST_AMP: Double = 0.40
    const val DEPTH_PLAY: Double = 0.05
    const val CONTROL_INPUT: Double = 0.08
    const val CONTROL_DENSITY: Double = 0.04
    const val AVATAR_BIAS: Double = 0.12
    const val ICON_DENSITY: Double = 0.03
    const val DISPLAY_SCALE: Double = 0.12
    const val RATIO_SCALE: Double = 0.08
    const val BODY_DENSITY: Double = 0.04
    const val TRACKING_SCALE: Double = 0.15
    const val WEIGHT_THRESHOLD_LOW: Double = 0.30
    const val WEIGHT_THRESHOLD_HIGH: Double = 0.70
    const val DURATION_QUIET: Double = 1.35
    const val DURATION_LIVELY: Double = 0.65
    const val EMPHASIS_MOTION: Double = 0.50
    const val EMPHASIS_PLAY: Double = 0.40
    const val EMPHASIS_CROSS: Double = 0.25
}

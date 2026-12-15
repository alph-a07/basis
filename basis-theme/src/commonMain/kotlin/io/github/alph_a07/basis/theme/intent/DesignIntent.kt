package io.github.alph_a07.basis.theme.intent

import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import kotlinx.serialization.Serializable

/**
 * Design-language intent: how the system should feel, independent of brand identity and locks.
 *
 * Every axis is a discrete orthogonal feel with a centered default, so an unspecified axis
 * resolves identically to its default. Defaults reproduce the neutral resolution: [DensityFeel.Balanced],
 * [RadiusFeel.Balanced], [TypographyFeel.Balanced], [MotionFeel.Snappy], and [TactileFeel.Standard].
 *
 * Surface language may be overridden per component through control component patches;
 * this axis holds the theme-wide default.
 *
 * @property density Spatial density feel.
 * @property radius Corner radius feel; scales radius levels `level1..8` only, leaving the
 * `none` and `full` sentinels fixed.
 * @property typography Typography expressiveness feel.
 * @property motion Motion feel governing duration and spring behavior.
 * @property tactile Tactile feedback feel governing pressed-state response.
 * @property language Optional global design language for surfaces; null selects [DesignLanguage.Tonal]
 * unless a component patch or composable parameter overrides it per occasion.
 */
@Serializable
public data class DesignIntent(
    public val density: DensityFeel = DensityFeel.Balanced,
    public val radius: RadiusFeel = RadiusFeel.Balanced,
    public val typography: TypographyFeel = TypographyFeel.Balanced,
    public val motion: MotionFeel = MotionFeel.Snappy,
    public val tactile: TactileFeel = TactileFeel.Standard,
    public val language: DesignLanguage? = null,
)

/** Spatial density feel for spacing and control sizing. */
@Serializable
public enum class DensityFeel {
    /** Compact spacing and controls. */
    Compact,

    /** Centered default spacing and controls. */
    Balanced,

    /** Generous spacing and controls. */
    Spacious,
}

/** Corner radius feel for the radius ladder. */
@Serializable
public enum class RadiusFeel {
    /** Sharper corners across radius levels `level1..8`. */
    Sharp,

    /** Centered default corners. */
    Balanced,

    /** Rounder corners across radius levels `level1..8`. */
    Rounded,
}

/** Typography expressiveness feel for type scaling and font derivation. */
@Serializable
public enum class TypographyFeel {
    /** Restrained type sizes and neutral font pairing. */
    Restrained,

    /** Centered default type scaling. */
    Balanced,

    /** Display-forward type sizes and expressive font pairing. */
    Editorial,
}

/** Motion feel governing token durations and spring behavior. */
@Serializable
public enum class MotionFeel {
    /** Smooth emphasized easing with longer durations. */
    Calm,

    /** Centered default durations with fast decelerate easing. */
    Snappy,

    /** Spring physics on spatial purposes with shortened durations. */
    Spring,
}

/** Tactile feedback feel governing pressed-state indication. */
@Serializable
public enum class TactileFeel {
    /** Overlay-only indication with no detent. */
    Subtle,

    /** Centered default indication with a light detent. */
    Standard,

    /** Prominent indication with a pronounced detent. */
    Plush,
}

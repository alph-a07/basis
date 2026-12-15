package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.color.Oklch
import kotlinx.serialization.Serializable

/**
 * Surface design language selected theme-wide or per component.
 *
 * Languages are rendering treatments, orthogonal to component variant and state: tonal
 * (the standard rendering), flat (no shadow), neo (hard offset shadows), and glass
 * (see-through surfaces). Absence (null at the intent level) resolves to [Tonal].
 * Languages are plain sealed values, not consumer-implemented renderers:
 * `basis-components` renders each internally. Adding, modifying, or removing a language
 * is one entry here plus one renderer branch. Fill style beyond language (solid vs
 * gradient) is expressed separately by [SurfaceFinish].
 */
@Serializable
public sealed interface DesignLanguage {

    /** Standard tonal rendering with resolved depth shadows. */
    @Serializable
    public data object Tonal : DesignLanguage

    /** Flat rendering: shadows suppressed, border-only separation. */
    @Serializable
    public data object Flat : DesignLanguage

    /**
     * See-through glass surface composited over the ambient backdrop.
     *
     * Contrast is guaranteed only against the declared backdrop range plus the scrim floor.
     * When [fallbackSurface] is `null`, the runtime derives a polarity-appropriate frost tint
     * from the resolved theme surface instead of forcing a single-polarity color.
     *
     * @property alpha Opacity of the glass fill in `0..1`.
     * @property blurRadius Backdrop blur radius in dp, honored where the platform supports it.
     * @property fallbackSurface Optional explicit surface tint in OKLCH, or `null` to adapt
     * automatically to light/dark theme polarity.
     */
    @Serializable
    public data class Glass(
        public val alpha: Float = DEFAULT_ALPHA,
        public val blurRadius: DpValue = DpValue(DEFAULT_BLUR_DP),
        public val fallbackSurface: Oklch? = null,
    ) : DesignLanguage {
        /** Canonical defaults for glass surfaces. */
        public companion object {
            /** Default opacity of a glass fill. */
            public const val DEFAULT_ALPHA: Float = 0.4f

            /** Default backdrop blur radius of a glass fill, in dp. */
            public const val DEFAULT_BLUR_DP: Float = 12f
        }
    }

    /** Neo-brutalist rendering: zero-blur hard offset shadows. */
    @Serializable
    public data object Neo : DesignLanguage
}

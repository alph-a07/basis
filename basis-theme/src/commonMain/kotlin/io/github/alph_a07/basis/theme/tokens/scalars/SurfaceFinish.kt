package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.color.GradientDirection
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.OklchStop
import kotlinx.serialization.Serializable

/**
 * Resolved rendering finish for a component surface.
 *
 * Finishes are rendering instructions carried by resolved styles, selected by the design
 * language in effect and overridable per component. Contrast for see-through finishes is
 * guaranteed only against the declared backdrop range plus the scrim floor.
 */
@Serializable
public sealed interface SurfaceFinish {

    /** Flat opaque fill. */
    @Serializable
    public data object Solid : SurfaceFinish

    /**
     * Gradient fill from explicit stops.
     *
     * @property stops Gradient color stops in order.
     * @property direction Gradient axis direction.
     */
    @Serializable
    public data class Gradient(
        public val stops: List<OklchStop>,
        public val direction: GradientDirection,
    ) : SurfaceFinish

    /**
     * See-through fill composited over an arbitrary backdrop.
     *
     * @property alpha Opacity of the translucent fill in `0..1`.
     * @property blurRadius Backdrop blur radius in dp, honored where the platform supports it.
     * @property fallbackSurface Surface the fill composites over when no backdrop is sampled.
     */
    @Serializable
    public data class Translucent(
        public val alpha: Float,
        public val blurRadius: DpValue,
        public val fallbackSurface: Oklch,
    ) : SurfaceFinish {
        init {
            require(alpha.isFinite() && alpha in 0f..1f) {
                "Translucent.alpha must be in 0..1, was $alpha."
            }
        }
    }
}

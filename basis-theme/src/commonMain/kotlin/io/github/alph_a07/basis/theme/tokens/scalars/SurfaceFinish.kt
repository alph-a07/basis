package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.core.color.GradientDirection
import io.github.alph_a07.basis.theme.core.color.OklchStop
import kotlinx.serialization.Serializable

/**
 * Resolved rendering finish for a component surface.
 *
 * Finishes are rendering instructions carried by resolved styles, selected by the design
 * language in effect and overridable per component. See-through rendering belongs to
 * [DesignLanguage.Glass], not to a finish.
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
}

package io.github.alph_a07.basis.theme.tokens.color

import io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily
import kotlinx.serialization.Serializable

/**
 * Interaction state layer opacities, composited over a component's surface.
 *
 * Every value is an alpha in `0..1`; override application clamps into that range.
 *
 * @property pressed Alpha while pressed.
 * @property hovered Alpha while hovered.
 * @property focused Alpha while focused.
 * @property dragged Alpha while being dragged.
 * @property disabledContent Opacity multiplier for disabled content.
 * @property disabledContainer Opacity of the disabled container wash.
 */
@BasisTokenPathFamily(prefix = "stateAlpha", kind = "state alpha")
@Serializable
public data class StateAlphas(
    public val pressed: Float,
    public val hovered: Float,
    public val focused: Float,
    public val dragged: Float,
    public val disabledContent: Float,
    public val disabledContainer: Float,
)

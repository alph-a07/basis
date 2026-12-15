package io.github.alph_a07.basis.components.surface

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import io.github.alph_a07.basis.components.modifiers.BasisBackdropState
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish

/** Immutable parameter set driving [BasisSurfaceNode] drawing. */
internal data class BasisSurfaceNodeParams(
    val radius: Dp,
    val fillColor: Color,
    val glassSurfaceColor: Color,
    val isDark: Boolean,
    val finish: SurfaceFinish?,
    val depth: DepthSpec?,
    val language: DesignLanguage,
    val borderColor: Color?,
    val borderWidth: Dp?,
    val backdropState: BasisBackdropState? = null,
    val ownBackdropState: BasisBackdropState? = null,
)

/** Applies [BasisSurfaceNode] with [params] to the receiver modifier chain. */
internal fun Modifier.basisSurfaceNode(params: BasisSurfaceNodeParams): Modifier =
    this.then(BasisSurfaceNodeElement(params))

/** Element wrapper for [BasisSurfaceNode] with structural parameter equality. */
private class BasisSurfaceNodeElement(
    private val params: BasisSurfaceNodeParams,
) : ModifierNodeElement<BasisSurfaceNode>() {

    override fun create(): BasisSurfaceNode = BasisSurfaceNode(params)

    override fun update(node: BasisSurfaceNode) {
        node.updateParams(params)

        node.invalidateDraw()
    }

    override fun equals(other: Any?): Boolean = other is BasisSurfaceNodeElement && params == other.params

    override fun hashCode(): Int = params.hashCode()
}

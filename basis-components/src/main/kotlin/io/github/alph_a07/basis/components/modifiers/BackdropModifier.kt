package io.github.alph_a07.basis.components.modifiers

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalGraphicsContext
import io.github.alph_a07.basis.components.annotation.BasisModifierDoc
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage

/**
 * Records the decorated composable's rendered content into [state] so overlaid translucent
 * [DesignLanguage.Glass] surfaces can blur it live without re-drawing the backdrop subtree.
 *
 * @param state Shared backdrop state populated with this element's graphics layer and bounds.
 * @return Configured [Modifier].
 */
@BasisModifierDoc(
    id = "basis-backdrop",
    role = "None",
    minTouchTargetDp = 0,
    touchTargetEnforced = false,
    respectsReducedMotion = true,
    sampleCode =
        "val backdropState = rememberBasisBackdropState()\n" +
            "Box {\n" +
            "    Box(\n" +
            "        modifier = Modifier\n" +
            "            .matchParentSize()\n" +
            "            .basisBackdrop(backdropState)\n" +
            "            .background(BasisTheme.colors.brand.primary),\n" +
            "    )\n" +
            "    CompositionLocalProvider(LocalBasisBackdrop provides backdropState) {\n" +
            "        BasisSurface(language = DesignLanguage.Glass()) {\n" +
            "            BasicText(\"Frosted Card\")\n" +
            "        }\n" +
            "    }\n" +
            "}",
)
public fun Modifier.basisBackdrop(
    state: BasisBackdropState,
): Modifier = basisModifier().then(BackdropElement(state))

private class BackdropElement(
    private val state: BasisBackdropState,
) : ModifierNodeElement<BackdropNode>() {

    override fun create(): BackdropNode = BackdropNode(state)

    override fun update(node: BackdropNode) {
        node.updateState(state)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "basisBackdrop"

        properties["state"] = state
    }

    override fun equals(other: Any?): Boolean = other is BackdropElement && state === other.state

    override fun hashCode(): Int = System.identityHashCode(state)
}

private class BackdropNode(
    private var state: BasisBackdropState,
) : Modifier.Node(), DrawModifierNode, LayoutAwareModifierNode, CompositionLocalConsumerModifierNode {

    private var ownedLayer: GraphicsLayer? = null
    private var graphicsContext: GraphicsContext? = null
    private var currentCoordinates: LayoutCoordinates? = null

    fun updateState(nextState: BasisBackdropState) {
        if (state === nextState) return

        clearStateLinks()
        state = nextState
        state.graphicsLayer = ownedLayer

        state.coordinates = currentCoordinates
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        currentCoordinates = coordinates

        state.coordinates = coordinates
    }

    override fun ContentDrawScope.draw() {
        val layer = ensureLayer()
        state.graphicsLayer = layer

        layer.record {
            this@draw.drawContent()
        }

        drawLayer(layer)
    }

    override fun onDetach() {
        releaseOwnedLayer()

        super.onDetach()
    }

    private fun ensureLayer(): GraphicsLayer {
        ownedLayer?.let { return it }

        val context = currentValueOf(LocalGraphicsContext)
        graphicsContext = context

        return context.createGraphicsLayer().also { ownedLayer = it }
    }

    private fun releaseOwnedLayer() {
        clearStateLinks()
        val layer = ownedLayer ?: return
        graphicsContext?.releaseGraphicsLayer(layer)
        ownedLayer = null

        graphicsContext = null
    }

    private fun clearStateLinks() {
        if (state.graphicsLayer === ownedLayer) {
            state.graphicsLayer = null
        }

        if (state.coordinates === currentCoordinates) {
            state.coordinates = null
        }
    }
}

package io.github.alph_a07.basis.components.modifiers

import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape

/**
 * Shared interaction wiring for Basis interactive modifiers.
 *
 * Composes the focus ring, the caller-provided interaction modifier, and the minimum touch
 * target in one fixed order so click, selection, and toggle share identical affordances.
 * The indication is resolved here: an explicit [shape] builds a shaped Basis indication,
 * otherwise a custom [LocalIndication] from the composition is honored, falling back to the
 * default Basis indication.
 *
 * @param enabled Whether the interaction is active; disabled elements get no focus ring.
 * @param shape Optional [Shape] conforming focus ring and indication to the element bounds.
 * @param interactionModifier Builds the foundation interaction modifier for a resolved
 * [Indication], for example `Modifier.clickable(indication = it, onClick = ...)`.
 * @return The composed interaction modifier chain.
 */
@Composable
internal fun Modifier.basisInteractionCore(
    enabled: Boolean,
    shape: Shape?,
    interactionModifier: (Indication) -> Modifier,
): Modifier {
    val indication: Indication =
        if (shape != null) {
            createBasisIndication(shape = shape)
        } else {
            LocalIndication.current
        }

    val focusRingModifier =
        if (enabled) {
            Modifier.basisFocusRing(shape = shape ?: RectangleShape)
        } else {
            Modifier
        }

    return basisModifier()
        .then(focusRingModifier)
        .then(interactionModifier(indication))
        .basisMinTouchTarget()
}

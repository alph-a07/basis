package io.github.alph_a07.basis.components.modifiers

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import io.github.alph_a07.basis.components.annotation.BasisModifierDoc

/**
 * Configures the element to be selectable with Basis indication, accessibility semantics, and minimum touch target.
 *
 * @param selected Whether the element is currently selected.
 * @param enabled Whether selection interaction is active; when false, interaction is suppressed.
 * @param role Accessibility [Role] describing the element's semantic role.
 * @param interactionSource Optional [MutableInteractionSource] to observe or emit interaction events.
 * @param shape Optional [Shape] to conform visual press indication highlights to.
 * @param onClick Callback invoked when the element is clicked.
 * @return Configured [Modifier].
 */
@BasisModifierDoc(
    id = "basis-selectable",
    role = "RadioButton",
    minTouchTargetDp = 48,
    touchTargetEnforced = true,
    respectsReducedMotion = true,
    sampleCode =
        "Row(\n" +
            "    modifier = Modifier\n" +
            "        .basisSelectable(\n" +
            "            selected = true,\n" +
            "            role = Role.RadioButton,\n" +
            "            onClick = {}\n" +
            "        )\n" +
            "        .basisPadding(all = BasisTheme.spacing.level2)\n" +
            ") {\n" +

            "    BasicText(\"Option Label\")\n" +
            "}",
)
@Composable
public fun Modifier.basisSelectable(
    selected: Boolean,
    enabled: Boolean = true,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape? = null,
    onClick: () -> Unit,
): Modifier =
    basisInteractionCore(enabled = enabled, shape = shape) { indication ->
        Modifier.selectable(
            selected = selected,
            interactionSource = interactionSource,
            indication = indication,
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
    }

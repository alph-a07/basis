package io.github.alph_a07.basis.components.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import io.github.alph_a07.basis.components.theme.font.FontFamilyRegistry
import io.github.alph_a07.basis.components.theme.locals.BasisColorLocals
import io.github.alph_a07.basis.components.theme.locals.BasisComponentLocals
import io.github.alph_a07.basis.components.theme.locals.BasisMotionLocals
import io.github.alph_a07.basis.components.theme.locals.BasisTypographyLocals
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.tokens.color.StateAlphas
import io.github.alph_a07.basis.theme.tokens.scalars.BorderWidthTokens
import io.github.alph_a07.basis.theme.tokens.scalars.DepthTokens
import io.github.alph_a07.basis.theme.tokens.scalars.RadiusTokens
import io.github.alph_a07.basis.theme.tokens.scalars.SizeTokens
import io.github.alph_a07.basis.theme.tokens.scalars.SpacingTokens
import java.util.Objects

/**
 * Resolved theme values held in the composition ambient.
 *
 * Only stable render values are carried: the OKLCH source tree and the resolution report
 * live in the explicit diagnostics local instead, so normal component work never depends
 * on diagnostics. When nested under another `BasisTheme`, an ambient completely replaces
 * any outer ambient for its subtree without merging.
 *
 * @property colors Compose-ready color locals converted at the theme entry boundary.
 * @property typography Compose-ready typography locals with [TextStyle] per type role.
 * @property spacing Spacing ladder, passed through unchanged.
 * @property radius Corner radius ladder, passed through unchanged.
 * @property depth Elevation and shadow ladder, passed through unchanged.
 * @property size Icon, avatar, control, and dot size ladders.
 * @property motion Semantic motion purpose specs.
 * @property components Pre-resolved component styles compiled during resolution.
 * @property constraints Hard constraints controls from [ConstraintsControl], including touch
 * target and contrast floors.
 * @property fontRegistry Registry mapping font references to Compose font families.
 * @property stateAlphas Interaction state layer opacities, passed through unchanged.
 * @property borderWidth Border stroke width ladder, passed through unchanged.
 */
@Immutable
public class BasisThemeAmbient(
    public val colors: BasisColorLocals,
    public val typography: BasisTypographyLocals,
    public val spacing: SpacingTokens,
    public val radius: RadiusTokens,
    public val depth: DepthTokens,
    public val size: SizeTokens,
    public val motion: BasisMotionLocals,
    public val components: BasisComponentLocals,
    public val constraints: ConstraintsControl = ConstraintsControl(),
    public val fontRegistry: FontFamilyRegistry = FontFamilyRegistry.Default,
    public val stateAlphas: StateAlphas,
    public val borderWidth: BorderWidthTokens,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisThemeAmbient &&
            colors == other.colors &&
            typography == other.typography &&
            spacing == other.spacing &&
            radius == other.radius &&
            depth == other.depth &&
            size == other.size &&
            motion == other.motion &&
            components == other.components &&
            constraints == other.constraints &&
            fontRegistry == other.fontRegistry &&
            stateAlphas == other.stateAlphas &&
            borderWidth == other.borderWidth

    override fun hashCode(): Int =
        Objects.hash(
            colors,
            typography,
            spacing,
            radius,
            depth,
            size,
            motion,
            components,
            constraints,
            fontRegistry,
            stateAlphas,
            borderWidth,
        )
}

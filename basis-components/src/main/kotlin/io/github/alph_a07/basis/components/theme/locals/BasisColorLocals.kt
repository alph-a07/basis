package io.github.alph_a07.basis.components.theme.locals

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.alph_a07.basis.theme.tokens.color.BrandColors
import io.github.alph_a07.basis.theme.tokens.color.ColorTokens
import io.github.alph_a07.basis.theme.tokens.color.ContentColors
import io.github.alph_a07.basis.theme.tokens.color.FocusColors
import io.github.alph_a07.basis.theme.tokens.color.IconColors
import io.github.alph_a07.basis.theme.tokens.color.SelectionColors
import io.github.alph_a07.basis.theme.tokens.color.SurfaceColors
import java.util.Objects

/**
 * Compose-ready color tree converted from the OKLCH [ColorTokens] at the `BasisTheme` entry
 * boundary.
 *
 * Mirrors the [ColorTokens] structure exactly so component authors navigate the same mental
 * model regardless of whether they hold the OKLCH source or the Compose values. Gradients are
 * excluded; consumers requiring gradient rendering access them via
 * [io.github.alph_a07.basis.components.theme.BasisTheme.diagnostics].
 *
 * @property surface Surface fills.
 * @property content Text content colors.
 * @property icon Icon tints.
 * @property border Border colors.
 * @property selection Selection state colors.
 * @property focus Focus affordance colors.
 * @property positive Positive status colors.
 * @property negative Negative status colors.
 * @property caution Caution status colors.
 * @property info Informational status colors.
 * @property brand Brand anchor colors retained for diagnostics and categorical use.
 * @property scrim Modal scrim overlay color.
 */
@Immutable
public class BasisColorLocals(
    public val surface: BasisSurfaceColors,
    public val content: BasisContentColors,
    public val icon: BasisIconColors,
    public val border: BasisBorderColors,
    public val selection: BasisSelectionColors,
    public val focus: BasisFocusColors,
    public val positive: BasisStatusColors,
    public val negative: BasisStatusColors,
    public val caution: BasisStatusColors,
    public val info: BasisStatusColors,
    public val brand: BasisBrandColors,
    public val scrim: Color,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisColorLocals &&
            surface == other.surface &&
            content == other.content &&
            icon == other.icon &&
            border == other.border &&
            selection == other.selection &&
            focus == other.focus &&
            positive == other.positive &&
            negative == other.negative &&
            caution == other.caution &&
            info == other.info &&
            brand == other.brand &&
            scrim == other.scrim

    override fun hashCode(): Int =
        Objects.hash(surface, content, icon, border, selection, focus, positive, negative, caution, info, brand, scrim)
}

/**
 * Compose [Color] counterpart of [SurfaceColors].
 *
 * @property default Primary background.
 * @property elevated Raised background above [default].
 * @property recessed Sunken background below [default].
 * @property inverse High-inversion surface pairing with `content.inverse`.
 */
@Immutable
public class BasisSurfaceColors(
    public val default: Color,
    public val elevated: Color,
    public val recessed: Color,
    public val inverse: Color,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisSurfaceColors &&
            default == other.default &&
            elevated == other.elevated &&
            recessed == other.recessed &&
            inverse == other.inverse

    override fun hashCode(): Int = Objects.hash(default, elevated, recessed, inverse)
}

/**
 * Compose [Color] counterpart of [ContentColors].
 *
 * @property default Primary text on surfaces.
 * @property muted Secondary text on surfaces.
 * @property inverse Text on [BasisSurfaceColors.inverse].
 */
@Immutable
public class BasisContentColors(
    public val default: Color,
    public val muted: Color,
    public val inverse: Color,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisContentColors &&
            default == other.default &&
            muted == other.muted &&
            inverse == other.inverse

    override fun hashCode(): Int = Objects.hash(default, muted, inverse)
}

/**
 * Compose [Color] counterpart of [IconColors].
 *
 * @property default Primary icon tint.
 * @property muted Secondary icon tint.
 * @property inverse Icon tint on [BasisSurfaceColors.inverse].
 */
@Immutable
public class BasisIconColors(
    public val default: Color,
    public val muted: Color,
    public val inverse: Color,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisIconColors &&
            default == other.default &&
            muted == other.muted &&
            inverse == other.inverse

    override fun hashCode(): Int = Objects.hash(default, muted, inverse)
}

/**
 * Compose [Color] counterpart of [io.github.alph_a07.basis.theme.tokens.color.BorderColors].
 *
 * @property default Standard border.
 * @property muted Subtle border.
 * @property strong Emphasized border.
 * @property inverse Border on [BasisSurfaceColors.inverse].
 */
@Immutable
public class BasisBorderColors(
    public val default: Color,
    public val muted: Color,
    public val strong: Color,
    public val inverse: Color,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisBorderColors &&
            default == other.default &&
            muted == other.muted &&
            strong == other.strong &&
            inverse == other.inverse

    override fun hashCode(): Int = Objects.hash(default, muted, strong, inverse)
}

/**
 * Compose [Color] counterpart of [SelectionColors].
 *
 * @property surface Selected background.
 * @property content Content on the selected background.
 * @property border Border of the selected region.
 */
@Immutable
public class BasisSelectionColors(
    public val surface: Color,
    public val content: Color,
    public val border: Color,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisSelectionColors &&
            surface == other.surface &&
            content == other.content &&
            border == other.border

    override fun hashCode(): Int = Objects.hash(surface, content, border)
}

/**
 * Compose [Color] counterpart of [FocusColors].
 *
 * @property ring Focus ring detectable on `surface.default`.
 */
@Immutable
public class BasisFocusColors(
    public val ring: Color,
) {
    override fun equals(other: Any?): Boolean = other is BasisFocusColors && ring == other.ring

    override fun hashCode(): Int = Objects.hash(ring)
}

/**
 * Compose [Color] counterpart of
 * [io.github.alph_a07.basis.theme.tokens.color.StatusColors].
 *
 * @property surface Status background.
 * @property content Status text meeting contrast on [surface].
 * @property border Status border.
 * @property icon Status icon tint.
 */
@Immutable
public class BasisStatusColors(
    public val surface: Color,
    public val content: Color,
    public val border: Color,
    public val icon: Color,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisStatusColors &&
            surface == other.surface &&
            content == other.content &&
            border == other.border &&
            icon == other.icon

    override fun hashCode(): Int = Objects.hash(surface, content, border, icon)
}

/**
 * Compose [Color] counterpart of [BrandColors].
 *
 * @property primary Identity brand anchor.
 * @property secondary First supporting anchor, null when unspecified.
 * @property tertiary Second supporting anchor, null when unspecified.
 * @property quaternary Third supporting anchor, null when unspecified.
 */
@Immutable
public class BasisBrandColors(
    public val primary: Color,
    public val secondary: Color?,
    public val tertiary: Color?,
    public val quaternary: Color?,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisBrandColors &&
            primary == other.primary &&
            secondary == other.secondary &&
            tertiary == other.tertiary &&
            quaternary == other.quaternary

    override fun hashCode(): Int = Objects.hash(primary, secondary, tertiary, quaternary)
}

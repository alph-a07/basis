package io.github.alph_a07.basis.theme.intent

import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import kotlinx.serialization.Serializable

/**
 * Brand-defining inputs: who the product is, independent of feel, influences, or floors.
 *
 * All fields are optional. [presence] is meaningful only when a brand color anchors it, and
 * [supportingColors] act as secondary brand anchors.
 *
 * @property brandColor Primary brand color, in any supported intake color space.
 * @property supportingColors Secondary brand anchors; at most 3 slots are honored.
 * @property presence How evident the brand color should be in semantic roles. `null` equivalents
 * to [BrandPresence.Balanced].
 * @property typography Brand typeface intent, as candidates, role pins, or both.
 * @property neutralTone Temperature family for synthesized neutrals. `null` equivalents to
 * [NeutralTone.Auto].
 * @property deriveColors When `true` (default), colors are synthesized from brand, identity, and
 * design signals. When `false`, a fully achromatic base (chroma = 0.0) is used for a neutral,
 * color-agnostic base.
 */
@Serializable
public data class IdentityIntent(
    public val brandColor: ColorSpec? = null,
    public val supportingColors: SupportingColors? = null,
    public val presence: BrandPresence? = null,
    public val typography: TypographyIdentity? = null,
    public val neutralTone: NeutralTone? = null,
    public val deriveColors: Boolean = true,
)

/**
 * Bounded secondary brand anchors.
 *
 * Each slot is optional and independent; an omitted slot stays unanchored.
 *
 * @property secondary Secondary brand anchor, in any supported intake color space.
 * @property tertiary Tertiary brand anchor, in any supported intake color space.
 * @property quaternary Quaternary brand anchor, in any supported intake color space.
 */
@Serializable
public data class SupportingColors(
    public val secondary: ColorSpec? = null,
    public val tertiary: ColorSpec? = null,
    public val quaternary: ColorSpec? = null,
)

/** How evident brand color is in semantic roles; a branding decision, not a mood or energy setting. */
@Serializable
public enum class BrandPresence {
    /** Brand color reaches selection, focus, and gradients only. */
    Subtle,

    /** Subtle surfaces plus a brand-filled primary call to action. */
    Balanced,

    /** [Balanced] plus elevated tint and stronger borders. */
    Strong,

    /** [Balanced] plus a mild tint on the default surface as well. */
    Dominant,
}

/** Temperature family for synthesized neutral colors. */
@Serializable
public enum class NeutralTone {
    /** Neutral hue follows the brand anchor when one is present. */
    Auto,

    /** Cooler neutral hue family. */
    Cool,

    /** Achromatic neutral hue family with minimal chroma. */
    Pure,

    /** Warmer neutral hue family. */
    Warm,
}

/**
 * A flexible identity intend for brand typography.
 * Provides fields to express both a ranked list of candidate families and explicit pins for each type ladder.
 *
 * @property candidates Ordered candidate families, strongest first.
 * @property structure Family pinned to the structure (heading) ladder.
 * @property content Family pinned to the content (body) ladder.
 * @property metadata Family pinned to the metadata (caption and label) ladder.
 * @property tabularMetadata When `true`, the metadata ladder prefers tabular figures for data columns.
 */
@Serializable
public data class TypographyIdentity(
    public val candidates: List<FontFamilyRef> = emptyList(),
    public val structure: FontFamilyRef? = null,
    public val content: FontFamilyRef? = null,
    public val metadata: FontFamilyRef? = null,
    public val tabularMetadata: Boolean = false,
)

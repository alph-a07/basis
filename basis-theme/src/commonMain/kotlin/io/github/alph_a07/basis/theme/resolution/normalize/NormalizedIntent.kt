package io.github.alph_a07.basis.theme.resolution.normalize

import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.intent.BrandPresence
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.NeutralTone
import io.github.alph_a07.basis.theme.intent.TypographyIdentity
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef

/**
 * Intent after validation and unit conversion, shared by every generated theme mode.
 *
 * @property brandColor Brand anchor after conversion and gamut mapping, null when unspecified.
 * @property supportingColors Supporting anchors after conversion, in slot order.
 * @property presence Presence as specified, meaningful only when [brandColor] is present.
 * @property typography Brand type intent with deduplicated candidates.
 * @property design Design feels as specified, defaulted when the axis is absent.
 * @property designSpecified Whether the consumer supplied a design axis at all.
 * @property neutralTone Neutral temperature family as specified.
 * @property control Handoff controls as specified.
 * @property deriveColors Whether to derive colors from brand, identity, and design signals.
 * @property entries Diagnostics recorded while normalizing.
 */
internal data class NormalizedIntent(
    val brandColor: Oklch?,
    val supportingColors: List<Oklch>,
    val presence: BrandPresence?,
    val typography: TypographyIdentity,
    val design: DesignIntent,
    val designSpecified: Boolean,
    val neutralTone: NeutralTone?,
    val control: ControlIntent?,
    val deriveColors: Boolean,
    val entries: List<ReportEntry>,
) {
    /** Whether any brand or design intent signal is explicitly specified. */
    val isSpecified: Boolean
        get() = designSpecified || brandColor != null

    /** Every catalog or custom family the consumer asked for, pins first. */
    val requestedFonts: List<FontFamilyRef>
        get() =
            listOfNotNull(typography.structure, typography.content, typography.metadata) +
                typography.candidates
}

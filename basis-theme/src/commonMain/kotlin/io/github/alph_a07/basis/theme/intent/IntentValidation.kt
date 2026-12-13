package io.github.alph_a07.basis.theme.intent

import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef

/** Whether a color spec carries enough signal to be converted during normalization. */
internal fun ColorSpec.isWellFormed(): Boolean = when (this) {
    is ColorSpec.Hex -> {
        value.matches(HEX_PATTERN)
    }

    is ColorSpec.Argb -> {
        true
    }

    is ColorSpec.Hsl -> {
        h.isFinite() && s.isFinite() && l.isFinite() && a.isFinite()
    }

    is Oklch -> {
        true
    }
}

/** Candidates in order, deduplicated and with role pins removed; pins win over duplicates. */
internal fun TypographyIdentity.dedupedCandidates(): List<FontFamilyRef> {
    val pins = setOfNotNull(structure, content, metadata)

    return candidates.distinct().filterNot { it in pins }
}

/** Whether presence was specified without a brand color to amplify. */
internal fun IdentityIntent.hasPresenceWithoutBrand(): Boolean =
    presence != null && brandColor == null

private val HEX_PATTERN = Regex("^#?([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")

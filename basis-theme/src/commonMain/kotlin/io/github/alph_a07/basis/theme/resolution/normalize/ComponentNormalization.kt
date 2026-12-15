package io.github.alph_a07.basis.theme.resolution.normalize

import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage

internal fun ComponentOverrides.sanitized(entries: MutableList<ReportEntry>): ComponentOverrides = ComponentOverrides(
    rules =
        rules.mapIndexedNotNull { index, rule ->
            sanitizeRule(rule, index, entries)
        },
)

private fun sanitizeRule(
    rule: ComponentRule,
    index: Int,
    entries: MutableList<ReportEntry>,
): ComponentRule? {
    val variantPath = "$COMPONENTS_PATH.rules[$index].variant"
    val variant = rule.variant
    val normalized = variant?.name?.trim()?.lowercase()

    if (variant != null && normalized.isNullOrEmpty()) {
        entries += rejectedEntry(variantPath, "Blank variant selector drops the rule.", variant.name)

        return null
    }

    var sanitized = rule

    if (variant != null && normalized != variant.name) {
        entries +=
            ReportEntry(
                path = variantPath,
                stage = ResolutionStage.Normalize,
                status = ReportStatus.Modulated,
                message = "Variant selector normalized to lowercase.",
                requested = variant.name,
                enforced = normalized,
            )
        sanitized = sanitized.copy(variant = VariantId(normalized.orEmpty()))
    }

    val language =
        sanitizeGlass(sanitized.patch.language, "$COMPONENTS_PATH.rules[$index].patch.language.alpha", entries)
    if (language != sanitized.patch.language) {
        sanitized = sanitized.copy(patch = sanitized.patch.copy(language = language))
    }

    return sanitized
}

/** Clamps a glass language alpha into `0..1`, reporting the correction. */
private fun sanitizeGlass(
    language: DesignLanguage?,
    path: String,
    entries: MutableList<ReportEntry>,
): DesignLanguage? {
    val glass = language as? DesignLanguage.Glass ?: return language
    if (glass.alpha.isFinite() && glass.alpha in 0f..1f) {
        return language
    }

    val clamped = if (glass.alpha.isFinite()) glass.alpha.coerceIn(0f, 1f) else 0f
    entries +=
        ReportEntry(
            path = path,
            stage = ResolutionStage.Normalize,
            status = ReportStatus.Modulated,
            message = "Glass alpha clamped into [0, 1] during normalization.",
            requested = formatDeterministic(glass.alpha),
            enforced = formatDeterministic(clamped),
        )

    return glass.copy(alpha = clamped)
}

/** Report path root of the components control. */
private const val COMPONENTS_PATH: String = "control.components"

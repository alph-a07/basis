package io.github.alph_a07.basis.theme.resolution.normalize

import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage

internal fun ComponentOverrides.sanitized(entries: MutableList<ReportEntry>): ComponentOverrides = ComponentOverrides(
    rules =
        rules.mapIndexedNotNull { index, rule ->
            val variant = rule.variant
            if (variant == null) {
                rule
            } else {
                sanitizeVariant(rule, variant, index, entries)
            }
        },
)

private fun sanitizeVariant(
    rule: ComponentRule,
    variant: VariantId,
    index: Int,
    entries: MutableList<ReportEntry>,
): ComponentRule? {
    val path = "$COMPONENTS_PATH.rules[$index].variant"
    val normalized = variant.name.trim().lowercase()

    return when {
        normalized.isEmpty() -> {
            entries += rejectedEntry(path, "Blank variant selector drops the rule.", variant.name)

            null
        }

        normalized != variant.name -> {
            entries +=
                ReportEntry(
                    path = path,
                    stage = ResolutionStage.Normalize,
                    status = ReportStatus.Modulated,
                    message = "Variant selector normalized to lowercase.",
                    requested = variant.name,
                    enforced = normalized,
                )

            rule.copy(variant = VariantId(normalized))
        }

        else -> rule
    }
}

/** Report path root of the components control. */
private const val COMPONENTS_PATH: String = "control.components"

package io.github.alph_a07.basis.theme.resolution.normalize

import io.github.alph_a07.basis.theme.intent.controls.FontControl
import io.github.alph_a07.basis.theme.intent.controls.FontFeatureSpec
import io.github.alph_a07.basis.theme.intent.controls.WeightClamp
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage

internal fun FontControl.sanitized(entries: MutableList<ReportEntry>): FontControl = copy(
    weightClamps = weightClamps.mapValues { (path, clamp) -> clamp.sanitizedClamp(path.path, entries) },
    features = features.mapValues { (path, spec) -> spec.sanitizedFeatures(path.path, entries) },
)

private fun WeightClamp.sanitizedClamp(
    tokenPath: String,
    entries: MutableList<ReportEntry>,
): WeightClamp {
    val lower = min
    val upper = max
    if (lower == null || upper == null || lower.weight <= upper.weight) {
        return this
    }

    entries +=
        ReportEntry(
            path = "$FONTS_PATH.weightClamps.$tokenPath",
            stage = ResolutionStage.Normalize,
            status = ReportStatus.OverriddenByConstraint,
            message = "Inverted weight bounds were swapped.",
            requested = lower.weight.toString(),
            enforced = upper.weight.toString(),
        )

    return copy(min = upper, max = lower)
}

private fun FontFeatureSpec.sanitizedFeatures(
    tokenPath: String,
    entries: MutableList<ReportEntry>,
): FontFeatureSpec {
    val kept = features.filterNot { it.isBlank() }
    if (kept.size == features.size) {
        return this
    }

    entries +=
        ReportEntry(
            path = "$FONTS_PATH.features.$tokenPath",
            stage = ResolutionStage.Normalize,
            status = ReportStatus.Modulated,
            message = "Blank font feature tags were filtered out.",
            requested = features.toString(),
            enforced = kept.toSet().toString(),
        )

    return copy(features = kept.toSet())
}

/** Report path root of the fonts control. */
private const val FONTS_PATH: String = "control.fonts"

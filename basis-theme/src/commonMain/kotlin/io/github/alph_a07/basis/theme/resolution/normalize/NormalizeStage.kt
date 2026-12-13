package io.github.alph_a07.basis.theme.resolution.normalize

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.IntentMigrator
import io.github.alph_a07.basis.theme.resolution.ResolutionContext
import io.github.alph_a07.basis.theme.resolution.constants.BaseTables
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage

/** Normalization stage validating and converting raw consumer intent into an initial context. */
internal object NormalizeStage {
    /**
     * Validates and converts [intent] into an initialized [ResolutionContext].
     *
     * @param intent Raw consumer intent.
     * @param environment Host environment supplied alongside the intent.
     * @return Initialized resolution context holding normalized intent and target modes.
     */
    fun process(
        intent: BasisIntent,
        environment: BasisEnvironment,
    ): ResolutionContext {
        val migrated = IntentMigrator.migrate(intent)
        val (sanitizedEnvironment, environmentEntries) = sanitizeEnvironment(environment)
        val normalizedCore = normalizeIntent(migrated.intent, sanitizedEnvironment)
        val normalized =
            normalizedCore.copy(entries = migrated.entries + environmentEntries + normalizedCore.entries)
        val baseTables = BaseTables.get()
        val targets = normalized.control?.mode?.targets ?: setOf(ThemeMode.Light, ThemeMode.Dark)
        val modes = targets.toList()

        return ResolutionContext(
            intent = migrated.intent,
            environment = sanitizedEnvironment,
            normalized = normalized,
            modes = modes,
            baseTables = baseTables,
        )
    }

/** Returns the environment with an honored font scale, plus diagnostics for any correction. */
    private fun sanitizeEnvironment(environment: BasisEnvironment): Pair<BasisEnvironment, List<ReportEntry>> {
        val scale = environment.fontScale
        if (scale.isFinite() && scale > 0f) {
            return environment to emptyList()
        }

        val entry =
            ReportEntry(
                path = FONT_SCALE_PATH,
                stage = ResolutionStage.Normalize,
                status = ReportStatus.Modulated,
                message = "Non-positive or non-finite font scale falls back to 1.0.",
                requested = formatDeterministic(scale),
                enforced = formatDeterministic(1f),
            )

        return environment.copy(fontScale = 1f) to listOf(entry)
    }

/** Report path of the environment font scale. */
    private const val FONT_SCALE_PATH: String = "environment.fontScale"
}

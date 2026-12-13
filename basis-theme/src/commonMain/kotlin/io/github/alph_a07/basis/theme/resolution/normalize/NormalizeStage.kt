package io.github.alph_a07.basis.theme.resolution.normalize

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.IntentMigrator
import io.github.alph_a07.basis.theme.resolution.ResolutionContext
import io.github.alph_a07.basis.theme.resolution.constants.BaseTables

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
        val normalizedCore = normalizeIntent(migrated.intent, environment)
        val normalized = normalizedCore.copy(entries = migrated.entries + normalizedCore.entries)
        val baseTables = BaseTables.get()
        val targets = normalized.control?.mode?.targets ?: setOf(ThemeMode.Light, ThemeMode.Dark)
        val modes = targets.toList()

        return ResolutionContext(
            intent = migrated.intent,
            environment = environment,
            normalized = normalized,
            modes = modes,
            baseTables = baseTables,
        )
    }
}

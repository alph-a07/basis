package io.github.alph_a07.basis.theme.intent

import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage

/**
 * Outcome of migrating a [BasisIntent] to [CURRENT_SCHEMA_VERSION].
 *
 * [Migrated] carries the intent at the current schema version. [UnsupportedVersion] is the typed
 * error for a schema version this build cannot migrate from (an unknown future version, or a
 * pre-release draft version with no registered step); it carries a fallback empty intent so
 * resolution can proceed while reporting the rejection.
 *
 * @property intent Intent at the current schema version, or the fallback when unsupported.
 * @property entries Diagnostics recorded while migrating.
 */
public sealed interface IntentMigrationOutcome {

    /** Intent at the current schema version after migration. */
    public val intent: BasisIntent

    /** Diagnostics recorded while migrating. */
    public val entries: List<ReportEntry>

    /**
     * Successful migration to the current schema version.
     *
     * @property intent Migrated intent; identical to the input when it was already current.
     * @property entries Diagnostics recorded while migrating; empty for current-version input.
     */
    public data class Migrated(
        override val intent: BasisIntent,
        override val entries: List<ReportEntry> = emptyList(),
    ) : IntentMigrationOutcome

    /**
     * Typed error: the input schema version cannot be migrated by this build.
     *
     * @property intent Fallback empty intent at the current schema version.
     * @property entries Rejection diagnostic carrying the found and supported versions.
     * @property foundVersion Schema version declared by the input intent.
     * @property supportedVersion Schema version this build migrates to.
     */
    public data class UnsupportedVersion(
        override val intent: BasisIntent,
        override val entries: List<ReportEntry>,
        public val foundVersion: Int,
        public val supportedVersion: Int,
    ) : IntentMigrationOutcome
}

/**
 * Migrates serialized [BasisIntent] values to [CURRENT_SCHEMA_VERSION] before resolution.
 *
 * Pre-release schema iterations carry no legacy shims: versions below the current one migrate
 * only through registered per-version steps, and a missing step falls back to the empty intent
 * with a rejection entry. Versions above the current one are unknown to this build and always
 * fall back the same way. Intents already at the current version pass through unchanged with
 * no diagnostics. The reserved `engineVersion` field is ignored.
 */
public object IntentMigrator {

    /**
     * Migrates [intent] to the current schema version.
     *
     * @param intent Intent as decoded from storage or supplied by the consumer.
     * @return The migration outcome; unsupported versions carry a fallback intent and a
     * rejection entry instead of throwing.
     */
    public fun migrate(intent: BasisIntent): IntentMigrationOutcome =
        if (intent.schemaVersion > CURRENT_SCHEMA_VERSION) {
            unsupported(intent.schemaVersion)
        } else {
            migrateSteps(intent)
        }

    private fun migrateSteps(intent: BasisIntent): IntentMigrationOutcome {
        var current = intent
        val entries = mutableListOf<ReportEntry>()

        while (current.schemaVersion < CURRENT_SCHEMA_VERSION) {
            val step = MIGRATION_STEPS[current.schemaVersion] ?: return unsupported(intent.schemaVersion, entries)
            val fromVersion = current.schemaVersion
            current = step(current)

            entries +=
                ReportEntry(
                    path = SCHEMA_VERSION_PATH,
                    stage = ResolutionStage.Normalize,
                    status = ReportStatus.Modulated,
                    message = "Intent migrated from schemaVersion=$fromVersion to $CURRENT_SCHEMA_VERSION.",
                    requested = fromVersion.toString(),
                    enforced = CURRENT_SCHEMA_VERSION.toString(),
                )
        }

        return IntentMigrationOutcome.Migrated(intent = current, entries = entries)
    }

    private fun unsupported(
        foundVersion: Int,
        priorEntries: List<ReportEntry> = emptyList(),
    ): IntentMigrationOutcome.UnsupportedVersion {
        val entry =
            ReportEntry(
                path = SCHEMA_VERSION_PATH,
                stage = ResolutionStage.Normalize,
                status = ReportStatus.Rejected,
                message =
                    "Unknown schemaVersion $foundVersion; this build supports version " +
                        "$CURRENT_SCHEMA_VERSION. Falling back to the empty intent.",
                requested = foundVersion.toString(),
                enforced = CURRENT_SCHEMA_VERSION.toString(),
            )

        return IntentMigrationOutcome.UnsupportedVersion(
            intent = BasisIntent(),
            entries = priorEntries + entry,
            foundVersion = foundVersion,
            supportedVersion = CURRENT_SCHEMA_VERSION,
        )
    }
}

/** Per-version migration steps, keyed by the version migrated from. Empty until a second version ships. */
private val MIGRATION_STEPS: Map<Int, (BasisIntent) -> BasisIntent> = emptyMap()

/** Report path of the schema version input. */
private const val SCHEMA_VERSION_PATH: String = "schemaVersion"

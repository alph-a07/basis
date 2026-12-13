package io.github.alph_a07.basis.theme.intent

import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.resolve
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

/** Per-version fixtures for [IntentMigrator]: one stored shape per schema version. */
internal class IntentMigratorTest {

    @Test
    fun currentVersionPassesThroughUnchanged() {
        val intent =
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )

        val outcome = IntentMigrator.migrate(intent)

        assertIs<IntentMigrationOutcome.Migrated>(outcome)
        assertEquals(intent, outcome.intent)
        assertEquals(emptyList(), outcome.entries)
    }

    @Test
    fun storedIntentWithoutSchemaVersionDecodesAsCurrent() {
        val hexType = "io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex"
        val stored = """{"identity":{"brandColor":{"type":"$hexType","value":"#6750A4"}}}"""

        val decoded = Json.decodeFromString(BasisIntent.serializer(), stored)
        val outcome = IntentMigrator.migrate(decoded)

        assertIs<IntentMigrationOutcome.Migrated>(outcome)
        assertEquals(CURRENT_SCHEMA_VERSION, outcome.intent.schemaVersion)
        assertEquals(ColorSpec.Hex("#6750A4"), outcome.intent.identity?.brandColor)
    }

    @Test
    fun futureVersionFallsBackWithTypedErrorAndReportEntry() {
        val intent =
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                schemaVersion = CURRENT_SCHEMA_VERSION + 1,
            )

        val outcome = IntentMigrator.migrate(intent)

        val unsupported = assertIs<IntentMigrationOutcome.UnsupportedVersion>(outcome)
        assertEquals(CURRENT_SCHEMA_VERSION + 1, unsupported.foundVersion)
        assertEquals(CURRENT_SCHEMA_VERSION, unsupported.supportedVersion)
        assertEquals(BasisIntent(), unsupported.intent)

        val entry = unsupported.entries.single { it.path == "schemaVersion" }
        assertEquals(ReportStatus.Rejected, entry.status)
        assertEquals((CURRENT_SCHEMA_VERSION + 1).toString(), entry.requested)
        assertEquals(CURRENT_SCHEMA_VERSION.toString(), entry.enforced)
    }

    @Test
    fun preReleaseDraftVersionWithoutStepFallsBack() {
        val outcome = IntentMigrator.migrate(BasisIntent(schemaVersion = 0))

        val unsupported = assertIs<IntentMigrationOutcome.UnsupportedVersion>(outcome)
        assertEquals(0, unsupported.foundVersion)
        assertEquals(BasisIntent(), unsupported.intent)
        assertTrue(unsupported.entries.any { it.status == ReportStatus.Rejected })
    }

    @Test
    fun reservedEngineVersionIsIgnored() {
        val intent = BasisIntent(schemaVersion = CURRENT_SCHEMA_VERSION, engineVersion = 99)

        val outcome = IntentMigrator.migrate(intent)

        assertIs<IntentMigrationOutcome.Migrated>(outcome)
        assertEquals(intent, outcome.intent)
        assertEquals(emptyList(), outcome.entries)
    }

    @Test
    fun resolveFallsBackForUnknownFutureVersion() {
        val future =
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#FF0000")),
                schemaVersion = CURRENT_SCHEMA_VERSION + 1,
            )

        val pair = resolve(future)
        val fallback = resolve(BasisIntent())

        assertEquals(fallback.light?.color?.surface?.default, pair.light?.color?.surface?.default)

        val entry = pair.report.entries.first { it.path == "schemaVersion" }

        assertEquals(ReportStatus.Rejected, entry.status)
    }
}

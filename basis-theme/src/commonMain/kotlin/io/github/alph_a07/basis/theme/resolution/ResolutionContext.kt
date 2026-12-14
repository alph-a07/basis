package io.github.alph_a07.basis.theme.resolution

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.resolution.constants.BaseSchema
import io.github.alph_a07.basis.theme.resolution.derive.DerivationWeights
import io.github.alph_a07.basis.theme.resolution.fonts.ResolvedFonts
import io.github.alph_a07.basis.theme.resolution.identity.BrandTints
import io.github.alph_a07.basis.theme.resolution.normalize.NormalizedIntent
import io.github.alph_a07.basis.theme.resolution.report.FontAssignmentReport
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.TokenOrigin
import io.github.alph_a07.basis.theme.tokens.color.BrandColors

/**
 * Single context holding inputs, stage processing state, per-mode drafts, and diagnostics.
 *
 * @property intent Unvalidated consumer intent.
 * @property environment Host environment supplied alongside the intent.
 * @property normalized Validated and converted intent.
 * @property modes Target theme modes to generate.
 * @property baseTables Versioned base tables.
 * @property lockedPathsByMode Dotted token paths locked by Control, scoped per mode so a
 * Light-only lock never leaks into Dark (or the reverse).
 */
internal class ResolutionContext(
    val intent: BasisIntent,
    val environment: BasisEnvironment,
    val normalized: NormalizedIntent,
    val modes: List<ThemeMode>,
    val baseTables: BaseSchema,
) {
    /** Mutable per-mode lock sets, filled by the control stage as overrides are applied. */
    val lockedPathsByMode: MutableMap<ThemeMode, MutableSet<String>> = mutableMapOf()

    /** Returns the (creating if absent) lock set for [mode]. */
    fun lockedPathsFor(mode: ThemeMode): MutableSet<String> = lockedPathsByMode.getOrPut(mode) { mutableSetOf() }

    /** Multipliers and weight scaling factors derived from the normalized design feels. */
    var weights: DerivationWeights? = null

    /** Resolved typography font families for all ladders. */
    var fonts: ResolvedFonts? = null

    /** Brand color anchors resolved by IdentityStage. */
    var brand: BrandColors? = null

    /** Mode-specific brand tint strengths resolved by IdentityStage. */
    var brandTints: Map<ThemeMode, BrandTints> = emptyMap()

    /** Per-mode draft token trees under construction. */
    val drafts: MutableMap<ThemeMode, ThemeDraft> = mutableMapOf()

    /** Diagnostics accumulator tracking decisions and overrides across every stage. */
    val entries: MutableList<ReportEntry> = mutableListOf()

    /** Token paths whose values identity inputs decide, marked during seeding. */
    var identityTokenPaths: Set<String> = emptySet()

    /** Winning-axis origin per token path, scoped per mode; seeded by the base stage. */
    val provenanceByMode: MutableMap<ThemeMode, MutableMap<String, TokenOrigin>> = mutableMapOf()

    /** Returns the (creating if absent) provenance map for [mode]. */
    fun provenanceFor(mode: ThemeMode): MutableMap<String, TokenOrigin> =
        provenanceByMode.getOrPut(mode) { mutableMapOf() }

    /** Marks [paths] in [mode] as decided by [origin], overwriting any earlier origin. */
    fun markProvenance(
        mode: ThemeMode,
        paths: Collection<String>,
        origin: TokenOrigin,
    ) {
        val provenance = provenanceFor(mode)
        paths.forEach { provenance[it] = origin }
    }

    init {
        entries += normalized.entries
    }

    /** Appends a single diagnostic entry. */
    fun report(entry: ReportEntry) {
        entries += entry
    }

    /** Appends multiple diagnostic entries. */
    fun reportAll(newEntries: Iterable<ReportEntry>) {
        entries += newEntries
    }

    /** Builds the font assignment summary for the final resolution report. */
    fun fontReport(): FontAssignmentReport {
        val resolved = checkNotNull(fonts) { "Fonts have not been planned." }
        return FontAssignmentReport(
            structure = resolved.structure,
            content = resolved.content,
            metadata = resolved.metadata,
            unusedCandidates = resolved.unusedCandidates,
        )
    }
}

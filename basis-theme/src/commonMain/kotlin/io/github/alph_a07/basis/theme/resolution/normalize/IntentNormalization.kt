package io.github.alph_a07.basis.theme.resolution.normalize

import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.gamutMapped
import io.github.alph_a07.basis.theme.core.color.toOklchOrNull
import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.intent.TypographyIdentity
import io.github.alph_a07.basis.theme.intent.dedupedCandidates
import io.github.alph_a07.basis.theme.intent.hasPresenceWithoutBrand
import io.github.alph_a07.basis.theme.intent.isWellFormed
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage

/**
 * Validates and converts intent before base token initialization and mode resolution.
 *
 * @param intent Consumer intent, every axis optional.
 * @param environment Host environment supplied alongside the intent.
 * @return Normalized intent plus diagnostics for every rejected or adjusted input.
 */
internal fun normalizeIntent(
    intent: BasisIntent,
    environment: BasisEnvironment,
): NormalizedIntent {
    val entries = mutableListOf<ReportEntry>()
    val identity = intent.identity ?: IdentityIntent()
    val brand = identity.brandColor.toOklch(BRAND_COLOR_PATH, entries)

    entries += presenceReportEntries(identity)
    entries += designReportEntries(intent.design != null)
    entries += environmentReportEntries(environment)

    return NormalizedIntent(
        brandColor = brand,
        supportingColors = supportingColors(identity, entries),
        presence = if (brand == null) null else identity.presence,
        typography = identity.typography.deduped(),
        design = (intent.design ?: DesignIntent()).sanitizedLanguage(entries),
        designSpecified = intent.design != null,
        neutralTone = identity.neutralTone,
        control = intent.control?.sanitized(entries),
        deriveColors = intent.identity?.deriveColors ?: true,
        entries = entries,
    )
}

/** Clamps a glass language alpha into `0..1`, reporting the correction. */
private fun DesignIntent.sanitizedLanguage(entries: MutableList<ReportEntry>): DesignIntent {
    val glass = language as? DesignLanguage.Glass ?: return this
    if (glass.alpha.isFinite() && glass.alpha in 0f..1f) {
        return this
    }

    val clamped = if (glass.alpha.isFinite()) glass.alpha.coerceIn(0f, 1f) else 0f
    entries +=
        ReportEntry(
            path = "design.language.alpha",
            stage = ResolutionStage.Normalize,
            status = ReportStatus.Modulated,
            message = "Glass alpha clamped into [0, 1] during normalization.",
            requested = formatDeterministic(glass.alpha),
            enforced = formatDeterministic(clamped),
        )

    return copy(language = glass.copy(alpha = clamped))
}

private fun supportingColors(identity: IdentityIntent, entries: MutableList<ReportEntry>): List<Oklch> {
    val slots = identity.supportingColors ?: return emptyList()
    val specs = listOfNotNull(slots.secondary, slots.tertiary, slots.quaternary)
    val converted = mutableListOf<Oklch>()

    specs.forEachIndexed { index, spec ->
        val path = "$SUPPORTING_COLORS_PATH[$index]"
        spec.toOklch(path, entries)?.let { converted += it }
    }

    return converted
}

private fun environmentReportEntries(environment: BasisEnvironment): List<ReportEntry> {
    val specified = environment != BasisEnvironment.DEFAULT

    return listOf(
        ReportEntry(
            path = ENVIRONMENT_PATH,
            stage = ResolutionStage.Normalize,
            status = if (specified) ReportStatus.Honored else ReportStatus.Absent,
            message =
                if (specified) {
                    "Host environment applied to resolution."
                } else {
                    "No environment signal; default environment values apply."
                },
            enforced = if (specified) environmentSummary(environment) else null,
        ),
    )
}

private fun environmentSummary(environment: BasisEnvironment): String =
    "darkTheme=${environment.darkTheme}, highContrast=${environment.highContrast}, " +
        "fontScale=${formatDeterministic(environment.fontScale)}, reducedMotion=${environment.reducedMotion}, " +
        "dynamicColor=${environment.dynamicColor}"

private fun designReportEntries(specified: Boolean): List<ReportEntry> = listOf(
    ReportEntry(
        path = DESIGN_PATH,
        stage = ResolutionStage.Design,
        status = if (specified) ReportStatus.Honored else ReportStatus.Absent,
        message =
            if (specified) {
                "Design feels applied to derivation."
            } else {
                "No design signal; centered default feels apply."
            },
    ),
)

private fun ColorSpec?.toOklch(path: String, entries: MutableList<ReportEntry>): Oklch? {
    if (this == null) {
        return null
    }

    if (!isWellFormed()) {
        entries +=
            ReportEntry(
                path = path,
                stage = ResolutionStage.Normalize,
                status = ReportStatus.Rejected,
                message = "Color specification could not be interpreted.",
                requested = toString(),
            )
        return null
    }

    val converted = toOklchOrNull()?.gamutMapped()
    entries +=
        ReportEntry(
            path = path,
            stage = ResolutionStage.Normalize,
            status = ReportStatus.Honored,
            message = "Color converted to OKLCH and mapped into the sRGB gamut.",
            requested = toString(),
            enforced = converted?.toString(),
        )

    return converted
}

private fun presenceReportEntries(identity: IdentityIntent): List<ReportEntry> {
    if (!identity.hasPresenceWithoutBrand()) {
        return emptyList()
    }

    return listOf(
        ReportEntry(
            path = PRESENCE_PATH,
            stage = ResolutionStage.Normalize,
            status = ReportStatus.Modulated,
            message = "Presence has no brand color to amplify and is ignored.",
            requested = identity.presence?.name,
        ),
    )
}

private fun TypographyIdentity?.deduped(): TypographyIdentity {
    if (this == null) {
        return TypographyIdentity()
    }

    return copy(candidates = dedupedCandidates())
}

/** Report path of the brand color input. */
private const val BRAND_COLOR_PATH: String = "identity.brandColor"

/** Report path root of the supporting color inputs. */
private const val SUPPORTING_COLORS_PATH: String = "identity.supportingColors"

/** Report path of the presence input. */
private const val PRESENCE_PATH: String = "identity.presence"

/** Report path of the design axis. */
private const val DESIGN_PATH: String = "design"

/** Report path of the host environment. */
private const val ENVIRONMENT_PATH: String = "environment"

package io.github.alph_a07.basis.theme.resolution.enforce

import io.github.alph_a07.basis.theme.core.color.contrastRatio
import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.tokens.color.ColorTokens
import io.github.alph_a07.basis.theme.tokens.color.replaceToken
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.resolveIn
import kotlin.math.abs

/**
 * Repairs the owned contrast pairs of one mode's color tree.
 *
 * Only tokens Control did not lock may move, so a locked background is reported instead of
 * shifted. The brand primary keeps its hue because repair never touches it.
 *
 * @param color Derived color tree.
 * @param minRatio Smallest allowed contrast ratio.
 * @param lockedColorPaths Tokens Control replaced, which repair must not shift.
 * @param isDark Whether the dark mode lifts lightness upward.
 * @param entries Accumulator of report entries for actual repairs.
 * @return The repaired color tree.
 */
internal fun enforceContrast(
    color: ColorTokens,
    minRatio: Float,
    lockedColorPaths: Set<String>,
    isDark: Boolean,
    entries: MutableList<ReportEntry>,
): ColorTokens {
    var tree = color

    val request = PairRepairRequest(minRatio, lockedColorPaths, entries)

    OWNED_CONTRAST_PAIRS.forEach { pair ->
        tree = repairOwnedPair(tree, pair, request)
    }

    return enforceContentHierarchy(tree, isDark, entries, lockedColorPaths)
}

/**
 * Shared inputs for repairing owned pairs in one enforcement pass.
 *
 * @property minRatio Pipeline-configured contrast floor.
 * @property lockedColorPaths Tokens Control replaced, which repair must not shift.
 * @property entries Accumulator of report entries.
 */
private data class PairRepairRequest(
    val minRatio: Float,
    val lockedColorPaths: Set<String>,
    val entries: MutableList<ReportEntry>,
)

/**
 * Repairs one owned pair against the evolving [tree], honoring Control locks on both sides.
 *
 * @param tree Color tree as repaired by preceding pairs.
 * @param pair Owned contrast relationship to repair.
 * @param request Shared repair inputs for this pass.
 * @return The tree with this pair repaired, or unchanged when the pair already meets its floor.
 */
private fun repairOwnedPair(
    tree: ColorTokens,
    pair: OwnedContrastPair,
    request: PairRepairRequest,
): ColorTokens {
    val surface = pair.surface.resolveIn(tree)
    val foreground = pair.foreground.resolveIn(tree)
    var current = tree

    if (surface != null && foreground != null) {
        val floor = pair.customMinRatio ?: request.minRatio
        val surfaceLocked = pair.surfaceImmutable || pair.surface.path in request.lockedColorPaths
        val foregroundLocked = pair.foreground.path in request.lockedColorPaths

        if (!meetsContrast(foreground, surface, floor)) {
            val repair = ContrastSolver.solve(foreground, surface, floor, surfaceLocked)
            val achievedRatio =
                if (foregroundLocked && !surfaceLocked) {
                    contrastRatio(foreground, repair.background)
                } else {
                    repair.achievedRatio
                }
            val secondary = pair.secondaryForeground?.takeIf { it.path !in request.lockedColorPaths }

            if (!foregroundLocked) {
                current = current.replaceToken(pair.foreground, repair.foreground)
            }

            if (secondary != null && !foregroundLocked) {
                current = current.replaceToken(secondary, repair.foreground)
            }

            if (!surfaceLocked) {
                current = current.replaceToken(pair.surface, repair.background)
            }

            request.entries +=
                repairEntry(
                    path = pair.foreground.path,
                    requestedRatio = floor,
                    achievedRatio = achievedRatio,
                    ratioMet = achievedRatio >= floor,
                    locked = surfaceLocked || foregroundLocked,
                )
        }
    }

    return current
}

/**
 * Lists the contrast pairs the pipeline owns for one mode's color tree.
 *
 * @return The owned pairs, in report order.
 */
internal fun ownedContrastPairs(): List<ContrastPair> =
    OWNED_CONTRAST_PAIRS.flatMap { pair ->
        listOfNotNull(
            ContrastPair(pair.foreground.path, pair.surface.path, pair.customMinRatio),
            pair.secondaryForeground?.let { ContrastPair(it.path, pair.surface.path, pair.customMinRatio) },
        )
    }

/**
 * Contrast pairs the pipeline owns, described by their token paths.
 *
 * @property foregroundPath Token path of the foreground token.
 * @property backgroundPath Token path of the background token.
 * @property customMinRatio Optional custom contrast floor for this pair;
 * null uses the pipeline-configured minimum ratio.
 */
internal data class ContrastPair(
    val foregroundPath: String,
    val backgroundPath: String,
    val customMinRatio: Float? = null,
)

private fun repairEntry(
    path: String,
    requestedRatio: Float,
    achievedRatio: Float,
    ratioMet: Boolean,
    locked: Boolean,
): ReportEntry = ReportEntry(
    path = path,
    stage = ResolutionStage.Enforce,
    status = ReportStatus.OverriddenByConstraint,
    message =
        when {
            !ratioMet ->
                "Contrast floor ${formatDeterministic(requestedRatio)} could not be fully met; " +
                    "best-effort achieved ${formatDeterministic(achievedRatio)}."

            locked ->
                "Contrast floor ${formatDeterministic(requestedRatio)} could not be met without moving " +
                    "a Control-locked token."

            else -> "Contrast floor ${formatDeterministic(requestedRatio)} applied by lifting lightness."
        },
    requested = formatDeterministic(requestedRatio),
    enforced = formatDeterministic(achievedRatio),
)

/**
 * An owned contrast relationship between a foreground token and its backing surface.
 *
 * @property foreground Foreground token that must be readable against [surface].
 * @property surface Backing surface token.
 * @property secondaryForeground Optional companion foreground token that mirrors the foreground color.
 * @property customMinRatio Optional custom contrast floor; null uses the pipeline-configured minimum ratio.
 * @property surfaceImmutable True when the surface must never be shifted by repair.
 */
internal data class OwnedContrastPair(
    val foreground: ColorTokenPath,
    val surface: ColorTokenPath,
    val secondaryForeground: ColorTokenPath? = null,
    val customMinRatio: Float? = null,
    val surfaceImmutable: Boolean = false,
)

/** Owned contrast relationships between content, status, and interactive tokens and their backing surfaces.
 *
 * `border.default` and `border.muted` are deliberately not owned pairs: they are decorative
 * separators rather than meaningful boundaries, so no contrast floor applies to them; the
 * `3.0` graphical floor covers `border.strong` and `border.inverse` instead.
 */
private val OWNED_CONTRAST_PAIRS: List<OwnedContrastPair> =
    listOf(
        OwnedContrastPair(ColorTokenPath.ContentDefault, ColorTokenPath.SurfaceDefault),
        OwnedContrastPair(ColorTokenPath.ContentDefault, ColorTokenPath.SurfaceElevated),
        OwnedContrastPair(ColorTokenPath.ContentDefault, ColorTokenPath.SurfaceRecessed),
        OwnedContrastPair(ColorTokenPath.ContentInverse, ColorTokenPath.SurfaceInverse),
        OwnedContrastPair(ColorTokenPath.SelectionContent, ColorTokenPath.SelectionSurface),
        OwnedContrastPair(
            foreground = ColorTokenPath.PositiveContent,
            surface = ColorTokenPath.PositiveSurface,
            secondaryForeground = ColorTokenPath.PositiveIcon,
        ),
        OwnedContrastPair(
            foreground = ColorTokenPath.NegativeContent,
            surface = ColorTokenPath.NegativeSurface,
            secondaryForeground = ColorTokenPath.NegativeIcon,
        ),
        OwnedContrastPair(
            foreground = ColorTokenPath.CautionContent,
            surface = ColorTokenPath.CautionSurface,
            secondaryForeground = ColorTokenPath.CautionIcon,
        ),
        OwnedContrastPair(
            foreground = ColorTokenPath.InfoContent,
            surface = ColorTokenPath.InfoSurface,
            secondaryForeground = ColorTokenPath.InfoIcon,
        ),
        OwnedContrastPair(
            foreground = ColorTokenPath.FocusRing,
            surface = ColorTokenPath.SurfaceDefault,
            customMinRatio = GRAPHICAL_MIN_CONTRAST,
            surfaceImmutable = true,
        ),
        OwnedContrastPair(ColorTokenPath.IconDefault, ColorTokenPath.SurfaceDefault),
        OwnedContrastPair(ColorTokenPath.IconDefault, ColorTokenPath.SurfaceElevated),
        OwnedContrastPair(ColorTokenPath.IconDefault, ColorTokenPath.SurfaceRecessed),
        OwnedContrastPair(ColorTokenPath.IconMuted, ColorTokenPath.SurfaceDefault),
        OwnedContrastPair(ColorTokenPath.IconInverse, ColorTokenPath.SurfaceInverse),
        OwnedContrastPair(
            ColorTokenPath.BorderInverse,
            ColorTokenPath.SurfaceInverse,
            customMinRatio = GRAPHICAL_MIN_CONTRAST,
        ),
        OwnedContrastPair(
            ColorTokenPath.BorderStrong,
            ColorTokenPath.SurfaceDefault,
            customMinRatio = GRAPHICAL_MIN_CONTRAST,
        ),
        OwnedContrastPair(
            ColorTokenPath.BorderStrong,
            ColorTokenPath.SurfaceElevated,
            customMinRatio = GRAPHICAL_MIN_CONTRAST,
        ),
        OwnedContrastPair(
            ColorTokenPath.BorderStrong,
            ColorTokenPath.SurfaceRecessed,
            customMinRatio = GRAPHICAL_MIN_CONTRAST,
        ),
    )

private fun enforceContentHierarchy(
    tree: ColorTokens,
    isDark: Boolean,
    entries: MutableList<ReportEntry>,
    lockedColorPaths: Set<String>,
): ColorTokens {
    if (ColorTokenPath.ContentMuted.path in lockedColorPaths) {
        return tree
    }

    val defaultContent = tree.content.default
    val mutedContent = tree.content.muted
    val deltaL = abs(defaultContent.l - mutedContent.l)

    if (deltaL >= MIN_CONTENT_SEPARATION) {
        return tree
    }

    val targetMutedL =
        if (isDark) {
            (defaultContent.l - MIN_CONTENT_SEPARATION).coerceAtLeast(0f)
        } else {
            (defaultContent.l + MIN_CONTENT_SEPARATION).coerceAtMost(1f)
        }

    val separatedMuted = mutedContent.copy(l = targetMutedL)
    entries +=
        ReportEntry(
            path = ColorTokenPath.ContentMuted.path,
            stage = ResolutionStage.Enforce,
            status = ReportStatus.OverriddenByConstraint,
            message = "Separation constraint applied to preserve hierarchy between content.default and content.muted.",
            requested = formatDeterministic(mutedContent.l),
            enforced = formatDeterministic(targetMutedL),
        )

    return tree.copy(
        content = tree.content.copy(muted = separatedMuted),
        icon = tree.icon.copy(muted = tree.icon.muted.copy(l = targetMutedL)),
    )
}

/**
 * Contrast ratio graphical objects (focus rings, borders) must reach: the WCAG non-text floor,
 * independent of the configured text contrast floor.
 */
private const val GRAPHICAL_MIN_CONTRAST: Float = 3f

/** Minimum lightness separation required between content.default and content.muted to preserve hierarchy. */
private const val MIN_CONTENT_SEPARATION: Float = 0.12f

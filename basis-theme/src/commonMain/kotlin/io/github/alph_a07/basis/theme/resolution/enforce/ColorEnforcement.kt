package io.github.alph_a07.basis.theme.resolution.enforce

import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.contrastRatio
import io.github.alph_a07.basis.theme.core.color.gamutMapped
import io.github.alph_a07.basis.theme.core.color.safeOklch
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
            val repair = repairContrast(foreground, surface, floor, surfaceLocked)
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
 * Lifts a foreground color until it meets [minRatio] against [background].
 *
 * Lightness moves first so the hue survives; chroma relaxes only when lightness alone is not
 * enough, and the background shifts last and only when [backgroundLocked] is false. Hue is never
 * changed, so a brand primary keeps its identity through repair. The lightness direction is the
 * pole (pure black or pure white foreground) that achieves the higher contrast against the
 * background, so normal and inverse pairs alike repair toward their reachable pole instead of
 * across the background. When all repair passes fail to meet
 * [minRatio], the function executes a best-effort fallback returning the closest achievable pair with
 * [ContrastRepairResult.ratioMet] set to false.
 *
 * @param foreground Foreground color to repair.
 * @param background Background the foreground is read on.
 * @param minRatio Smallest allowed contrast ratio.
 * @param backgroundLocked Whether Control already decided the background, forbidding a background shift.
 * @return The repaired pair with achieved contrast ratio and status.
 */
internal fun repairContrast(
    foreground: Oklch,
    background: Oklch,
    minRatio: Float,
    backgroundLocked: Boolean,
): ContrastRepairResult {
    val initialRatio = contrastRatio(foreground, background)
    if (initialRatio >= minRatio) {
        return ContrastRepairResult(
            foreground = foreground,
            background = background,
            achievedRatio = initialRatio,
            ratioMet = true,
        )
    }

    val direction =
        if (achievableContrast(foreground, background, lighten = true) >=
            achievableContrast(foreground, background, lighten = false)
        ) {
            1f
        } else {
            -1f
        }
    val lifted = liftLightness(foreground, background, minRatio, direction)
    val liftedRatio = contrastRatio(lifted, background)

    val relaxed = lifted.copy(c = lifted.c * CHROMA_RELAX)
    val relaxedRatio = contrastRatio(relaxed, background)

    val shifted =
        safeOklch(
            l = background.l - direction * BACKGROUND_MAX_SHIFT,
            c = background.c,
            h = background.h,
            a = background.a,
        )
    val shiftedRatio = contrastRatio(relaxed, shifted)

    val result =
        when {
            liftedRatio >= minRatio ->
                ContrastRepairResult(
                    foreground = lifted.gamutMapped(),
                    background = background,
                    achievedRatio = liftedRatio,
                    ratioMet = true,
                )
            relaxedRatio >= minRatio || backgroundLocked ->
                ContrastRepairResult(
                    foreground = relaxed.gamutMapped(),
                    background = background,
                    achievedRatio = relaxedRatio,
                    ratioMet = relaxedRatio >= minRatio,
                )
            else ->
                ContrastRepairResult(
                    foreground = relaxed.gamutMapped(),
                    background = shifted.gamutMapped(),
                    achievedRatio = shiftedRatio,
                    ratioMet = shiftedRatio >= minRatio,
                )
        }
    return result
}

/**
 * Whether a pair already meets its floor, so callers can report only actual repairs.
 *
 * @param foreground Foreground color.
 * @param background Background color.
 * @param minRatio Smallest allowed contrast ratio.
 * @return True when the pair meets or exceeds [minRatio].
 */
internal fun meetsContrast(foreground: Oklch, background: Oklch, minRatio: Float): Boolean =
    contrastRatio(foreground, background) >= minRatio

/**
 * Result of repairing one contrast pair.
 *
 * @property foreground Repaired foreground color.
 * @property background Possibly shifted background color; unchanged when Control locked it.
 * @property achievedRatio Contrast ratio achieved between [foreground] and [background].
 * @property ratioMet True when [achievedRatio] reaches or exceeds the requested contrast floor.
 */
internal data class ContrastRepairResult(
    val foreground: Oklch,
    val background: Oklch,
    val achievedRatio: Float,
    val ratioMet: Boolean,
)

/** Contrast [foreground] would reach at the lightness pole in the given direction. */
private fun achievableContrast(
    foreground: Oklch,
    background: Oklch,
    lighten: Boolean,
): Float = contrastRatio(
    safeOklch(
        l = if (lighten) 1f else 0f,
        c = foreground.c,
        h = foreground.h,
        a = foreground.a,
    ),
    background,
)

private fun liftLightness(
    foreground: Oklch,
    background: Oklch,
    minRatio: Float,
    direction: Float,
): Oklch {
    var candidate = foreground

    repeat(LIGHTNESS_STEPS) {
        if (meetsContrast(candidate, background, minRatio)) {
            return candidate
        }

        candidate =
            safeOklch(
                l = candidate.l + direction * LIGHTNESS_STEP,
                c = candidate.c,
                h = candidate.h,
                a = candidate.a,
            )
    }

    return candidate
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

/** Owned contrast relationships between content, status, and interactive tokens and their backing surfaces. */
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

/** Lightness step applied while lifting foreground contrast. */
private const val LIGHTNESS_STEP: Float = 0.01f

/** Step count applied while lifting foreground contrast. */
private const val LIGHTNESS_STEPS: Int = 60

/** Chroma retained after relaxing it once, as a multiplier. */
private const val CHROMA_RELAX: Float = 0.75f

/** Largest background lightness adjustment contrast repair may apply. */
private const val BACKGROUND_MAX_SHIFT: Float = 0.04f

package io.github.alph_a07.basis.theme.resolution.enforce

import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.contrastRatio
import io.github.alph_a07.basis.theme.core.color.gamutMapped
import io.github.alph_a07.basis.theme.core.color.safeOklch

/**
 * Post-gamut contrast solver shared by both enforcement passes.
 *
 * Every candidate is gamut-mapped before its ratio is measured, and the reported achieved
 * ratio is always recomputed from the final emitted pair, so a repair can never claim a
 * floor that gamut mapping would silently undo. Lightness moves first so hue survives;
 * chroma relaxes only when lightness alone is not enough, and the background shifts last
 * and only when it is not locked. Hue is never changed. The lightness direction is the
 * pole (pure black or pure white foreground) that achieves the higher contrast against the
 * background, so normal and inverse pairs alike repair toward their reachable pole.
 */
internal object ContrastSolver {

    /**
     * Lifts a foreground color until it meets [minRatio] against [background], post-gamut.
     *
     * @param foreground Foreground color to repair.
     * @param background Background the foreground is read on.
     * @param minRatio Smallest allowed contrast ratio.
     * @param backgroundLocked Whether Control already decided the background, forbidding a background shift.
     * @return The repaired pair with achieved contrast ratio measured on the emitted colors.
     */
    fun solve(
        foreground: Oklch,
        background: Oklch,
        minRatio: Float,
        backgroundLocked: Boolean,
    ): ContrastRepairResult {
        val startForeground = foreground.gamutMapped()
        val startBackground = background.gamutMapped()
        val initialRatio = contrastRatio(startForeground, startBackground)
        if (initialRatio >= minRatio) {
            return ContrastRepairResult(
                foreground = startForeground,
                background = startBackground,
                achievedRatio = initialRatio,
                ratioMet = true,
            )
        }

        val direction =
            if (achievableContrast(startForeground, startBackground, lighten = true) >=
                achievableContrast(startForeground, startBackground, lighten = false)
            ) {
                1f
            } else {
                -1f
            }
        val lifted = liftLightness(startForeground, startBackground, minRatio, direction)
        val liftedRatio = contrastRatio(lifted, startBackground)

        val relaxed = lifted.copy(c = lifted.c * CHROMA_RELAX).gamutMapped()
        val relaxedRatio = contrastRatio(relaxed, startBackground)

        val shifted =
            safeOklch(
                l = startBackground.l - direction * BACKGROUND_MAX_SHIFT,
                c = startBackground.c,
                h = startBackground.h,
                a = startBackground.a,
            ).gamutMapped()
        val shiftedRatio = contrastRatio(relaxed, shifted)

        val result =
            when {
                liftedRatio >= minRatio ->
                    ContrastRepairResult(
                        foreground = lifted,
                        background = startBackground,
                        achievedRatio = liftedRatio,
                        ratioMet = true,
                    )

                relaxedRatio >= minRatio || backgroundLocked ->
                    ContrastRepairResult(
                        foreground = relaxed,
                        background = startBackground,
                        achievedRatio = relaxedRatio,
                        ratioMet = relaxedRatio >= minRatio,
                    )

                else ->
                    ContrastRepairResult(
                        foreground = relaxed,
                        background = shifted,
                        achievedRatio = shiftedRatio,
                        ratioMet = shiftedRatio >= minRatio,
                    )
            }

        val achieved = contrastRatio(result.foreground, result.background)

        return result.copy(achievedRatio = achieved, ratioMet = achieved >= minRatio)
    }

    /** Contrast [foreground] would reach at the lightness pole in the given direction, post-gamut. */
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
        ).gamutMapped(),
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
                ).gamutMapped()
        }

        return candidate
    }
}

/**
 * Whether a pair already meets its floor, measured on gamut-mapped colors.
 *
 * @param foreground Foreground color.
 * @param background Background color.
 * @param minRatio Smallest allowed contrast ratio.
 * @return True when the pair meets or exceeds [minRatio].
 */
internal fun meetsContrast(foreground: Oklch, background: Oklch, minRatio: Float): Boolean =
    contrastRatio(foreground.gamutMapped(), background.gamutMapped()) >= minRatio

/**
 * Lifts a foreground color until it meets [minRatio] against [background].
 *
 * Delegates to [ContrastSolver.solve], which measures every candidate post-gamut.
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
): ContrastRepairResult = ContrastSolver.solve(foreground, background, minRatio, backgroundLocked)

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

/** Lightness step applied while lifting foreground contrast. */
private const val LIGHTNESS_STEP: Float = 0.01f

/** Step count applied while lifting foreground contrast. */
private const val LIGHTNESS_STEPS: Int = 60

/** Chroma retained after relaxing it once, as a multiplier. */
private const val CHROMA_RELAX: Float = 0.75f

/** Largest background lightness adjustment contrast repair may apply. */
private const val BACKGROUND_MAX_SHIFT: Float = 0.04f

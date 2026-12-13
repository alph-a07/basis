package io.github.alph_a07.basis.theme.resolution.enforce

import io.github.alph_a07.basis.theme.core.SpValue
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.intent.controls.MotionConstraint
import io.github.alph_a07.basis.theme.resolution.ResolutionContext

/** Enforcement stage applying hard constraint floors to a mode. */
internal object EnforceStage {
    /**
     * Enforces contrast, scalar clamps, motion, and readability floors on [mode].
     *
     * Visual control sizes are deliberately not raised to the touch-target floor: the floor
     * is enforced as expanded hit bounds by the runtime touch-target modifier instead.
     * Every repair respects the mode-scoped paths Control locked.
     *
     * @param context Resolution context holding controlled working themes, constraints, and locked paths.
     * @param mode Target theme mode to enforce.
     */
    fun process(context: ResolutionContext, mode: ThemeMode) {
        val draft = requireNotNull(context.drafts[mode])
        val constraints = context.normalized.control?.constraints
        val authoredMinContrast = constraints?.minContrast?.minRatio ?: DEFAULT_MIN_CONTRAST
        val minContrast =
            if (context.environment.highContrast) {
                maxOf(authoredMinContrast, HIGH_CONTRAST_MIN_RATIO)
            } else {
                authoredMinContrast
            }
        val motionConstraint = effectiveMotionConstraint(context.environment.reducedMotion, constraints?.motion)
        val minText = constraints?.typography?.minReadableSize ?: DEFAULT_MIN_TEXT_SIZE
        val isDark = mode == ThemeMode.Dark
        val lockedPaths = context.lockedPathsFor(mode)

        val color = enforceContrast(draft.color, minContrast, lockedPaths, isDark, context.entries)

        context.drafts[mode] =
            draft.copy(
                color = color,
                spacing = clampSpacing(draft.spacing, constraints?.spacing, context.entries, lockedPaths),
                radius = clampRadius(draft.radius, constraints?.radius, context.entries, lockedPaths),
                motion = enforceMotion(draft.motion, motionConstraint, context.entries, lockedPaths),
                typography =
                    enforceTypographyConstraints(draft.typography, minText, isDark, context.entries, lockedPaths),
            )
    }
}

/**
 * Effective motion constraint: host reduced motion ORs with the authored preference.
 *
 * @param environmentReducedMotion Whether the host environment requests reduced motion.
 * @param authored Motion constraint authored under Control, or null when unspecified.
 * @return The constraint enforcement applies, or null when neither side specifies motion floors.
 */
private fun effectiveMotionConstraint(
    environmentReducedMotion: Boolean,
    authored: MotionConstraint?,
): MotionConstraint? = when {
    environmentReducedMotion ->
        authored?.copy(preferReducedMotion = true)
            ?: MotionConstraint(preferReducedMotion = true)
    else -> authored
}

/** Default minimum contrast ratio when Control specifies none. */
private const val DEFAULT_MIN_CONTRAST: Float = 4.5f

/** Minimum contrast ratio applied when the host environment requests high contrast. */
private const val HIGH_CONTRAST_MIN_RATIO: Float = 7f

/** Default minimum rendered text size in sp when Control specifies none. */
private val DEFAULT_MIN_TEXT_SIZE: SpValue = SpValue(11f)

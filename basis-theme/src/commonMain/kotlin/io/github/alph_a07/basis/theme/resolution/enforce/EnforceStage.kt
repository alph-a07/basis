package io.github.alph_a07.basis.theme.resolution.enforce

import io.github.alph_a07.basis.theme.core.SpValue
import io.github.alph_a07.basis.theme.core.ThemeMode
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
        val minContrast = constraints?.minContrast?.minRatio ?: DEFAULT_MIN_CONTRAST
        val minText = constraints?.typography?.minReadableSize ?: DEFAULT_MIN_TEXT_SIZE
        val isDark = mode == ThemeMode.Dark
        val lockedPaths = context.lockedPathsFor(mode)

        val color = enforceContrast(draft.color, minContrast, lockedPaths, isDark, context.entries)

        context.drafts[mode] =
            draft.copy(
                color = color,
                spacing = clampSpacing(draft.spacing, constraints?.spacing, context.entries, lockedPaths),
                radius = clampRadius(draft.radius, constraints?.radius, context.entries, lockedPaths),
                motion = enforceMotion(draft.motion, constraints?.motion, context.entries, lockedPaths),
                typography =
                    enforceTypographyConstraints(draft.typography, minText, isDark, context.entries, lockedPaths),
            )
    }
}

/** Default minimum contrast ratio when Control specifies none. */
private const val DEFAULT_MIN_CONTRAST: Float = 4.5f

/** Default minimum rendered text size in sp when Control specifies none. */
private val DEFAULT_MIN_TEXT_SIZE: SpValue = SpValue(11f)

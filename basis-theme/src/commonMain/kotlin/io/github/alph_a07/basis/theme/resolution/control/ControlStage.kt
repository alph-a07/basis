package io.github.alph_a07.basis.theme.resolution.control

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.resolution.ResolutionContext
import io.github.alph_a07.basis.theme.resolution.report.TokenOrigin

/** Control stage applying token path overrides for a mode. */
internal object ControlStage {
    /**
     * Applies the canonical flat path overrides for [mode] into [context].
     *
     * Every recognized path is recorded in the mode-scoped lock set so enforcement never
     * silently moves a token Control decided.
     *
     * @param context Resolution context holding control overrides and diagnostics.
     * @param mode Target theme mode.
     */
    fun process(context: ResolutionContext, mode: ThemeMode) {
        val overrides = context.normalized.control?.tokens ?: return
        val draft = requireNotNull(context.drafts[mode])

        context.drafts[mode] =
            applyPathOverrides(
                draft = draft,
                paths = overrides.paths,
                mode = mode,
                entries = context.entries,
                lockedPaths = context.lockedPathsFor(mode),
            )
        context.markProvenance(mode, context.lockedPathsFor(mode), TokenOrigin.Override)
    }
}

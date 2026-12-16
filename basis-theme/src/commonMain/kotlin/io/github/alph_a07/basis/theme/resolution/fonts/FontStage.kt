package io.github.alph_a07.basis.theme.resolution.fonts

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.intent.controls.FontFeatureSpec
import io.github.alph_a07.basis.theme.resolution.ResolutionContext
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath

/**
 * Fonts stage applying resolved font roles and weight clamps to typography.
 */
internal object FontStage {
    /**
     * Resolves font role assignments from catalog and records diagnostics into [context].
     *
     * @param context Resolution context holding typography intent and design feels.
     */
    fun plan(context: ResolutionContext) {
        val fonts = resolveFontRoles(context.normalized)
        context.fonts = fonts
        context.reportAll(fonts.entries)
        context.identityTokenPaths =
            fonts.entries
                .filter { it.status != ReportStatus.Absent }
                .flatMap { entry -> TypographyTokenPath.entries.filter { it.path.startsWith(entry.path) } }
                .map { it.path }
                .toSet()
    }

    /**
     * Control font features with `"tnum"` unioned onto metadata levels when tabular metadata is requested.
     *
     * @param context Resolution context holding normalized intent.
     * @return Effective per-level feature tags keyed by token path.
     */
    private fun effectiveFeatures(context: ResolutionContext): Map<TypographyTokenPath, FontFeatureSpec> {
        val base = context.normalized.control?.fonts?.features ?: emptyMap()
        if (!context.normalized.typography.tabularMetadata) {
            return base
        }
        val unioned = base.toMutableMap()
        for (path in TypographyTokenPath.entries.filter { it.name.startsWith("Metadata") }) {
            unioned[path] = FontFeatureSpec((unioned[path]?.features ?: emptySet()) + TABULAR_FEATURE_TAG)
        }
        return unioned
    }

    /**
     * Applies font role families and per-level weight clamps to the typography tokens for [mode].
     *
     * @param context Resolution context holding resolved font assignments and control weight clamps.
     * @param mode Target theme mode.
     */
    fun process(context: ResolutionContext, mode: ThemeMode) {
        val draft = requireNotNull(context.drafts[mode])
        val isDark = mode == ThemeMode.Dark

        context.drafts[mode] =
            draft.copy(
                typography =
                    applyResolvedFonts(
                        typography = draft.typography,
                        fonts = requireNotNull(context.fonts),
                        weightClamps = context.normalized.control?.fonts?.weightClamps ?: emptyMap(),
                        features = effectiveFeatures(context),
                        isDark = isDark,
                    ),
            )
    }

    /** OpenType tag unioned onto metadata levels when tabular metadata is requested. */
    private const val TABULAR_FEATURE_TAG: String = "tnum"
}

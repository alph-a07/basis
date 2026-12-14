package io.github.alph_a07.basis.theme.resolution.base

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.intent.controls.DarkSurfaceStyle
import io.github.alph_a07.basis.theme.resolution.ResolutionContext
import io.github.alph_a07.basis.theme.resolution.ThemeDraft
import io.github.alph_a07.basis.theme.resolution.constants.NEUTRAL_HUE_DEGREES
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.resolution.report.TokenOrigin
import io.github.alph_a07.basis.theme.tokens.core.AvatarSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.BorderWidthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ControlSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DotSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.GradientTokenPath
import io.github.alph_a07.basis.theme.tokens.core.IconSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.MotionTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath
import io.github.alph_a07.basis.theme.tokens.core.StateTokenPath
import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath

/**
 * Base stage that initializes the draft token trees and neutral colors for a mode.
 */
internal object BaseStage {
    /**
     * Initializes base token ladders and synthesized neutral colors for [mode] into [ResolutionContext.drafts].
     *
     * @param context Resolution context holding base tables and fonts.
     * @param mode Target theme mode to initialize.
     */
    fun process(context: ResolutionContext, mode: ThemeMode) {
        val deriveColors = context.normalized.deriveColors
        val synthesizedHue = neutralToneHue(NEUTRAL_HUE_DEGREES, context.normalized.neutralTone)
        val synthesizedChromas =
            if (deriveColors) {
                synthesizeNeutralChroma(neutralToneChromaAxis(context.normalized.neutralTone))
            } else {
                SynthesizedChroma(0f, 0f, 0f, 0f, 0f, 0f, 0f)
            }

        recordBaseReport(context, deriveColors, synthesizedHue)
        seedProvenance(context, mode)

        val isLight = mode == ThemeMode.Light
        val tables = context.baseTables
        val darkSurface =
            context.normalized.control?.mode?.darkSurface ?: DarkSurfaceStyle.Tonal
        val neutralTargets =
            NeutralTargets(
                if (isLight) tables.lightNeutrals else tables.darkNeutrals,
                isLight,
                darkSurface,
            )
        val fonts = requireNotNull(context.fonts) { "Fonts must be planned before BaseStage." }

        val brandTints = context.brandTints[mode]

        context.drafts[mode] =
            ThemeDraft(
                mode = mode,
                color =
                    baseColorTokens(
                        targets = neutralTargets,
                        status = if (isLight) tables.statusLight else tables.statusDark,
                        deriveColors = deriveColors,
                        hue = synthesizedHue,
                        chroma = synthesizedChromas,
                    ),
                typography =
                    baseTypographyTokens(
                        metrics = tables.typeMetrics,
                        feel = context.normalized.design.typography,
                        structure = fonts.structure,
                        content = fonts.content,
                        metadata = fonts.metadata,
                    ),
                spacing = baseSpacingTokens(tables.spacing),
                radius = baseRadiusTokens(tables.radiusLevels),
                depth = baseDepthTokens(tables.depth),
                size = baseSizeTokens(tables.iconSizes, tables.avatarSizes, tables.controlSizes, tables.dotSizes),
                motion = tables.motion,
                stateAlphas = baseStateAlphas(),
                borderWidth = baseBorderWidthTokens(),
                neutralHue = synthesizedHue,
                brandTints = brandTints,
                constraints = context.normalized.control?.constraints ?: ConstraintsControl(),
            )
    }

    private fun recordBaseReport(context: ResolutionContext, deriveColors: Boolean, hue: Float) {
        if (context.entries.none { it.path == "color.derivation" }) {
            context.report(
                ReportEntry(
                    path = "color.derivation",
                    stage = ResolutionStage.Base,
                    status = if (deriveColors) ReportStatus.Honored else ReportStatus.Absent,
                    message =
                        if (deriveColors) {
                            "Color tokens derived from brand and identity signals."
                        } else {
                            "Color derivation disabled; fully achromatic base generated."
                        },
                    enforced = if (deriveColors) formatDeterministic(hue) else null,
                ),
            )
        }
    }
}

/** Seeds per-token provenance: derived defaults, then identity anchors and pins over them. */
private fun seedProvenance(context: ResolutionContext, mode: ThemeMode) {
    val allPaths =
        ColorTokenPath.entries.map { it.path } +
            GradientTokenPath.entries.map { it.path } +
            SpacingTokenPath.entries.map { it.path } +
            RadiusTokenPath.entries.map { it.path } +
            DepthTokenPath.entries.map { it.path } +
            TypographyTokenPath.entries.map { it.path } +
            MotionTokenPath.entries.map { it.path } +
            IconSizeTokenPath.entries.map { it.path } +
            AvatarSizeTokenPath.entries.map { it.path } +
            ControlSizeTokenPath.entries.map { it.path } +
            DotSizeTokenPath.entries.map { it.path } +
            BorderWidthTokenPath.entries.map { it.path } +
            StateTokenPath.entries.map { it.path }
    context.markProvenance(mode, allPaths, TokenOrigin.Design)

    val identityPaths = mutableListOf<String>()
    if (context.normalized.brandColor != null) {
        identityPaths += ColorTokenPath.entries.filter { it.path.startsWith("color.brand.") }.map { it.path }
        identityPaths += GradientTokenPath.Brand.path
    }
    identityPaths += context.identityTokenPaths
    context.markProvenance(mode, identityPaths, TokenOrigin.Identity)
}

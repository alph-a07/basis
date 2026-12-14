package io.github.alph_a07.basis.theme.resolution

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.resolution.base.BaseStage
import io.github.alph_a07.basis.theme.resolution.component.ComponentStage
import io.github.alph_a07.basis.theme.resolution.control.ControlStage
import io.github.alph_a07.basis.theme.resolution.derive.DeriveStage
import io.github.alph_a07.basis.theme.resolution.enforce.EnforceStage
import io.github.alph_a07.basis.theme.resolution.fonts.FontStage
import io.github.alph_a07.basis.theme.resolution.identity.IdentityStage
import io.github.alph_a07.basis.theme.resolution.normalize.NormalizeStage
import io.github.alph_a07.basis.theme.resolution.report.ResolutionReport
import io.github.alph_a07.basis.theme.resolution.report.TokenOrigin
import io.github.alph_a07.basis.theme.tokens.core.ResolvedThemePair

/**
 * Resolves intent into paired light and dark themes plus diagnostics under the default environment.
 *
 * @param intent Consumer intent, every axis optional; the empty intent resolves to defaults.
 * @return The paired themes for the requested mode generation, with diagnostics.
 */
public fun resolve(intent: BasisIntent): ResolvedThemePair = resolve(intent, BasisEnvironment.DEFAULT)

/**
 * Resolves intent into paired light and dark themes plus diagnostics under [environment].
 *
 * Precedence, highest first: `control` (token overrides, component rules, constraints),
 * then `design` feels and `identity` inputs over derived defaults, then the base tables.
 * Every applied control override and enforcement repair is recorded in the report;
 * dual-pinned pairs below their floor are reported as contrast violations, never repaired.
 *
 * @param intent Consumer intent, every axis optional; the empty intent resolves to defaults.
 * @param environment Host environment; never part of the serialized intent.
 * @return The paired themes for the requested mode generation, with diagnostics.
 */
public fun resolve(
    intent: BasisIntent,
    environment: BasisEnvironment,
): ResolvedThemePair {
    val context = NormalizeStage.process(intent, environment)

    IdentityStage.process(context)
    FontStage.plan(context)

    for (mode in context.modes) {
        BaseStage.process(context, mode)
        DeriveStage.process(context, mode)
        FontStage.process(context, mode)
        ControlStage.process(context, mode)
        EnforceStage.processTokens(context, mode)
        ComponentStage.process(context, mode)
        EnforceStage.processComponents(context, mode)
    }

    val light = context.drafts[ThemeMode.Light]?.toResolvedTheme()
    val dark = context.drafts[ThemeMode.Dark]?.toResolvedTheme()

    return ResolvedThemePair(
        light = light,
        dark = dark,
        report =
            ResolutionReport(
                entries = context.entries,
                baseVersion = context.baseTables.version,
                modes = context.modes.toSet(),
                fontAssignments = context.fontReport(),
                provenance =
                    context.provenanceByMode
                        .filterKeys { it in context.modes }
                        .mapValues { (_, origins) -> origins.filterValues { it != TokenOrigin.Design } }
                        .filterValues { it.isNotEmpty() },
            ),
    )
}

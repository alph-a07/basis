package io.github.alph_a07.basis.theme.tokens.core

import io.github.alph_a07.basis.theme.resolution.report.ResolutionReport
import kotlinx.serialization.Serializable

/**
 * Engine emit for a single intent: paired light/dark themes plus diagnostics.
 *
 * @property light Light tree, null only when requested modes include dark only.
 * @property dark Dark tree, null only when requested modes include light only.
 * @property report Public diagnostics; carries the `baseVersion` field expectation.
 */
@Serializable
public data class ResolvedThemePair(
    public val light: ResolvedTheme?,
    public val dark: ResolvedTheme?,
    public val report: ResolutionReport,
) {
    init {
        require(light != null || dark != null) { "ResolvedThemePair requires at least one mode." }
    }
}

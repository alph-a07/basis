package io.github.alph_a07.basis.components.theme

import androidx.compose.runtime.Immutable
import io.github.alph_a07.basis.theme.resolution.report.ResolutionReport
import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import java.util.Objects

/**
 * Diagnostics snapshot for the active [io.github.alph_a07.basis.components.theme.BasisTheme].
 *
 * Deliberately separate from the render ambient: components never read diagnostics during
 * composition, while diagnostic consumers read this explicit local when they need the
 * resolution report of the tree that produced the theme.
 *
 * @property theme OKLCH source-of-truth tree the ambient was built from.
 * @property report Optional resolution diagnostics passed through at the theme boundary.
 */
@Immutable
public class BasisDiagnostics(
    public val theme: ResolvedTheme,
    public val report: ResolutionReport?,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisDiagnostics && theme == other.theme && report == other.report

    override fun hashCode(): Int = Objects.hash(theme, report)
}

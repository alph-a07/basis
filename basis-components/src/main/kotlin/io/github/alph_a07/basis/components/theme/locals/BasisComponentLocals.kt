package io.github.alph_a07.basis.components.theme.locals

import androidx.compose.runtime.Immutable
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId
import io.github.alph_a07.basis.theme.resolution.component.ResolvedStyle
import io.github.alph_a07.basis.theme.tokens.components.ResolvedComponentTable
import java.util.Objects

/**
 * Pre-resolved component styles mapped once from the resolved theme at the theme boundary.
 *
 * Wraps the theme-level [ResolvedComponentTable] behind an `@Immutable` contract so
 * components read compiled styles without re-running rule resolution in composition. The
 * backing table stays private: lookups are the only surface.
 */
@Immutable
public class BasisComponentLocals
internal constructor(
    private val table: ResolvedComponentTable,
) {
    /**
     * Returns the merged style for [component] and the queried variant and state selectors.
     *
     * @param component Component family to look up.
     * @param variant Variant enum entry, or null for the general variant.
     * @param state Interaction state to look up, or null for the resting state entry.
     * @return The merged style for the most specific matching entry, or null when none was compiled.
     */
    public fun lookup(
        component: ComponentId,
        variant: Enum<*>? = null,
        state: StateId? = null,
    ): ResolvedStyle? = table.lookup(component, variant, state)

    override fun equals(other: Any?): Boolean = other is BasisComponentLocals && table == other.table

    override fun hashCode(): Int = Objects.hash(table)
}

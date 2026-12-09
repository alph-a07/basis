package io.github.alph_a07.basis.theme.tokens.components

import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.resolution.component.ResolvedStyle
import kotlinx.serialization.Serializable

/**
 * Pre-resolved component styles compiled from component rules during resolution.
 *
 * The table is the single entry data path for component styling: components read their
 * resolved style from here instead of re-running rule resolution in composition.
 *
 * @property entries Merged styles keyed by (component, variant, state); [ResolvedComponentEntry.variant]
 * holds the typed variant key, or null for the general entry.
 */
@Serializable
public data class ResolvedComponentTable(
    public val entries: List<ResolvedComponentEntry> = emptyList(),
) {
    /**
     * Returns the merged style for [component] and the queried variant and state selectors.
     *
     * The most specific compiled entry wins, in order: exact variant and state, variant only,
     * state only, then the general entry.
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
    ): ResolvedStyle? {
        val key = variant?.let(VariantId.Companion::of)

        return entry(component, key, state)
            ?: entry(component, key, null)
            ?: entry(component, null, state)
            ?: entry(component, null, null)
    }

    private fun entry(
        component: ComponentId,
        variant: VariantId?,
        state: StateId?,
    ): ResolvedStyle? = entries.firstOrNull {
        it.component == component && it.variant == variant && it.state == state
    }?.style
}

/**
 * One compiled component style entry for a (component, variant, state) selector key.
 *
 * @property component Component family this entry styles.
 * @property variant Typed variant key this entry styles, or null for the general entry.
 * @property state Interaction state this entry styles, or null for every state.
 * @property style Merged style resolved against the mode's token tree.
 */
@Serializable
public data class ResolvedComponentEntry(
    public val component: ComponentId,
    public val variant: VariantId? = null,
    public val state: StateId? = null,
    public val style: ResolvedStyle,
)

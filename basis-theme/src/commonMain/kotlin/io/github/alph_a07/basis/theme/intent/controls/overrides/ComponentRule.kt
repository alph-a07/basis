package io.github.alph_a07.basis.theme.intent.controls.overrides

import kotlinx.serialization.Serializable

/**
 * One ordered component style rule targeting a component family, an optional variant, and an
 * optional interaction state.
 *
 * Variants are typed: [variant] is a [VariantId] derived from the component's variant enum
 * (see [VariantId.of]), so a selector always names a real enum entry. A null [variant] or
 * [state] matches every queried variant or state. Rules cascade by specificity (number of
 * set axes), then by declaration order; for each patch field the most specific, latest
 * matching rule wins.
 *
 * @property component Component family the rule targets.
 * @property variant Typed variant selector within the family, or null for every variant.
 * @property state Interaction state the rule targets, or null for every state.
 * @property patch Style fields the rule contributes.
 */
@Serializable
public data class ComponentRule(
    public val component: ComponentId,
    public val variant: VariantId? = null,
    public val state: StateId? = null,
    public val patch: ComponentStylePatch = ComponentStylePatch(),
) {
    /** Number of selector axes this rule narrows by: variant and state each count once. */
    internal val specificity: Int
        get() =
            (if (variant != null) 1 else 0) +
                (if (state != null) 1 else 0)
}

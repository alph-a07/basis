package io.github.alph_a07.basis.theme.resolution.component

import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import io.github.alph_a07.basis.theme.tokens.core.resolveIn

/**
 * Merges style patches in ascending precedence order; for each field the last non-null value
 * wins, so more specific patches passed later override general ones.
 *
 * @param patches Patches ordered from least to most specific.
 * @return The merged patch.
 */
internal fun mergeStylePatches(patches: List<ComponentStylePatch>): ComponentStylePatch {
    var merged = ComponentStylePatch()

    for (patch in patches) {
        merged =
            ComponentStylePatch(
                surface = patch.surface ?: merged.surface,
                content = patch.content ?: merged.content,
                border = patch.border ?: merged.border,
                radius = patch.radius ?: merged.radius,
                typography = patch.typography ?: merged.typography,
                padding = patch.padding ?: merged.padding,
                gap = patch.gap ?: merged.gap,
                depth = patch.depth ?: merged.depth,
                borderWidth = patch.borderWidth ?: merged.borderWidth,
                finish = patch.finish ?: merged.finish,
            )
    }

    return merged
}

/**
 * Resolves every token path in [patch] to its concrete value in [theme].
 *
 * @param patch Merged patch whose paths are resolved.
 * @param theme Resolved theme tree for the mode being compiled.
 * @return The fully resolved style; unspecified fields remain null.
 */
internal fun resolveStyle(
    patch: ComponentStylePatch,
    theme: ResolvedTheme,
): ResolvedStyle = ResolvedStyle(
    surface = patch.surface?.resolveIn(theme.color),
    content = patch.content?.resolveIn(theme.color),
    border = patch.border?.resolveIn(theme.color),
    radius = patch.radius?.resolveIn(theme.radius),
    typography = patch.typography?.resolveIn(theme.typography),
    padding = patch.padding?.resolveIn(theme.spacing),
    gap = patch.gap?.resolveIn(theme.spacing),
    depth = patch.depth?.resolveIn(theme.depth),
    borderWidth = patch.borderWidth?.resolveIn(theme.borderWidth),
    finish = patch.finish,
)

/**
 * Merges every rule matching one selector key into a single patch.
 *
 * Matching rules cascade by specificity (selector axis count), then by declaration order;
 * for each patch field the most specific, latest matching rule wins.
 *
 * @param rules Component rules in declaration order.
 * @param id Component family being compiled.
 * @param variant Variant key being compiled, or null for the general axis.
 * @param state State being compiled, or null for the general axis.
 * @return The merged patch for the selector key.
 */
internal fun mergedPatch(
    rules: List<ComponentRule>,
    id: ComponentId,
    variant: VariantId?,
    state: StateId?,
): ComponentStylePatch {
    val bySpecificity = compareBy<IndexedValue<ComponentRule>> { it.value.specificity }
    val sorted =
        matchingRules(rules, id, variant, state)
            .sortedWith(bySpecificity.thenBy { it.index })

    return mergeStylePatches(sorted.map { it.value.patch })
}

/**
 * Returns the rules matching one selector key, preserving declaration indices.
 *
 * A rule matches when its variant is null or equal to [variant] and its state is null or
 * equal to [state]. A null query selector matches only general rules.
 */
internal fun matchingRules(
    rules: List<ComponentRule>,
    id: ComponentId,
    variant: VariantId?,
    state: StateId?,
): List<IndexedValue<ComponentRule>> = rules.withIndex().filter { (_, rule) ->
    rule.component == id &&
        (rule.variant == null || (variant != null && rule.variant == variant)) &&
        (rule.state == null || (state != null && rule.state == state))
}

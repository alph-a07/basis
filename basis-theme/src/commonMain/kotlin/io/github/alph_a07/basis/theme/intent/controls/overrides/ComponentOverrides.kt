package io.github.alph_a07.basis.theme.intent.controls.overrides

import kotlinx.serialization.Serializable

/**
 * Ordered component style rules, compiled into the resolved component table during resolution.
 *
 * Rules apply in deterministic cascade order: by specificity (selector axis count), then by
 * declaration index. When two rules with the same selector set the same patch field, the later
 * declaration wins and the clash is reported.
 *
 * @property rules Component rules in declaration order.
 */
@Serializable
public data class ComponentOverrides(
    public val rules: List<ComponentRule> = emptyList(),
)

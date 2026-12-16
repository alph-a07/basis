package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId.Companion.of
import kotlinx.serialization.Serializable

/**
 * Typed identity of one component variant.
 *
 * Keys are created from enum entries via [of], which stores the lowercase entry name. Names
 * arriving from deserialization are normalized (trimmed, lowercased) during resolution before
 * rule matching, so matching stays plain equality at lookup time.
 *
 * @property name Variant entry name; normalized to lowercase during resolution.
 */
@ConsistentCopyVisibility
@Serializable
public data class VariantId internal constructor(
    public val name: String,
) {

    /** Factory for [VariantId] values. */
    public companion object {

        /**
         * Creates the key addressing [variant] of a component family.
         *
         * @param variant Variant enum entry of the component family being targeted.
         * @return The typed key for [variant].
         */
        public fun of(variant: Enum<*>): VariantId = VariantId(variant.name.lowercase())
    }
}

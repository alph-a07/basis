package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId.Companion.of
import kotlinx.serialization.Serializable

/**
 * Typed identity of one component variant.
 *
 * Keys are created only from enum entries via [of]: the stored [name] is the entry name
 * normalized to lowercase exactly once at construction, so rule matching is plain equality —
 * no case folding or string repair at lookup time. The constructor is internal because the
 * normalized-name invariant belongs to [of]; deserialization trusts payloads the serializer
 * itself produced.
 *
 * @property name Normalized lowercase variant entry name.
 */
@ConsistentCopyVisibility
@Serializable
public data class VariantId internal constructor(
    public val name: String,
) {
    init {
        require(name.isNotBlank() && name == name.lowercase()) {
            "VariantId name must be non-blank and normalized lowercase, was '$name'."
        }
    }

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

package io.github.alph_a07.basis.theme.intent.controls.overrides

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Composite key addressing one variant in one state.
 *
 * @property variant Variant within the component family.
 * @property state Interaction state within the component family.
 */
@Serializable(with = VariantStateKeySerializer::class)
public data class VariantStateKey(
    public val variant: ComponentVariant,
    public val state: StateId,
) {

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VariantStateKey) return false

        return variant.name.equals(other.variant.name, ignoreCase = true) && state == other.state
    }

    override fun hashCode(): Int {
        var result = variant.name.lowercase().hashCode()
        result = 31 * result + state.hashCode()

        return result
    }
}

/**
 * Serializer for [VariantStateKey] serializing into a `'Variant.State'` string format.
 */
public object VariantStateKeySerializer : KSerializer<VariantStateKey> {

    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("VariantStateKey", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: VariantStateKey) {
        encoder.encodeString("${value.variant.name}.${value.state.name}")
    }

    override fun deserialize(decoder: Decoder): VariantStateKey {
        val raw = decoder.decodeString()
        val parts = raw.split('.', limit = 2)
        require(parts.size == 2) { "Expected format 'Variant.State', was '$raw'." }

        val variantName = parts[0]
        val variant =
            BaseVariant.entries.firstOrNull { it.name.equals(variantName, ignoreCase = true) }
                ?: ComponentVariant.of(variantName)

        return VariantStateKey(
            variant = variant,
            state = StateId.valueOf(parts[1]),
        )
    }
}

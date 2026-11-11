package io.github.alph_a07.basis.theme.intent.controls.overrides

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Representation of a visual or functional variant within a component family.
 *
 * Variants may be foundational across multiple components (such as [BaseVariant]) or
 * component-specific expansions extending this contract.
 *
 * @property name Unique name identifying this variant.
 */
@Serializable(with = ComponentVariantSerializer::class)
public interface ComponentVariant {

    /** Unique name identifying this variant. */
    public val name: String

    public companion object {

        /**
         * Creates a dynamic [ComponentVariant] with the given [name].
         *
         * @param name Unique name identifying the variant.
         * @return [ComponentVariant] wrapping the specified name.
         */
        public fun of(name: String): ComponentVariant = SimpleComponentVariant(name)
    }
}

/**
 * Serializer for [ComponentVariant] producing and consuming string identifiers.
 */
public object ComponentVariantSerializer : KSerializer<ComponentVariant> {

    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("ComponentVariant", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: ComponentVariant) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): ComponentVariant {
        val name = decoder.decodeString()
        val base = BaseVariant.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }

        return base ?: ComponentVariant.of(name)
    }
}

@Serializable
private data class SimpleComponentVariant(
    override val name: String,
) : ComponentVariant {

    override fun toString(): String = name
}

package io.github.alph_a07.basis.docs.extract

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Generates Draft-07 JSON Schemas from `kotlinx.serialization` serial descriptors.
 *
 * The generated documents are the schema source of truth; the hand-written schemas they replace
 * could drift from the models.
 */
@OptIn(ExperimentalSerializationApi::class)
public object SchemaGenerator {

    /**
     * Builds the schema for [descriptor].
     *
     * @param descriptor Root serial descriptor of the document model.
     * @param title Schema title, conventionally the document model name.
     * @return The JSON Schema document.
     */
    public fun generate(
        descriptor: SerialDescriptor,
        title: String,
    ): JsonObject =
        buildJsonObject {
            put("\$schema", "http://json-schema.org/draft-07/schema#")
            put("title", title)
            put("type", "object")
            put("required", requiredFields(descriptor))
            put("properties", properties(descriptor, isRoot = true))

            put("additionalProperties", false)
        }

    private fun properties(
        descriptor: SerialDescriptor,
        isRoot: Boolean = false,
    ): JsonObject =
        buildJsonObject {
            for (index in 0 until descriptor.elementsCount) {
                val name = descriptor.getElementName(index)
                val element = descriptor.getElementDescriptor(index)
                val schema =
                    if (isRoot && name == PROVENANCE_FIELD) {
                        provenanceSchema()
                    } else {
                        propertySchema(element)
                    }

                put(name, schema)
            }
        }

    private fun requiredFields(descriptor: SerialDescriptor) =
        buildJsonArray {
            for (index in 0 until descriptor.elementsCount) {
                if (!descriptor.isElementOptional(index)) {
                    add(JsonPrimitive(descriptor.getElementName(index)))
                }
            }
        }

    private fun propertySchema(descriptor: SerialDescriptor): JsonElement {
        val schema = schemaOf(descriptor)

        return if (descriptor.isNullable) nullable(schema) else schema
    }

    private fun schemaOf(descriptor: SerialDescriptor): JsonElement =
        when {
            descriptor.serialName == JSON_ELEMENT_SERIAL_NAME ||
                descriptor.kind is PolymorphicKind -> JsonObject(emptyMap())

            descriptor.kind == SerialKind.ENUM -> enumSchema(descriptor)

            descriptor.kind is PrimitiveKind -> primitive(primitiveTypeName(descriptor.kind))

            descriptor.kind == StructureKind.LIST -> listSchema(descriptor)

            descriptor.kind == StructureKind.MAP -> mapSchema(descriptor)

            descriptor.kind == StructureKind.CLASS ||
                descriptor.kind == StructureKind.OBJECT -> objectSchema(descriptor)

            else -> primitive("string")
        }

    private fun listSchema(descriptor: SerialDescriptor): JsonObject =
        buildJsonObject {
            put("type", "array")

            put("items", propertySchema(descriptor.getElementDescriptor(0)))
        }

    private fun mapSchema(descriptor: SerialDescriptor): JsonObject =
        buildJsonObject {
            put("type", "object")

            put("additionalProperties", propertySchema(descriptor.getElementDescriptor(1)))
        }

    private fun objectSchema(descriptor: SerialDescriptor): JsonElement =
        if (descriptor.elementsCount == 0) {
            primitive("object")
        } else {
            buildJsonObject {
                put("type", "object")
                put("required", requiredFields(descriptor))
                put("properties", properties(descriptor))

                put("additionalProperties", false)
            }
        }

    private fun enumSchema(descriptor: SerialDescriptor): JsonObject =
        buildJsonObject {
            put("type", "string")

            put(
                "enum",
                buildJsonArray {
                    for (index in 0 until descriptor.elementsCount) {
                        add(JsonPrimitive(descriptor.getElementName(index)))
                    }
                },
            )
        }

    private fun nullable(schema: JsonElement): JsonObject =
        buildJsonObject {
            put(
                "anyOf",
                buildJsonArray {
                    add(schema)

                    add(primitive("null"))
                },
            )
        }

    private const val PROVENANCE_FIELD = "provenance"
    private const val JSON_ELEMENT_SERIAL_NAME = "kotlinx.serialization.json.JsonElement"
}

private fun provenanceSchema(): JsonObject =
    buildJsonObject {
        put("type", "string")

        put("enum", buildJsonArray { add(JsonPrimitive("generated")) })
    }

@OptIn(ExperimentalSerializationApi::class)
private fun primitiveTypeName(kind: SerialKind): String =
    when (kind) {
        PrimitiveKind.BOOLEAN -> "boolean"
        PrimitiveKind.BYTE, PrimitiveKind.SHORT, PrimitiveKind.INT, PrimitiveKind.LONG -> "integer"
        PrimitiveKind.FLOAT, PrimitiveKind.DOUBLE -> "number"
        else -> "string"
    }

private fun primitive(type: String): JsonObject =
    buildJsonObject {
        put("type", type)
    }

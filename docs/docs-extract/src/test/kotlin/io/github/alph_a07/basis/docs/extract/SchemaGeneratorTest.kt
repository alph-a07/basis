package io.github.alph_a07.basis.docs.extract

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalSerializationApi::class)
class SchemaGeneratorTest {

    @Test
    fun emitsRequiredAdditionalPropertiesAndGeneratedProvenance() {
        val schema = SchemaGenerator.generate(IntentDocument.serializer().descriptor, "Intent")
        val required = schema["required"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
        val props = schema["properties"]?.jsonObject

        assertEquals(JsonPrimitive(false), schema["additionalProperties"])
        assertTrue("schemaVersion" in required)
        assertTrue("provenance" in required)

        val provenance = props?.get("provenance")?.jsonObject

        assertEquals(JsonArray(listOf(JsonPrimitive("generated"))), provenance?.get("enum"))
    }

    @Test
    fun emitsFlexibleSchemaForTokensJsonElementValues() {
        val schema = SchemaGenerator.generate(TokensDocument.serializer().descriptor, "Tokens")
        val tokenItemProps =
            schema["properties"]
                ?.jsonObject
                ?.get("tokens")
                ?.jsonObject
                ?.get("items")
                ?.jsonObject
                ?.get("properties")
                ?.jsonObject

        val defaultLight = tokenItemProps?.get("defaultLight")?.jsonObject
        assertNotNull(defaultLight)
        assertTrue(defaultLight.isEmpty(), "JsonElement should emit unconstrained schema: $defaultLight")
    }
}

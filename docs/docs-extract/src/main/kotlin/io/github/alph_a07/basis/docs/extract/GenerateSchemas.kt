package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/**
 * Entrypoint that writes the JSON Schemas for every generated docs document.
 */
@OptIn(ExperimentalSerializationApi::class)
public fun main(args: Array<String>) {
    require(args.isNotEmpty()) { "Usage: GenerateSchemasKt <outputDir>" }

    val outputDir = File(args[0])
    val jsonCodec =
        Json {
            prettyPrint = true

            prettyPrintIndent = "  "
        }

    val schemas =
        listOf(
            "components.schema.json" to ComponentsDocument.serializer().descriptor,
            "modifiers.schema.json" to ModifiersDocument.serializer().descriptor,
            "intent.schema.json" to IntentDocument.serializer().descriptor,
            "patch-vocabulary.schema.json" to PatchVocabularyDocument.serializer().descriptor,
            "tokens.schema.json" to TokensDocument.serializer().descriptor,
            "samples.schema.json" to SamplesDocument.serializer().descriptor,
            "references.schema.json" to ReferencesDocument.serializer().descriptor,
        )

    outputDir.mkdirs()

    schemas.forEach { (fileName, descriptor) ->
        val title = fileName.removeSuffix(".schema.json").replaceFirstChar { it.uppercase() }
        val schema = SchemaGenerator.generate(descriptor, title)
        val file = File(outputDir, fileName)
        file.writeText(jsonCodec.encodeToString(schema) + "\n")

        println("Generated ${file.absolutePath}")
    }
}

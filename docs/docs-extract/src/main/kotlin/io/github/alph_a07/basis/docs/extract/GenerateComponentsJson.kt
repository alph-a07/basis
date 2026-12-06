package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Entrypoint to generate components.json and modifiers.json from basis-components Kotlin sources.
 */
@OptIn(ExperimentalSerializationApi::class)
public fun main(args: Array<String>) {
    require(args.isNotEmpty()) {
        "Usage: GenerateComponentsJsonKt <componentsSourceDir> [outputDir]"
    }

    val inputDir = File(args[0])
    val rootDir = resolveProjectRoot(inputDir)
    val commit = GitCommitLocator.currentCommit(rootDir)

    val modifiersDir =
        if (inputDir.name == "modifier") {
            inputDir
        } else {
            File(inputDir, "modifiers").takeIf { it.exists() } ?: inputDir
        }

    val componentsDir =
        if (inputDir.name == "modifier") {
            inputDir.parentFile ?: inputDir
        } else {
            inputDir
        }

    val modifierExtractor = ModifierExtractor(modifiersDir)
    val extractedModifiers = modifierExtractor.extractAll(commit)

    val componentExtractor = ComponentExtractor(componentsDir)
    val extractedComponents = componentExtractor.extractAll(commit)

    println(
        "Extracted ${extractedComponents.size} components and ${extractedModifiers.size} modifiers " +
            "from ${inputDir.absolutePath}",
    )

    val jsonCodec =
        Json {
            prettyPrint = true

            prettyPrintIndent = "  "
            ignoreUnknownKeys = true
            encodeDefaults = true

            explicitNulls = false
        }

    val outputDir = resolveOutputDir(args)

    writeDocument(
        file = File(outputDir, "components.json"),
        key = "components",
        entries = extractedComponents,
        commit = commit,
        jsonCodec = jsonCodec,
    )

    writeDocument(
        file = File(outputDir, "modifiers.json"),
        key = "modifiers",
        entries = extractedModifiers,
        commit = commit,
        jsonCodec = jsonCodec,
    )
}

private fun resolveOutputDir(args: Array<String>): File {
    if (args.size > 1) {
        val target = File(args[1])

        return if (target.extension == "json") target.parentFile ?: target else target
    }

    return File("docs/docs-data")
}

private fun writeDocument(
    file: File,
    key: String,
    entries: List<ComponentDocEntry>,
    commit: String,
    jsonCodec: Json,
) {
    val document =
        buildJsonObject {
            put("schemaVersion", "0.2.0")
            put("provenance", "generated")
            put(
                "source",
                buildJsonObject {
                    put("commit", commit)
                },
            )

            put(
                key,
                buildJsonArray {
                    entries.forEach { entry ->
                        add(jsonCodec.encodeToJsonElement(ComponentDocEntry.serializer(), entry))
                    }
                },
            )
        }

    val jsonOutput = jsonCodec.encodeToString(document) + "\n"
    file.parentFile?.mkdirs()
    file.writeText(jsonOutput)

    println("Generated ${file.absolutePath} with ${entries.size} entries (commit: $commit)")
}

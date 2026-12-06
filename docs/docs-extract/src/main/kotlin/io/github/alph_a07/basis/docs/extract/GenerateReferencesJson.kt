package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/** Entrypoint that builds and validates `references.json` from generated docs JSON files. */
@OptIn(ExperimentalSerializationApi::class)
public fun main(args: Array<String>) {
    require(args.isNotEmpty()) {
        "Usage: GenerateReferencesJsonKt <docsDataDir> [projectRoot]"
    }

    val docsDir = File(args[0])
    val rootDir = args.getOrNull(1)?.let(::File) ?: resolveProjectRoot(docsDir)
    val commit = GitCommitLocator.currentCommit(rootDir)
    val doc = ReferenceExtractor.extractFromDirectory(docsDir, commit)

    val jsonCodec =
        Json {
            prettyPrint = true
            encodeDefaults = true
            explicitNulls = false

            prettyPrintIndent = "  "
        }

    val outputFile = File(docsDir, "references.json")
    outputFile.parentFile?.mkdirs()
    outputFile.writeText(jsonCodec.encodeToString(ReferencesDocument.serializer(), doc) + "\n")

    println("Generated ${outputFile.absolutePath} with ${doc.references.size} references (commit: $commit)")
}

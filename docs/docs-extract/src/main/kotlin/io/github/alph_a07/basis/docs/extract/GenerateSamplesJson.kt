package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

private const val EXPECTED_ARGUMENT_COUNT = 3

/**
 * Entrypoint to generate samples.json from demo-app regions and annotation snippets.
 */
@OptIn(ExperimentalSerializationApi::class)
public fun main(args: Array<String>) {
    require(args.size == EXPECTED_ARGUMENT_COUNT) {
        "Usage: GenerateSamplesJsonKt <snippetsFile> <componentsSourceDir> <outputFile>"
    }

    val snippetsFile = File(args[0])
    val componentsSourceDir = File(args[1])
    val outputFile = File(args[2])
    val rootDir = resolveProjectRoot(snippetsFile)
    val commit = GitCommitLocator.currentCommit(rootDir)

    val extractor = SampleExtractor(snippetsFile, componentsSourceDir)
    val doc = extractor.extract(commit)

    val jsonCodec =
        Json {
            prettyPrint = true
            encodeDefaults = true

            prettyPrintIndent = "  "
        }

    outputFile.parentFile?.mkdirs()
    outputFile.writeText(jsonCodec.encodeToString(SamplesDocument.serializer(), doc) + "\n")

    println("Generated ${outputFile.absolutePath} with ${doc.samples.size} samples (commit: $commit)")
}

package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/**
 * Entrypoint to generate tokens.json from the KSP token path metadata and the default resolution.
 */
@OptIn(ExperimentalSerializationApi::class)
public fun main(args: Array<String>) {
    require(args.isNotEmpty()) { "Usage: GenerateTokensJsonKt [outputFiles...]" }

    val rootDir = resolveProjectRoot(File("."))
    val commit = GitCommitLocator.currentCommit(rootDir)

    val extractor = TokensExtractor(DocsMetadata.loadFor(rootDir))
    val doc = extractor.extract(commit)

    val jsonCodec =
        Json {
            prettyPrint = true
            encodeDefaults = true

            prettyPrintIndent = "  "
        }

    val jsonOutput = jsonCodec.encodeToString(TokensDocument.serializer(), doc) + "\n"

    val outputTargets =
        if (args.isNotEmpty()) {
            args.map { File(it) }
        } else {
            listOf(File("docs/docs-data/tokens.json"))
        }

    outputTargets.forEach { file ->
        file.parentFile?.mkdirs()
        file.writeText(jsonOutput)

        println("Generated ${file.absolutePath} with ${doc.tokens.size} tokens (commit: $commit)")
    }
}

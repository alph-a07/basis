package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlinx.serialization.json.Json

/**
 * Entrypoint that wraps every documented sample in a compilable Kotlin file.
 *
 * The generated source set is compiled by `:demo-app`, so a sample that no longer compiles fails the
 * build with its sample id.
 */
public fun main(args: Array<String>) {
    require(args.size == EXPECTED_ARGUMENT_COUNT) {
        "Usage: GenerateSampleWrappersKt <snippetsFile> <componentsSourceDir> <samplesJson> <outputFile>"
    }

    val snippetsFile = File(args[0])
    val componentsSourceDir = File(args[COMPONENTS_SOURCE_INDEX])
    val samplesJson = File(args[SAMPLES_JSON_INDEX])
    val outputFile = File(args[OUTPUT_FILE_INDEX])

    val samples =
        if (samplesJson.exists()) {
            Json.decodeFromString(SamplesDocument.serializer(), samplesJson.readText()).samples
        } else {
            SampleExtractor(snippetsFile, componentsSourceDir).extract(commit = "dev").samples
        }

    outputFile.parentFile?.mkdirs()
    outputFile.writeText(render(samples))

    println("Generated ${outputFile.absolutePath} with ${samples.size} sample wrappers")
}

private const val EXPECTED_ARGUMENT_COUNT = 4
private const val COMPONENTS_SOURCE_INDEX = 1
private const val SAMPLES_JSON_INDEX = 2
private const val OUTPUT_FILE_INDEX = 3

private fun render(samples: List<SampleEntry>): String {
    val imports = samples.flatMap { it.imports }.filter { it.substringAfterLast('.') != "Composable" }
    val sortedImports = imports.distinct().sorted()
    val body =
        samples.joinToString("\n\n") { sample ->
            if (sample.sourceFile.endsWith("DocSnippets.kt")) sample.source.removePublicModifier() else wrapper(sample)
        }

    return buildString {
        appendLine("/* AUTO-GENERATED FILE. DO NOT MODIFY DIRECTLY. */")
        appendLine("@file:Suppress(\"UNUSED_PARAMETER\", \"UNUSED_VARIABLE\", \"UNUSED_EXPRESSION\")")
        appendLine()
        appendLine("package io.github.alph_a07.basis.demo.samples")
        appendLine()
        appendLine("import androidx.compose.runtime.Composable")
        sortedImports.forEach { appendLine(it) }
        appendLine()
        append(body)

        appendLine()
    }
}

private fun String.removePublicModifier(): String =
    replace(Regex("""^\s*public\s+""", RegexOption.MULTILINE), "")

private fun wrapper(sample: SampleEntry): String {
    val name =
        "Sample" +
            sample.id.split(Regex("[^A-Za-z0-9]")).joinToString("") { part ->
                part.replaceFirstChar { it.uppercase() }
            }

    return buildString {
        appendLine("@Composable")
        appendLine("private fun $name() {")
        sample.source.lines().forEach { line -> appendLine("    $line") }

        append("}")
    }
}

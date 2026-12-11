package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Entrypoint that verifies generated docs JSON matches the tracked copies.
 *
 * `source.commit` and the commit hash embedded in `sourceUrl` values are ignored because they
 * change on every commit while every other field must match exactly.
 */
public fun main(args: Array<String>) {
    require(args.size == EXPECTED_ARGUMENT_COUNTS.first || args.size == EXPECTED_ARGUMENT_COUNTS.second) {
        "Usage: VerifyDocsJsonKt <generatedDir> <trackedDir> [schemasGeneratedDir schemasTrackedDir]"
    }

    val schemasGeneratedDir = args.getOrNull(SCHEMAS_GENERATED_INDEX)?.let(::File)
    val schemasTrackedDir = args.getOrNull(SCHEMAS_TRACKED_INDEX)?.let(::File)

    verifyDocsJson(File(args[0]), File(args[1]), schemasGeneratedDir, schemasTrackedDir)
}

/**
 * Verifies generated docs JSON (and optional schemas) against tracked copies, ignoring volatile
 * commit stamps (`source.commit` and `sourceUrl` commit hashes).
 *
 * @throws IllegalStateException When any generated document is missing or differs from tracked.
 */
public fun verifyDocsJson(
    generatedDir: File,
    trackedDir: File,
    schemasGeneratedDir: File? = null,
    schemasTrackedDir: File? = null,
) {
    val problems = verifyDocuments(generatedDir, trackedDir).toMutableList()

    if (schemasGeneratedDir != null && schemasTrackedDir != null) {
        problems += verifyDocuments(schemasGeneratedDir, schemasTrackedDir, SCHEMAS)
    }

    if (problems.isNotEmpty()) {
        error(
            "Generated docs JSON is out of date:\n\n" +
                problems.joinToString("\n\n") +
                "\n\nRun ./gradlew :docs:docs-extract:generateDocsJson and review the diff.",
        )
    }

    println("Verified ${DOCUMENTS.size} generated documents against ${trackedDir.absolutePath}.")
}

private fun verifyDocuments(
    generatedDir: File,
    trackedDir: File,
    documents: List<String> = DOCUMENTS,
): List<String> = documents.flatMap { document -> verifyDocument(document, generatedDir, trackedDir) }

private fun verifyDocument(
    name: String,
    generatedDir: File,
    trackedDir: File,
): List<String> {
    val generatedFile = File(generatedDir, name)
    val trackedFile = File(trackedDir, name)

    return when {
        !generatedFile.exists() -> listOf("$name: missing from ${generatedDir.absolutePath}.")

        !trackedFile.exists() -> listOf("$name: missing from ${trackedDir.absolutePath}.")

        else -> compareDocuments(name, generatedFile, trackedFile)
    }
}

private fun compareDocuments(
    name: String,
    generatedFile: File,
    trackedFile: File,
): List<String> {
    val generated = jsonCodec.parseToJsonElement(generatedFile.readText()).withoutCommit()
    val tracked = jsonCodec.parseToJsonElement(trackedFile.readText()).withoutCommit()
    val generatedJson = jsonCodec.encodeToString(generated)
    val trackedJson = jsonCodec.encodeToString(tracked)

    return if (generatedJson == trackedJson) {
        emptyList()
    } else {
        listOf("$name differs from ${trackedFile.absolutePath}:\n" + diff(trackedJson, generatedJson))
    }
}

private fun JsonElement.withoutCommit(): JsonElement =
    when (this) {
        is JsonArray -> JsonArray(map { it.withoutCommit() })

        is JsonObject ->
            JsonObject(
                entries
                    .filter { (key, _) -> key != COMMIT_KEY }
                    .associate { (key, value) ->
                        val normalized =
                            if (key == SOURCE_URL_KEY && value is JsonPrimitive) {
                                JsonPrimitive(value.content.replace(BLOB_COMMIT_REGEX, "/blob/<commit>/"))
                            } else {
                                value.withoutCommit()
                            }

                        key to normalized
                    },
            )

        else -> this
    }

private fun diff(expected: String, actual: String): String {
    val expectedLines = expected.lines()
    val actualLines = actual.lines()
    val differences = mutableListOf<String>()

    for (index in 0 until maxOf(expectedLines.size, actualLines.size)) {
        val expectedLine = expectedLines.getOrNull(index)
        val actualLine = actualLines.getOrNull(index)

        if (expectedLine != actualLine) {
            differences += "  line ${index + 1}:\n    tracked:   $expectedLine\n    generated: $actualLine"
        }
    }

    return differences.take(MAX_DIFF_LINES).joinToString("\n")
}

private val jsonCodec =
    Json {
        prettyPrint = true

        prettyPrintIndent = "  "
    }

private const val COMMIT_KEY = "commit"
private const val SOURCE_URL_KEY = "sourceUrl"
private val BLOB_COMMIT_REGEX = Regex("/blob/[0-9a-f]{7,40}/")
private const val MAX_DIFF_LINES = 20
private val EXPECTED_ARGUMENT_COUNTS = 2 to 4
private const val SCHEMAS_GENERATED_INDEX = 2
private const val SCHEMAS_TRACKED_INDEX = 3

private val DOCUMENTS =
    listOf(
        "components.json",
        "modifiers.json",
        "intent.json",
        "patch-vocabulary.json",
        "tokens.json",
        "samples.json",
        "references.json",
    )

private val SCHEMAS =
    listOf(
        "components.schema.json",
        "modifiers.schema.json",
        "intent.schema.json",
        "patch-vocabulary.schema.json",
        "tokens.schema.json",
        "samples.schema.json",
        "references.schema.json",
    )

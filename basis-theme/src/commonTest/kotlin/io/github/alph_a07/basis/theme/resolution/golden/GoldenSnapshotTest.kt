package io.github.alph_a07.basis.theme.resolution.golden

import io.github.alph_a07.basis.theme.resolution.resolve
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Golden snapshot tests for the theme resolution pipeline.
 *
 * Tests resolve() for canonical intents and compares the decoded JSON against the golden files in
 * src/commonTest/resources/golden/. Numbers compare within [ABSOLUTE_TOLERANCE] or
 * [RELATIVE_TOLERANCE] because the JS engine resolves near-zero chroma to a slightly different
 * value than the JVM; structure, keys, and every other value must match exactly.
 *
 * To regenerate golden files, run with the UPDATE_GOLDEN=1 environment variable:
 *   UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots
 */
class GoldenSnapshotTest {

    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = false
        }

    @Test
    fun goldenSnapshotsMatch() {
        val mismatches = mutableListOf<String>()

        for (goldenCase in canonicalCases) {
            val pair = resolve(goldenCase.intent, goldenCase.environment)
            val actualJson = json.encodeToString(pair)

            if (updateMode()) {
                writeGolden(goldenCase.id, actualJson)
                println("Updated golden: ${goldenCase.id}")
                continue
            }

            val expectedJson =
                readGolden(goldenCase.id)
                    ?: error("Golden file for '${goldenCase.id}' is missing from ${goldenDir()}.")

            val diffs = mutableListOf<String>()
            compare(
                expected = json.parseToJsonElement(expectedJson),
                actual = json.parseToJsonElement(actualJson),
                path = goldenCase.id,
                diffs = diffs,
            )
            if (diffs.isNotEmpty()) {
                mismatches += "Golden mismatch for '${goldenCase.id}':\n" + diffs.joinToString("\n")
            }
        }

        assertTrue(
            mismatches.isEmpty(),
            "Found ${mismatches.size} golden mismatch(es):\n" + mismatches.joinToString("\n\n"),
        )
    }

    private fun compare(
        expected: JsonElement,
        actual: JsonElement,
        path: String,
        diffs: MutableList<String>,
    ) {
        when {
            expected is JsonObject && actual is JsonObject -> compareObjects(expected, actual, path, diffs)

            expected is JsonArray && actual is JsonArray -> compareArrays(expected, actual, path, diffs)

            expected is JsonPrimitive && actual is JsonPrimitive -> comparePrimitives(expected, actual, path, diffs)

            expected != actual -> diffs += "$path: expected ${expected.render()}, actual ${actual.render()}."
        }
    }

    private fun compareObjects(
        expected: JsonObject,
        actual: JsonObject,
        path: String,
        diffs: MutableList<String>,
    ) {
        for (key in expected.keys + actual.keys) {
            val expectedValue = expected[key]
            val actualValue = actual[key]
            when {
                expectedValue == null -> diffs += "$path.$key: missing from golden."
                actualValue == null -> diffs += "$path.$key: unexpected in resolution."
                else -> compare(expectedValue, actualValue, "$path.$key", diffs)
            }
        }
    }

    private fun compareArrays(
        expected: JsonArray,
        actual: JsonArray,
        path: String,
        diffs: MutableList<String>,
    ) {
        if (expected.size != actual.size) {
            diffs += "$path: expected ${expected.size} entries, actual ${actual.size}."
        }
        for (index in 0 until minOf(expected.size, actual.size)) {
            compare(expected[index], actual[index], "$path[$index]", diffs)
        }
    }

    private fun comparePrimitives(
        expected: JsonPrimitive,
        actual: JsonPrimitive,
        path: String,
        diffs: MutableList<String>,
    ) {
        val numeric = expected.isNumber() && actual.isNumber()
        val matches = if (numeric) matchesNumerically(expected, actual) else expected == actual
        if (!matches) {
            diffs += "$path: expected ${expected.content}, actual ${actual.content}."
        }
    }

    private fun matchesNumerically(
        expected: JsonPrimitive,
        actual: JsonPrimitive,
    ): Boolean {
        val expectedNumber = expected.content.toDouble()
        val actualNumber = actual.content.toDouble()
        val tolerance = maxOf(ABSOLUTE_TOLERANCE, RELATIVE_TOLERANCE * maxOf(abs(expectedNumber), abs(actualNumber)))

        return abs(expectedNumber - actualNumber) <= tolerance
    }

    private fun JsonElement.isNumber(): Boolean = this is JsonPrimitive && !isString && content != "null"

    private fun JsonElement.render(): String = (this as? JsonPrimitive)?.content ?: toString()

    private companion object {
        private const val ABSOLUTE_TOLERANCE: Double = 1e-6
        private const val RELATIVE_TOLERANCE: Double = 1e-4
    }
}

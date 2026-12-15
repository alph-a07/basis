package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class PatchVocabularyExtractorTest {

    private val overridesDir =
        File("../../basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/controls/overrides")
            .takeIf { it.exists() }
            ?: File("basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/controls/overrides")

    @Test
    fun extractsVocabularyMatchingFlatPatchFieldsWithoutExtraFamilies() {
        val extractor = PatchVocabularyExtractor(overridesDir)
        val doc = extractor.extract(commit = "test-commit")

        assertEquals(11, doc.fields.size, "Patch fields count must be 11")
        val fieldNames = doc.fields.map { it.name }.toSet()
        val expectedFields =
            setOf(
                "surface",
                "content",
                "border",
                "radius",
                "typography",
                "padding",
                "gap",
                "depth",
                "borderWidth",
                "finish",
                "language",
            )
        assertEquals(expectedFields, fieldNames)

        assertTrue(doc.extraFamilies.isEmpty(), "Flat patch schema declares no extra families")
    }

    @Test
    fun verifiesTokenPathLaddersPresent() {
        val extractor = PatchVocabularyExtractor(overridesDir)
        val doc = extractor.extract(commit = "test-commit")

        assertTrue(doc.pathTypes.isNotEmpty(), "Path types must not be empty")

        val colorPathType = doc.pathTypes.first { it.pathType == "ColorTokenPath" }
        assertEquals("color", colorPathType.prefix)
        assertTrue(colorPathType.ladder.contains("color.surface.default"))
        assertTrue(colorPathType.ladder.contains("color.brand.primary"))

        val radiusPathType = doc.pathTypes.first { it.pathType == "RadiusTokenPath" }
        val expectedLadder =
            listOf(
                "radius.none",
                "radius.level1",
                "radius.level2",
                "radius.level3",
                "radius.level4",
                "radius.level5",
                "radius.level6",
                "radius.level7",
                "radius.level8",
                "radius.full",
            )

        assertEquals(expectedLadder, radiusPathType.ladder)
    }

    @Test
    fun producesDeterministicByteIdenticalOutput() {
        val extractor = PatchVocabularyExtractor(overridesDir)
        val doc1 = extractor.extract(commit = "fixed-commit")
        val doc2 = extractor.extract(commit = "fixed-commit")

        val codec = Json { prettyPrint = true }
        val json1 = codec.encodeToString(PatchVocabularyDocument.serializer(), doc1)
        val json2 = codec.encodeToString(PatchVocabularyDocument.serializer(), doc2)

        assertEquals(json1, json2, "Output must be byte-identical across runs")
    }
}

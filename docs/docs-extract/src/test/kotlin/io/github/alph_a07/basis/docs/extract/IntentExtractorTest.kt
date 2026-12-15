package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class IntentExtractorTest {

    private val intentDir =
        File("../../basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent")
            .takeIf { it.exists() }
            ?: File("basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent")

    @Test
    fun extractsRealVocabularyMatchingAppendixACounts() {
        val extractor = IntentExtractor(intentDir)
        val doc = extractor.extract(commit = "test-commit")

        assertEquals(4, doc.identity.presence.size, "BrandPresence count must be 4")
        assertEquals(3, doc.identity.supportingColors.max, "Supporting colors max must be 3")
        assertEquals(6, doc.identity.fields.size, "IdentityIntent fields count must be 6")

        assertEquals(3, doc.design.density.size, "DensityFeel count must be 3")
        assertEquals(3, doc.design.radius.size, "RadiusFeel count must be 3")
        assertEquals(3, doc.design.typography.size, "TypographyFeel count must be 3")
        assertEquals(3, doc.design.motion.size, "MotionFeel count must be 3")
        assertEquals(3, doc.design.tactile.size, "TactileFeel count must be 3")
        assertEquals(4, doc.design.language.size, "DesignLanguage count must be 4")
        assertEquals(6, doc.design.fields.size, "DesignIntent fields count must be 6")

        assertEquals(5, doc.control.fields.size, "ControlIntent fields count must be 5")

        val brandColorField = doc.identity.fields.first { it.id == "brandColor" }
        assertTrue(brandColorField.type.isNotBlank(), "FieldDoc.type must be populated")
        assertEquals("null", brandColorField.defaultValue)
    }

    @Test
    fun verifiesDesignFeelChoices() {
        val extractor = IntentExtractor(intentDir)
        val doc = extractor.extract(commit = "test-commit")

        val compact = doc.design.density.first { it.id == "Compact" }
        assertEquals("Compact", compact.label)
        assertTrue(compact.summary.isNotBlank())

        val editorial = doc.design.typography.first { it.id == "Editorial" }
        assertEquals("Editorial", editorial.label)

        val densityField = doc.design.fields.first { it.id == "density" }

        assertEquals("DensityFeel", densityField.type)
    }

    @Test
    fun producesDeterministicByteIdenticalOutput() {
        val extractor = IntentExtractor(intentDir)
        val doc1 = extractor.extract(commit = "fixed-commit")
        val doc2 = extractor.extract(commit = "fixed-commit")

        val codec = Json { prettyPrint = true }
        val json1 = codec.encodeToString(IntentDocument.serializer(), doc1)
        val json2 = codec.encodeToString(IntentDocument.serializer(), doc2)

        assertEquals(json1, json2, "Output must be byte-identical across runs")
        assertTrue(json1.contains("[Balanced]"), "KDoc links should preserve bracket syntax for site formatting")
    }
}

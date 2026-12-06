package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Guardrail tests for the KSP docs metadata consumed by the extractors. */
class DocsMetadataTest {

    private val metadata = DocsMetadata.loadFor(File("."))

    @Test
    fun declaresEveryIntentClass() {
        val names = metadata.classes.map { it.name }.toSet()

        assertTrue("BasisIntent" in names, "missing BasisIntent: $names")
        assertTrue("MoodKnobs" in names, "missing MoodKnobs: $names")
        assertTrue("ConstraintsControl" in names, "missing ConstraintsControl: $names")
    }

    @Test
    fun declaresEnumVocabulariesWithEntries() {
        val names = metadata.enums.map { it.name }.toSet()

        assertTrue("MoodPreset" in names, "missing MoodPreset: $names")
        assertTrue("ComponentId" in names, "missing ComponentId: $names")

        for (vocabulary in metadata.enums) {
            assertTrue(vocabulary.entries.isNotEmpty(), "${vocabulary.name} declares no entries")
        }
    }

    @Test
    fun declaresMoodKnobsAndTokenPaths() {
        assertEquals(8, metadata.knobs.size, "MoodKnobs axis count must match the source")

        val prefixes = metadata.tokenPaths.map { it.prefix }.toSet()

        assertTrue("color" in prefixes, "missing color paths: $prefixes")
        assertTrue("spacing" in prefixes, "missing spacing paths: $prefixes")

        for (tokenPath in metadata.tokenPaths) {
            assertTrue(tokenPath.paths.isNotEmpty(), "${tokenPath.enumName} declares no paths")
        }
    }

    @Test
    fun declaresPatchVocabulary() {
        assertTrue(metadata.patches.universalFields.isNotEmpty(), "no universal patch fields")
        assertTrue(metadata.patches.extraFamilies.isNotEmpty(), "no extra patch families")
    }
}

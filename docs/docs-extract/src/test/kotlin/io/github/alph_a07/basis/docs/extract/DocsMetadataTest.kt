package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Guardrail tests for the KSP docs metadata consumed by the extractors. */
class DocsMetadataTest {

    private val metadata = DocsMetadata.loadFor(File("."))

    @Test
    fun declaresEveryIntentClass() {
        val names = metadata.classes.map { it.name }.toSet()

        assertTrue("BasisIntent" in names, "missing BasisIntent: $names")
        assertTrue("DesignIntent" in names, "missing DesignIntent: $names")
        assertTrue("SupportingColors" in names, "missing SupportingColors: $names")
        assertTrue("ConstraintsControl" in names, "missing ConstraintsControl: $names")
    }

    @Test
    fun declaresEnumVocabulariesWithEntries() {
        val names = metadata.enums.map { it.name }.toSet()

        assertTrue("DensityFeel" in names, "missing DensityFeel: $names")
        assertTrue("TypographyFeel" in names, "missing TypographyFeel: $names")
        assertTrue("ComponentId" in names, "missing ComponentId: $names")

        for (vocabulary in metadata.enums) {
            assertTrue(vocabulary.entries.isNotEmpty(), "${vocabulary.name} declares no entries")
        }
    }

    @Test
    fun declaresTokenPaths() {
        val prefixes = metadata.tokenPaths.map { it.prefix }.toSet()

        assertTrue("color" in prefixes, "missing color paths: $prefixes")
        assertTrue("spacing" in prefixes, "missing spacing paths: $prefixes")

        for (tokenPath in metadata.tokenPaths) {
            assertTrue(tokenPath.paths.isNotEmpty(), "${tokenPath.enumName} declares no paths")
        }
    }

    @Test
    fun declaresPatchVocabulary() {
        assertTrue(metadata.patches.fields.isNotEmpty(), "no patch fields")
        assertTrue(metadata.patches.extraFamilies.isEmpty(), "flat patch schema declares extra families")
    }
}

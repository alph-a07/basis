package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class TokensExtractorTest {

    @Test
    fun extractsAllTokenFamiliesIncludingSizesAndGradients() {
        val metadata = DocsMetadata.loadFor(File("."))
        val doc = TokensExtractor(metadata).extract(commit = "test-commit")

        val families = doc.tokens.map { it.family }.toSet()

        assertTrue("color" in families, "missing color tokens: $families")
        assertTrue("color.gradient" in families, "missing color.gradient tokens: $families")
        assertTrue("spacing" in families, "missing spacing tokens: $families")
        assertTrue("radius" in families, "missing radius tokens: $families")
        assertTrue("depth" in families, "missing depth tokens: $families")
        assertTrue("motion" in families, "missing motion tokens: $families")
        assertTrue("typography" in families, "missing typography tokens: $families")
        assertTrue("size.icon" in families, "missing size.icon tokens: $families")
        assertTrue("size.control" in families, "missing size.control tokens: $families")
    }
}

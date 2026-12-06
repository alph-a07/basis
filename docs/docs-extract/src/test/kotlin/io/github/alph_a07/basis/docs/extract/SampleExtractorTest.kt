package io.github.alph_a07.basis.docs.extract

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SampleExtractorTest {

    @Test
    fun extractsRegionsAndMultipleAnnotationsInSingleFile() {
        val tempDir = Files.createTempDirectory("sample-extractor-test").toFile()

        try {
            val snippets = File(tempDir, "DocSnippets.kt")
            snippets.writeText(
                """
                package test

                import androidx.compose.runtime.Composable

                // region quickstart_card
                // @component: card
                // @since: 0.2.0
                @Composable
                public fun CardSample() {}
                // endregion quickstart_card
                """.trimIndent(),
            )

            val componentsDir = File(tempDir, "components").apply { mkdirs() }
            File(componentsDir, "MultiSample.kt").writeText(
                """
                package test

                /**
                 * First widget.
                 * @since 0.1.0
                 */
                @BasisComponentDoc(
                    id = "first-widget",
                    quickStartSample = "FirstWidget()",
                )
                public class FirstWidget

                /**
                 * Second widget.
                 * @since 0.2.0
                 * @deprecated Use FirstWidget in 0.3.0.
                 */
                @BasisComponentDoc(
                    id = "second-widget",
                    quickStartSample = "SecondWidget()",
                )
                public class SecondWidget
                """.trimIndent(),
            )

            val doc = SampleExtractor(snippets, componentsDir).extract(commit = "test-commit")
            val byId = doc.samples.associateBy { it.id }

            assertEquals(3, doc.samples.size, "expected 1 region + 2 annotation samples: ${doc.samples.map { it.id }}")
            assertEquals("card", byId.getValue("quickstart_card").owningComponent)
            assertEquals("0.2.0", byId.getValue("quickstart_card").since)
            assertEquals("0.1.0", byId.getValue("annotation_first_widget").since)
            assertEquals("Use FirstWidget in 0.3.0.", byId.getValue("annotation_second_widget").deprecated)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun failsOnDuplicateSampleIds() {
        val tempDir = Files.createTempDirectory("sample-dup-test").toFile()

        try {
            val snippets = File(tempDir, "DocSnippets.kt")
            snippets.writeText(
                """
                // region dup_id
                fun a() {}
                // endregion dup_id
                // region dup_id
                fun b() {}
                // endregion dup_id
                """.trimIndent(),
            )

            val componentsDir = File(tempDir, "components").apply { mkdirs() }
            val error =
                assertFailsWith<IllegalArgumentException> {
                    SampleExtractor(snippets, componentsDir).extract(commit = "test-commit")
                }

            assertTrue(error.message.orEmpty().contains("dup_id"))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}

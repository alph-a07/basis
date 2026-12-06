package io.github.alph_a07.basis.docs.extract

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Guardrail test for [ComponentExtractor].
 *
 * Ensures that `@BasisComponentDoc.quickStartSample` values that use Kotlin string
 * concatenation (e.g. `"..." + "..."`) are fully extracted and not truncated at the
 * first string literal. Without this, generated docs pages render cut-off code blocks.
 */
class ComponentExtractorTest {

    @Test
    fun concatenatedQuickStartSampleIsComplete() {
        val tempDir = Files.createTempDirectory("component-extractor-test").toFile()

        try {
            val testFile = File(tempDir, "TestSampleComponent.kt")
            testFile.writeText(
                """
                package io.github.alph_a07.basis.components.test

                import io.github.alph_a07.basis.components.annotation.BasisComponentDoc

                /**
                 * Test component doc.
                 */
                @BasisComponentDoc(
                    id = "test-sample",
                    family = "Foundation",
                    role = "Button",
                    minTouchTargetDp = 48,
                    respectsReducedMotion = true,
                    quickStartSample =
                        "TestComponent(\n    onClick = { /* action */ },\n)" +
                            "\n    .testModifier()",
                )
                public class TestSampleComponent
                """.trimIndent(),
            )

            val extractor = ComponentExtractor(tempDir)
            val entries = extractor.extractAll(commit = "test-commit")

            val entry = entries.first { it.id == "test-sample" }
            val sample = entry.overview.quickStartSample

            assertTrue(
                sample.trimEnd().endsWith(".testModifier()"),
                "sample is truncated: $sample",
            )

            assertTrue(
                sample.contains("TestComponent"),
                "sample missing first part: $sample",
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun overloadedFactoriesAreAllExtracted() {
        val tempDir = Files.createTempDirectory("component-extractor-overload-test").toFile()

        try {
            val testFile = File(tempDir, "OverloadedComponent.kt")
            testFile.writeText(
                """
                package io.github.alph_a07.basis.components.test

                import io.github.alph_a07.basis.components.annotation.BasisComponentDoc

                /**
                 * Overloaded component doc.
                 */
                @BasisComponentDoc(
                    id = "overloaded",
                    family = "Foundation",
                    role = "Button",
                    minTouchTargetDp = 48,
                    respectsReducedMotion = true,
                    quickStartSample = "Overloaded()",
                )
                public class OverloadedComponent

                @Composable
                public fun Overloaded(
                    modifier: Modifier = Modifier,
                ) {}

                @Composable
                public fun Overloaded(
                    label: String,
                    modifier: Modifier = Modifier,
                ) {}
                """.trimIndent(),
            )

            val extractor = ComponentExtractor(tempDir)
            val entries = extractor.extractAll(commit = "test-commit")
            val entry = entries.first { it.id == "overloaded" }
            val overloads = entry.api.signatures.filter { it.name == "Overloaded" }

            assertEquals(2, overloads.size, "both overloads must be extracted: ${overloads.map { it.declaration }}")
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun extractBasisSurfaceRealSource() {
        val projectRoot = resolveProjectRoot(File("."))
        val componentsDir = File(projectRoot, "basis-components/src/main/kotlin/io/github/alph_a07/basis/components")
        val extractor = ComponentExtractor(componentsDir)
        val entries = extractor.extractAll(commit = "test-commit")
        val surface = entries.find { it.id == "surface" }

        assertTrue(surface != null, "surface component not found in entries: ${entries.map { it.id }}")
    }

    @Test
    fun extractsSinceAndDeprecatedLifecycleFromKDoc() {
        val tempDir = Files.createTempDirectory("component-lifecycle-test").toFile()

        try {
            File(tempDir, "LegacyWidget.kt").writeText(
                """
                package io.github.alph_a07.basis.components.test

                import io.github.alph_a07.basis.components.annotation.BasisComponentDoc

                /**
                 * Legacy widget.
                 * @since 0.1.5
                 * @deprecated Use BasisSurface instead starting in 0.2.0.
                 */
                @BasisComponentDoc(
                    id = "legacy-widget",
                    family = "Foundation",
                    role = "None",
                    quickStartSample = "LegacyWidget()",
                )
                public class LegacyWidget
                """.trimIndent(),
            )

            val entries = ComponentExtractor(tempDir).extractAll(commit = "test-commit")
            val legacy = entries.first { it.id == "legacy-widget" }

            assertEquals("deprecated", legacy.lifecycle.status)
            assertEquals("0.1.5", legacy.lifecycle.addedIn)
            assertEquals("0.2.0", legacy.lifecycle.deprecatedIn)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}

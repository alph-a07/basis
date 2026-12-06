package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class ReferenceExtractorTest {

    @Test
    fun classifiesBasisSymbolsInternalAndWebSymbolsExternal() {
        val doc =
            ReferenceExtractor.extract(
                components = listOf(sampleComponentEntry()),
                modifiers = emptyList(),
                documents = sampleDocuments(),
                commit = "test-commit",
            )

        val bySymbol = doc.references.associateBy { it.symbol }

        assertEquals(ReferenceKind.Internal, bySymbol.getValue("BasisSurface").kind)
        assertEquals("/docs/components/basis-surface", bySymbol.getValue("BasisSurface").href)
        assertEquals("/docs/components/basis-surface/api", bySymbol.getValue("BasisSurfaceDefaults.shape").href)
        assertEquals(ReferenceKind.Internal, bySymbol.getValue("Balanced").kind)
        assertEquals(ReferenceKind.Internal, bySymbol.getValue("TypographyIdentity").kind)

        assertEquals(ReferenceKind.External, bySymbol.getValue("Shape").kind)
        assertTrue(bySymbol.getValue("Shape").href.startsWith("https://developer.android.com/"))
        assertEquals(ReferenceKind.External, bySymbol.getValue("Composable").kind)
        assertEquals(ReferenceKind.External, bySymbol.getValue("List").kind)
        assertTrue(bySymbol.getValue("List").href.startsWith("https://kotlinlang.org/"))
    }

    @Test
    fun failsWhenCrossSymbolReferenceOrApiTypeIsUnmapped() {
        val unmappedKdoc =
            mapOf(
                "intent.json" to
                    buildJsonObject {
                        put("summary", JsonPrimitive("See [MissingBasisType] for details."))
                    },
            )

        val kdocError =
            assertFailsWith<IllegalStateException> {
                ReferenceExtractor.extract(emptyList(), emptyList(), unmappedKdoc, "test-commit")
            }

        assertTrue(kdocError.message.orEmpty().contains("MissingBasisType"))

        val unmappedType =
            mapOf(
                "components.json" to
                    buildJsonObject {
                        put(
                            "parameters",
                            buildJsonArray {
                                add(
                                    buildJsonObject {
                                        put("name", "mystery")
                                        put("type", "MysteryComposeType?")

                                        put("description", "Plain text.")
                                    },
                                )
                            },
                        )
                    },
            )

        val typeError =
            assertFailsWith<IllegalStateException> {
                ReferenceExtractor.extract(emptyList(), emptyList(), unmappedType, "test-commit")
            }

        assertTrue(typeError.message.orEmpty().contains("MysteryComposeType"))
    }

    @Test
    fun validatesCurrentTrackedDocsDataWhenPresent() {
        val docsDataDir = File("docs/docs-data").takeIf { it.exists() } ?: File("../docs-data")
        if (!docsDataDir.exists()) return

        val doc = ReferenceExtractor.extractFromDirectory(docsDataDir, "test-commit")

        assertTrue(doc.references.isNotEmpty(), "Expected non-empty reference catalog")
        assertTrue(doc.references.any { it.kind == ReferenceKind.Internal })
        assertTrue(doc.references.any { it.kind == ReferenceKind.External })
    }

    private fun sampleDocuments(): Map<String, JsonObject> =
        mapOf(
            "components.json" to
                buildJsonObject {
                    put("schemaVersion", "0.2.0")
                    put("provenance", "generated")

                    put("source", buildJsonObject { put("commit", "test") })

                    put(
                        "components",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("id", "basis-surface")
                                    put("name", "BasisSurface")
                                    put(
                                        "summary",
                                        "Renders [BasisSurface] with [Modifier], [Shape], and [BasisTheme].",
                                    )
                                    put(
                                        "description",
                                        "Uses [SurfaceVariant] and clips child content to [shape].",
                                    )

                                    put("parameters", sampleParametersJson())
                                },
                            )
                        },
                    )
                },
        )

    private fun sampleParametersJson() =
        buildJsonArray {
            add(
                buildJsonObject {
                    put("name", "shape")
                    put("type", "Shape")
                    put("defaultValue", "BasisSurfaceDefaults.shape(variant)")

                    put("description", "Surface [Shape].")
                },
            )

            add(
                buildJsonObject {
                    put("name", "content")
                    put("type", "@Composable () -> Unit")

                    put("description", "Body content.")
                },
            )
        }

    private fun sampleComponentEntry(): ComponentDocEntry =
        ComponentDocEntry(
            id = "basis-surface",
            name = "BasisSurface",
            family = "surface",
            kind = "component",
            lifecycle = LifecycleDoc(status = "stable", addedIn = "0.1.0"),
            summary = "Surface",
            description = "Surface",
            packageName = "io.github.alph_a07.basis.components.surface",
            sourceUrl = "https://github.com/alph-a07/basis",
            overview = OverviewDoc(quickStartSample = "BasisSurface {}", anatomy = AnatomyDoc()),
            api =
                ApiDoc(
                    signatures =
                        listOf(
                            SignatureDoc(
                                name = "BasisSurface",
                                declaration = "fun BasisSurface()",
                                parameters =
                                    listOf(
                                        ParameterDoc(
                                            name = "shape",
                                            type = "Shape",
                                            defaultValue = "BasisSurfaceDefaults.shape(variant)",
                                            description = "Surface [Shape].",
                                            optional = true,
                                        ),
                                    ),
                                returnType = "Unit",
                                kdoc = "Surface composable.",
                            ),
                        ),
                ),
            overrides = OverridesDoc(universalFields = emptyList()),
            accessibility =
                AccessibilityDoc(
                    role = "None",
                    touchTarget = TouchTargetDoc(minWidthDp = 0, minHeightDp = 0),
                    reducedMotion = ReducedMotionDoc(respectsReducedMotion = true),
                    report = AccessibilityReport(checks = listOf("contrast")),
                ),
        )
}

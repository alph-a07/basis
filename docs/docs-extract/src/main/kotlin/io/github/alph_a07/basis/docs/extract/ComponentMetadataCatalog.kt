package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlinx.serialization.json.Json

/**
 * Registry of component anatomy, interaction states, and specimen galleries.
 */
internal object ComponentMetadataCatalog {

    fun buildAnatomy(id: String, projectRoot: File? = null): AnatomyDoc {
        val root = projectRoot ?: resolveProjectRoot(File("."))
        val anatomyFile = File(root, "docs/docs-site/public/assets/components/$id/anatomy.json")
        if (anatomyFile.exists()) {
            val jsonCodec = Json { ignoreUnknownKeys = true }
            val doc = jsonCodec.decodeFromString<AnatomyDoc>(anatomyFile.readText())

            return doc
        }

        return when (id) {
            "surface" -> buildSurfaceAnatomyFallback()
            else -> AnatomyDoc(parts = emptyList())
        }
    }

    private fun buildSurfaceAnatomyFallback(): AnatomyDoc =
        AnatomyDoc(
            parts = buildSurfacePartsFallback(),
            screenshot =
                ScreenshotSpec(
                    lightUrl = "/assets/components/surface/anatomy-light.png",
                    darkUrl = "/assets/components/surface/anatomy-dark.png",
                    width = 1080,
                    height = 720,
                ),
            bounds = buildSurfaceBoundsFallback(),
        )

    private fun buildSurfacePartsFallback(): List<PartDoc> =
        listOf(
            PartDoc(
                id = "container",
                name = "Container Shape & Fill",
                description = "Foundational surface canvas shaped by shape with background color fill.",
                optional = false,
                param = "shape",
            ),
            PartDoc(
                id = "border",
                name = "Perimeter Border",
                description = "Boundary stroke configured via border to frame and delineate the surface canvas.",
                optional = true,
                param = "border",
            ),
            PartDoc(
                id = "content",
                name = "Content Slot",
                description =
                    "Child composable slot mapped to the content parameter, " +
                        "automatically inheriting ambient LocalBasisContentColor.",
                optional = false,
                param = "content",
            ),
            PartDoc(
                id = "depth",
                name = "Elevation Depth",
                description = "Drop shadow and ambient elevation configured via depth to convey surface hierarchy.",
                optional = true,
                param = "depth",
            ),
        )

    private fun buildSurfaceBoundsFallback(): Map<String, GeometryRect> =
        mapOf(
            "container" to
                GeometryRect(
                    x = 190.0,
                    y = 233.0,
                    width = 700.0,
                    height = 255.0,
                    type = "box",
                    radius = 48.0,
                ),
            "border" to
                GeometryRect(
                    x = 945.0,
                    y = 285.0,
                    width = 0.0,
                    height = 0.0,
                    type = "arrow",
                    targetX = 890.0,
                    targetY = 285.0,
                ),
            "content" to
                GeometryRect(
                    x = 298.0,
                    y = 305.0,
                    width = 484.0,
                    height = 111.0,
                    type = "box",
                    radius = 10.0,
                ),
            "depth" to
                GeometryRect(
                    x = 540.0,
                    y = 560.0,
                    width = 0.0,
                    height = 0.0,
                    type = "arrow",
                    targetX = 540.0,
                    targetY = 502.0,
                ),
        )

    fun buildVariants(id: String): List<VariantDoc> =
        when (id) {
            "surface" ->
                listOf(
                    VariantDoc(
                        id = "default",
                        name = "Default",
                        description =
                            "Standard primary surface background resolving to BasisColorTokens.Surface.default " +
                                "without elevation shadow or boundary stroke.",
                    ),
                    VariantDoc(
                        id = "elevated",
                        name = "Elevated",
                        description =
                            "Raised surface resolving to BasisColorTokens.Surface.raised with " +
                                "BasisDepthTokens.raised drop shadow, used for cards, sheets, and modal dialogs.",
                    ),
                    VariantDoc(
                        id = "recessed",
                        name = "Recessed",
                        description =
                            "Sunken surface resolving to BasisColorTokens.Surface.dim, inset into the background " +
                                "to visually group subordinate content or form input wells.",
                    ),
                    VariantDoc(
                        id = "outlined",
                        name = "Outlined",
                        description =
                            "Bounded surface resolving to BasisColorTokens.Surface.default with a 1dp subtle " +
                                "boundary stroke (BasisBorderTokens.subtle), without elevation shadow.",
                    ),
                    VariantDoc(
                        id = "inverse",
                        name = "Inverse",
                        description =
                            "High-contrast inverted surface resolving to BasisColorTokens.Surface.inverse " +
                                "paired with BasisColorTokens.Text.inverse, used for snackbars and banners.",
                    ),
                )
            else -> emptyList()
        }

    fun buildStates(id: String): List<StateDoc> =
        when (id) {
            "surface" ->
                listOf(
                    StateDoc(
                        id = "resting",
                        name = "Resting",
                        description =
                            "Default visual presentation state. BasisSurface is a structural layout primitive; " +
                                "apply Modifier.basisClickable or Modifier.basisSelectable for interaction feedback.",
                    ),
                )
            else -> emptyList()
        }

    fun buildOverrides(id: String): OverridesDoc =
        when (id) {
            "surface" ->
                OverridesDoc(
                    universalFields = listOf("surface", "content", "border", "radius", "depth"),
                    extraFamily = "Surface",
                    matrix = emptyList(),
                )
            else -> OverridesDoc()
        }

    @Suppress("UnusedParameter")
    fun buildGallery(id: String): List<GalleryEntry> = emptyList()
}

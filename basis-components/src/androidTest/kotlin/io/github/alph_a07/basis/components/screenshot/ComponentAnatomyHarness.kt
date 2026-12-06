package io.github.alph_a07.basis.components.screenshot

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alph_a07.basis.components.theme.BasisTheme
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Foundational reusable test harness for capturing canonical, device-independent component screenshots
 * and generating anatomy metadata.
 *
 * Normalizes all captures to a canonical 1080x720 canvas so outputs remain deterministic and identical
 * regardless of the physical screen density or screen size of the execution device.
 *
 * @property composeRule The Compose test rule executing the test.
 */
public class ComponentAnatomyHarness(
    private val composeRule: ComposeContentTestRule,
) {
    public companion object {
        /** Canonical documentation image width in pixels. */
        public const val CANONICAL_WIDTH: Int = 1080

        /** Canonical documentation image height in pixels. */
        public const val CANONICAL_HEIGHT: Int = 720

        /** Standard stage height in dp ensuring consistency across all form factors. */
        public val DEFAULT_STAGE_HEIGHT: Dp = 240.dp
    }

    /**
     * Captures light and dark mode screenshots, computes canonical part bounds, and saves anatomy assets.
     *
     * @param componentId Unique component slug (e.g. "surface").
     * @param parts List of declarative anatomy part specifications.
     * @param stageHeight Height of the specimen preview stage in dp.
     * @param content Composable specimen content to render inside the themed stage.
     */
    public fun captureAnatomy(
        componentId: String,
        parts: List<AnatomyPartSpec>,
        stageHeight: Dp = DEFAULT_STAGE_HEIGHT,
        content: @Composable () -> Unit,
    ) {
        val stageTag = "BasisAnatomyStage_$componentId"
        var isDarkTheme by mutableStateOf(false)

        composeRule.setContent {
            BasisTheme(
                intent = BasisIntent(identity = IdentityIntent(deriveColors = false)),
                useDarkTheme = isDarkTheme,
            ) {
                Box(
                    modifier =
                        Modifier
                            .testTag(stageTag)
                            .fillMaxWidth()
                            .height(stageHeight)
                            .background(BasisTheme.colors.surface.default),
                    contentAlignment = Alignment.Center,
                ) {
                    content()
                }
            }
        }
        composeRule.waitForIdle()

        val stageBounds = composeRule.onNodeWithTag(stageTag).fetchSemanticsNode().boundsInRoot
        val scaleX = CANONICAL_WIDTH.toDouble() / stageBounds.width
        val scaleY = CANONICAL_HEIGHT.toDouble() / stageBounds.height
        val density = composeRule.density

        val rawLight = composeRule.onNodeWithTag(stageTag).captureToImage().asAndroidBitmap()
        val canonicalLight = Bitmap.createScaledBitmap(rawLight, CANONICAL_WIDTH, CANONICAL_HEIGHT, true)
        saveBitmap(canonicalLight, componentId, "anatomy-light.png")

        isDarkTheme = true
        composeRule.waitForIdle()

        val rawDark = composeRule.onNodeWithTag(stageTag).captureToImage().asAndroidBitmap()
        val canonicalDark = Bitmap.createScaledBitmap(rawDark, CANONICAL_WIDTH, CANONICAL_HEIGHT, true)
        saveBitmap(canonicalDark, componentId, "anatomy-dark.png")

        val boundsJson = computeBoundsJson(parts, stageBounds, scaleX, scaleY, density)
        val anatomyJson = buildAnatomyDocumentJson(parts, componentId, boundsJson)

        saveBytes(anatomyJson.toByteArray(Charsets.UTF_8), componentId, "anatomy.json")
    }

    private fun computeBoundsJson(
        parts: List<AnatomyPartSpec>,
        stageBounds: Rect,
        scaleX: Double,
        scaleY: Double,
        density: Density,
    ): String {
        val boundsEntries =
            parts.mapNotNull { part ->
                when (part.type) {
                    AnatomyPartType.Box -> computeBoxEntry(part, stageBounds, scaleX, scaleY, density)
                    AnatomyPartType.Arrow -> computeArrowEntry(part, stageBounds, scaleX, scaleY, density)
                }
            }

        return "{\n" + boundsEntries.joinToString(",\n") + "\n}"
    }

    private fun computeBoxEntry(
        part: AnatomyPartSpec,
        stageBounds: Rect,
        scaleX: Double,
        scaleY: Double,
        density: Density,
    ): String? =
        try {
            val nodeBounds = composeRule.onNodeWithTag(part.tag).fetchSemanticsNode().boundsInRoot
            val relX = (nodeBounds.left - stageBounds.left) * scaleX
            val relY = (nodeBounds.top - stageBounds.top) * scaleY
            val width = nodeBounds.width * scaleX
            val height = nodeBounds.height * scaleY
            val radius = with(density) { part.cornerRadiusDp.toPx() } * scaleX

            """
            |    "${part.id}": {
            |      "x": $relX,
            |      "y": $relY,
            |      "width": $width,
            |      "height": $height,
            |      "type": "box",
            |      "radius": $radius
            |    }
            """.trimMargin()
        } catch (_: Exception) {
            null
        }

    private fun computeArrowEntry(
        part: AnatomyPartSpec,
        stageBounds: Rect,
        scaleX: Double,
        scaleY: Double,
        density: Density,
    ): String? =
        try {
            val anchorBounds = composeRule.onNodeWithTag(part.tag).fetchSemanticsNode().boundsInRoot
            val context =
                ArrowCalculationContext(
                    relX = anchorBounds.left - stageBounds.left,
                    relY = anchorBounds.top - stageBounds.top,
                    anchorBounds = anchorBounds,
                    targetOffsetPx = with(density) { part.arrowTargetOffsetDp.toPx() },
                    badgeOffsetPx = with(density) { part.arrowBadgeOffsetDp.toPx() },
                    density = density,
                )

            val points = resolveArrowPoints(part.arrowDirection, context)
            val targetX = points.targetX * scaleX
            val targetY = points.targetY * scaleY
            val badgeX = points.badgeX * scaleX
            val badgeY = points.badgeY * scaleY

            """
            |    "${part.id}": {
            |      "x": $badgeX,
            |      "y": $badgeY,
            |      "width": 0.0,
            |      "height": 0.0,
            |      "type": "arrow",
            |      "targetX": $targetX,
            |      "targetY": $targetY
            |    }
            """.trimMargin()
        } catch (_: Exception) {
            null
        }

    private fun resolveArrowPoints(
        direction: ArrowDirection,
        context: ArrowCalculationContext,
    ): ArrowPoints =
        when (direction) {
            ArrowDirection.Right -> {
                val tX = context.relX + context.anchorBounds.width + context.targetOffsetPx
                val tY = context.relY + with(context.density) { 36.dp.toPx() }

                ArrowPoints(tX, tY, tX + context.badgeOffsetPx, tY)
            }
            ArrowDirection.Bottom -> {
                val tX = context.relX + context.anchorBounds.width / 2.0f
                val tY = context.relY + context.anchorBounds.height + context.targetOffsetPx

                ArrowPoints(tX, tY, tX, tY + context.badgeOffsetPx)
            }
            ArrowDirection.Top -> {
                val tX = context.relX + context.anchorBounds.width / 2.0f
                val tY = context.relY - context.targetOffsetPx

                ArrowPoints(tX, tY, tX, tY - context.badgeOffsetPx)
            }
            ArrowDirection.Left -> {
                val tX = context.relX - context.targetOffsetPx
                val tY = context.relY + with(context.density) { 36.dp.toPx() }

                ArrowPoints(tX, tY, tX - context.badgeOffsetPx, tY)
            }
        }

    private fun buildAnatomyDocumentJson(
        parts: List<AnatomyPartSpec>,
        componentId: String,
        boundsJson: String,
    ): String {
        val partsJson = buildPartsListJson(parts)

        return """
        {
          "parts": $partsJson,
          "screenshot": {
            "lightUrl": "/assets/components/$componentId/anatomy-light.png",
            "darkUrl": "/assets/components/$componentId/anatomy-dark.png",
            "width": $CANONICAL_WIDTH,
            "height": $CANONICAL_HEIGHT
          },
          "bounds": $boundsJson
        }
        """.trimIndent()
    }

    private fun buildPartsListJson(parts: List<AnatomyPartSpec>): String {
        val entries =
            parts.map { part ->
                val paramLine = if (part.param != null) ",\n    \"param\": \"${part.param}\"" else ""

                """
                |  {
                |    "id": "${part.id}",
                |    "name": "${part.name}",
                |    "description": "${part.description}",
                |    "optional": ${part.optional}$paramLine
                |  }
                """.trimMargin()
            }

        return "[\n" + entries.joinToString(",\n") + "\n]"
    }

    private fun saveBitmap(bitmap: Bitmap, componentId: String, fileName: String) {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)

        saveBytes(stream.toByteArray(), componentId, fileName)
    }

    private fun saveBytes(bytes: ByteArray, componentId: String, fileName: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val targetDir = File("/sdcard/Download/screenshots/$componentId")
        targetDir.mkdirs()
        val targetFile = File(targetDir, fileName)

        try {
            FileOutputStream(targetFile).use { it.write(bytes) }
        } catch (_: Exception) {
            val context = instrumentation.targetContext
            val localDir = File(context.filesDir, "screenshots/$componentId")
            localDir.mkdirs()
            val localFile = File(localDir, fileName)
            FileOutputStream(localFile).use { it.write(bytes) }

            try {
                instrumentation.uiAutomation.executeShellCommand(
                    "mkdir -p /sdcard/Download/screenshots/$componentId",
                ).close()

                instrumentation.uiAutomation.executeShellCommand(
                    "cp ${localFile.absolutePath} ${targetFile.absolutePath}",
                ).close()
            } catch (_: Exception) {
                // Ignore fallback failure
            }
        }
    }

    private data class ArrowCalculationContext(
        val relX: Float,
        val relY: Float,
        val anchorBounds: Rect,
        val targetOffsetPx: Float,
        val badgeOffsetPx: Float,
        val density: Density,
    )

    private data class ArrowPoints(
        val targetX: Float,
        val targetY: Float,
        val badgeX: Float,
        val badgeY: Float,
    )
}

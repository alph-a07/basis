package io.github.alph_a07.basis.components.surface

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alph_a07.basis.components.screenshot.AnatomyPartSpec
import io.github.alph_a07.basis.components.screenshot.AnatomyPartType
import io.github.alph_a07.basis.components.screenshot.ArrowDirection
import io.github.alph_a07.basis.components.screenshot.ComponentAnatomyHarness
import io.github.alph_a07.basis.components.theme.BasisTheme
import io.github.alph_a07.basis.components.theme.locals.LocalBasisContentColor
import org.junit.Rule
import org.junit.Test

/**
 * On-device instrumentation screenshot capturing test for [BasisSurface] anatomy visualization.
 */
class BasisSurfaceScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun captureSurfaceAnatomy_lightAndDark() {
        val harness = ComponentAnatomyHarness(composeRule)

        harness.captureAnatomy(
            componentId = "surface",
            parts =
                listOf(
                    AnatomyPartSpec(
                        id = "container",
                        name = "Container Shape & Fill",
                        description = "Foundational surface canvas shaped by shape with background color fill.",
                        tag = "surface_container",
                        param = "shape",
                        optional = false,
                        type = AnatomyPartType.Box,
                        cornerRadiusDp = 16.dp,
                    ),
                    AnatomyPartSpec(
                        id = "border",
                        name = "Perimeter Border",
                        description =
                            "Boundary stroke configured via border to frame and delineate the surface canvas.",
                        tag = "surface_container",
                        arrowDirection = ArrowDirection.Right,
                        param = "border",
                        optional = true,
                        type = AnatomyPartType.Arrow,
                        arrowBadgeOffsetDp = 18.dp,
                    ),
                    AnatomyPartSpec(
                        id = "content",
                        name = "Content Slot",
                        description =
                            "Child composable slot mapped to the content parameter, " +
                                "automatically inheriting ambient LocalBasisContentColor.",
                        tag = "surface_content",
                        param = "content",
                        optional = false,
                        type = AnatomyPartType.Box,
                        cornerRadiusDp = 4.dp,
                    ),
                    AnatomyPartSpec(
                        id = "depth",
                        name = "Elevation Depth",
                        description =
                            "Drop shadow and ambient elevation configured via depth to convey surface hierarchy.",
                        tag = "surface_container",
                        arrowDirection = ArrowDirection.Bottom,
                        param = "depth",
                        optional = true,
                        type = AnatomyPartType.Arrow,
                        arrowTargetOffsetDp = 5.dp,
                        arrowBadgeOffsetDp = 18.dp,
                    ),
                ),
        ) {
            SurfaceSpecimen()
        }
    }

    @Composable
    private fun SurfaceSpecimen() {
        BasisSurface(
            modifier = Modifier.testTag("surface_container"),
            variant = SurfaceVariant.Elevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BasisTheme.colors.border.default),
            depth = BasisTheme.depth.level3,
        ) {
            Box(modifier = Modifier.padding(horizontal = 36.dp, vertical = 24.dp)) {
                Column(
                    modifier = Modifier.testTag("surface_content"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BasicText(
                        text = "Elevated Surface",
                        style =
                            TextStyle(
                                color = LocalBasisContentColor.current,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    BasicText(
                        text = "Foundational surface container",
                        style =
                            TextStyle(
                                color = LocalBasisContentColor.current.copy(alpha = 0.7f),
                                fontSize = 13.sp,
                            ),
                    )
                }
            }
        }
    }
}

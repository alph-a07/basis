package io.github.alph_a07.basis.components.surface

import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.alph_a07.basis.components.theme.BasisTheme
import io.github.alph_a07.basis.components.theme.locals.LocalBasisContentColor
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverride
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.UniversalStylePatch
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import org.junit.Rule
import org.junit.Test

/**
 * Instrumentation UI tests for [BasisSurface].
 */
class BasisSurfaceAndroidTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun basisSurface_rendersContentSlot() {
        composeRule.setContent {
            BasisTheme {
                BasisSurface {
                    BasicText(
                        text = "Surface Content",
                        modifier = Modifier.testTag("surface_text"),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("surface_text").assertIsDisplayed()
    }

    @Test
    fun basisSurface_propagatesContentColor_default() {
        var observedColor: Color? = null
        var expectedColor: Color? = null

        composeRule.setContent {
            BasisTheme {
                expectedColor = BasisTheme.colors.content.default

                BasisSurface(variant = SurfaceVariant.Default) {
                    observedColor = LocalBasisContentColor.current
                }
            }
        }

        assertNotNull(expectedColor)
        assertEquals(expectedColor, observedColor)
    }

    @Test
    fun basisSurface_propagatesContentColor_inverse() {
        var observedColor: Color? = null
        var expectedColor: Color? = null

        composeRule.setContent {
            BasisTheme {
                expectedColor = BasisTheme.colors.content.inverse

                BasisSurface(variant = SurfaceVariant.Inverse) {
                    observedColor = LocalBasisContentColor.current
                }
            }
        }

        assertNotNull(expectedColor)
        assertEquals(expectedColor, observedColor)
    }

    @Test
    fun basisSurface_allVariants_composeSuccessfully() {
        composeRule.setContent {
            BasisTheme {
                SurfaceVariant.entries.forEach { variant ->
                    BasisSurface(variant = variant) {
                        BasicText("Variant: $variant")
                    }
                }
            }
        }

        composeRule.waitForIdle()
    }

    @Test
    fun basisSurface_withThemeOverrides_overridesContentColor() {
        var observedColor: Color? = null
        var expectedOverrideColor: Color? = null

        val overrides =
            ComponentOverrides(
                byComponent =
                    mapOf(
                        ComponentId.Surface to
                            ComponentOverride(
                                all =
                                    ComponentStylePatch(
                                        universal =
                                            UniversalStylePatch(
                                                content = ColorTokenPath.ContentInverse,
                                            ),
                                    ),
                            ),
                    ),
            )

        composeRule.setContent {
            BasisTheme(
                intent = BasisIntent(control = ControlIntent(components = overrides)),
            ) {
                expectedOverrideColor = BasisTheme.colors.content.inverse

                BasisSurface(variant = SurfaceVariant.Default) {
                    observedColor = LocalBasisContentColor.current
                }
            }
        }

        assertNotNull(expectedOverrideColor)
        assertEquals(expectedOverrideColor, observedColor)
    }
}

package io.github.alph_a07.basis.components.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.font.FontFamily
import io.github.alph_a07.basis.components.theme.conversion.toBasisColorLocals
import io.github.alph_a07.basis.components.theme.font.FontFamilyRegistry
import io.github.alph_a07.basis.components.theme.font.fontRegistry
import io.github.alph_a07.basis.components.theme.locals.BasisColorLocals
import io.github.alph_a07.basis.components.theme.locals.BasisTypographyLocals
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.controls.ModeControl
import io.github.alph_a07.basis.theme.resolution.report.ResolutionReport
import io.github.alph_a07.basis.theme.resolution.resolve
import io.github.alph_a07.basis.theme.tokens.typography.CustomFontKey
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test

/** Instrumentation smoke tests for `BasisTheme` ambient enforcement and mode selection. */
class BasisThemeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun requireAmbient_outsideBasisTheme_throwsIllegalStateException() {
        val caught =
            runCatching {
                composeRule.setContent {
                    readThemeOutside()
                }
            }.exceptionOrNull()

        assertNotNull(caught, "Expected IllegalStateException when reading BasisTheme outside its block")
        val isExpectedException = caught is IllegalStateException || caught.cause is IllegalStateException
        assertTrue(isExpectedException, "Expected IllegalStateException, got: $caught")
        val message = (caught as? IllegalStateException)?.message ?: caught.cause?.message
        assertNotNull(message, "Error message should not be null")

        assertTrue(message.contains("BasisTheme"), "Error message should mention BasisTheme, was: $message")
    }

    @Test
    fun requireAmbient_insideBasisTheme_doesNotThrow() {
        var ambient: BasisThemeAmbient? = null

        composeRule.setContent {
            BasisTheme(intent = BasisIntent(), useDarkTheme = false) {
                ambient = BasisTheme.current
            }
        }

        assertNotNull(ambient, "BasisThemeAmbient must be non-null inside BasisTheme")
    }

    @Test
    fun basisThemePairOverload_lightMode_selectsLightTree() {
        val pair = resolve(BasisIntent())
        var ambient: BasisThemeAmbient? = null

        composeRule.setContent {
            BasisTheme(pair = pair, useDarkTheme = false) {
                ambient = BasisTheme.current
            }
        }

        assertNotNull(ambient)
        assertNotNull(pair.light)
        assertEquals(
            pair.light!!.color.toBasisColorLocals(),
            ambient.colors,
            "Light tree must be selected when useDarkTheme = false",
        )
    }

    @Test
    fun basisThemePairOverload_darkMode_selectsDarkTree() {
        val pair = resolve(BasisIntent())
        var ambient: BasisThemeAmbient? = null

        composeRule.setContent {
            BasisTheme(pair = pair, useDarkTheme = true) {
                ambient = BasisTheme.current
            }
        }

        assertNotNull(ambient)
        assertNotNull(pair.dark)
        assertEquals(
            pair.dark!!.color.toBasisColorLocals(),
            ambient.colors,
            "Dark tree must be selected when useDarkTheme = true",
        )
    }

    @Test
    fun basisTheme_defaultArguments_providesNonNullAmbient() {
        var ambient: BasisThemeAmbient? = null

        composeRule.setContent {
            BasisTheme {
                ambient = BasisTheme.current
            }
        }

        assertNotNull(ambient, "BasisThemeAmbient must be non-null with default arguments")
    }

    @Test
    fun basisThemePairOverload_lightOnlyPairWithDarkRequested_fallsBackToLight() {
        val intent =
            BasisIntent(
                control =
                    ControlIntent(
                        mode = ModeControl(targets = setOf(ThemeMode.Light)),
                    ),
            )
        val pair = resolve(intent)
        var ambient: BasisThemeAmbient? = null

        composeRule.setContent {
            BasisTheme(pair = pair, useDarkTheme = true) {
                ambient = BasisTheme.current
            }
        }

        assertNotNull(ambient)
        assertEquals(
            pair.light!!.color.toBasisColorLocals(),
            ambient.colors,
            "Must fallback to Light when dark is not available",
        )
    }

    @Test
    fun basisThemePairOverload_darkOnlyPairWithLightRequested_fallsBackToDark() {
        val intent =
            BasisIntent(
                control =
                    ControlIntent(
                        mode = ModeControl(targets = setOf(ThemeMode.Dark)),
                    ),
            )
        val pair = resolve(intent)
        var ambient: BasisThemeAmbient? = null

        composeRule.setContent {
            BasisTheme(pair = pair, useDarkTheme = false) {
                ambient = BasisTheme.current
            }
        }

        assertNotNull(ambient)
        assertEquals(
            pair.dark!!.color.toBasisColorLocals(),
            ambient.colors,
            "Must fallback to Dark when light is not available",
        )
    }

    @Test
    fun basisTheme_withReport_exposesDiagnostics() {
        val pair = resolve(BasisIntent())
        var accessorReport: ResolutionReport? = null

        composeRule.setContent {
            BasisTheme(theme = pair.light!!, report = pair.report) {
                accessorReport = BasisTheme.diagnostics?.report
            }
        }

        assertEquals(pair.report, accessorReport, "Diagnostics must expose the forwarded report")
    }

    @Test
    fun basisTheme_withoutReport_reportIsNull() {
        val pair = resolve(BasisIntent())
        var accessorReport: ResolutionReport? = pair.report

        composeRule.setContent {
            BasisTheme(theme = pair.light!!) {
                accessorReport = BasisTheme.diagnostics?.report
            }
        }

        assertEquals(null, accessorReport, "Diagnostics report must be null when not provided")
    }

    @Test
    fun basisThemePair_forwardsReport() {
        val pair = resolve(BasisIntent())
        var reportedViaAccessor: ResolutionReport? = null

        composeRule.setContent {
            BasisTheme(pair = pair, useDarkTheme = false) {
                reportedViaAccessor = BasisTheme.diagnostics?.report
            }
        }

        assertNotNull(reportedViaAccessor, "Report must be forwarded by pair overload")
        assertEquals(pair.report, reportedViaAccessor)
    }

    @Test
    fun nestedBasisTheme_replacesAmbientForSubtree() {
        val pair = resolve(BasisIntent())
        var outerColorsBefore: BasisColorLocals? = null
        var innerColors: BasisColorLocals? = null
        var outerColorsAfter: BasisColorLocals? = null

        composeRule.setContent {
            BasisTheme(theme = pair.light!!) {
                outerColorsBefore = BasisTheme.current.colors

                BasisTheme(theme = pair.dark!!) {
                    innerColors = BasisTheme.current.colors
                }

                outerColorsAfter = BasisTheme.current.colors
            }
        }

        val lightColors = pair.light!!.color.toBasisColorLocals()
        val darkColors = pair.dark!!.color.toBasisColorLocals()
        assertEquals(lightColors, outerColorsBefore, "Outer ambient must be light before inner block")
        assertEquals(darkColors, innerColors, "Inner ambient must be replaced by dark")
        assertEquals(lightColors, outerColorsAfter, "Outer ambient must remain light after inner block")
    }

    @Test
    fun basisTheme_accessors_returnNonNullValues() {
        var colors: BasisColorLocals? = null
        var typography: BasisTypographyLocals? = null

        composeRule.setContent {
            BasisTheme(intent = BasisIntent(), useDarkTheme = false) {
                colors = BasisTheme.colors

                typography = BasisTheme.typography
            }
        }

        assertNotNull(colors, "BasisTheme.colors must be accessible inside BasisTheme")
        assertNotNull(typography, "BasisTheme.typography must be accessible inside BasisTheme")
    }

    @Test
    fun basisTheme_unregisteredCustomFont_failsFastAtThemeEntry() {
        val customKey = CustomFontKey("unregistered-font")
        val baseTheme = resolve(BasisIntent()).light!!
        val themeWithCustomFont =
            baseTheme.copy(
                typography =
                    baseTheme.typography.copy(
                        content =
                            baseTheme.typography.content.copy(
                                level1 =
                                    baseTheme.typography.content.level1.copy(
                                        family = FontFamilyRef.Custom(customKey),
                                    ),
                            ),
                    ),
            )
        val caught =
            runCatching {
                composeRule.setContent {
                    BasisTheme(theme = themeWithCustomFont, fontRegistry = FontFamilyRegistry.Empty) {
                        // content
                    }
                }
            }.exceptionOrNull()

        assertNotNull(caught, "Expected failure when custom font key is unregistered")
        val isExpectedException = caught is IllegalStateException || caught.cause is IllegalStateException
        assertTrue(isExpectedException, "Expected IllegalStateException, got: $caught")
        val message = (caught as? IllegalStateException)?.message ?: caught.cause?.message
        assertNotNull(message, "Error message should not be null")

        assertTrue(
            message.contains("unregistered-font"),
            "Error message should mention the unregistered key, was: $message",
        )
    }

    @Test
    fun basisTheme_registeredCustomFont_resolvesWithoutError() {
        val customKey = CustomFontKey("registered-font")
        val baseTheme = resolve(BasisIntent()).light!!
        val themeWithCustomFont =
            baseTheme.copy(
                typography =
                    baseTheme.typography.copy(
                        content =
                            baseTheme.typography.content.copy(
                                level1 =
                                    baseTheme.typography.content.level1.copy(
                                        family = FontFamilyRef.Custom(customKey),
                                    ),
                            ),
                    ),
            )
        val registry =
            fontRegistry {
                register(customKey, FontFamily.Monospace)
            }
        var ambient: BasisThemeAmbient? = null

        composeRule.setContent {
            BasisTheme(theme = themeWithCustomFont, fontRegistry = registry) {
                ambient = BasisTheme.current
            }
        }

        assertNotNull(ambient)
        assertEquals(FontFamily.Monospace, ambient.typography.content.level1.fontFamily)
    }

    @Test
    fun basisThemeAccessors_outsideBasisTheme_throwIllegalStateException() {
        val caught =
            runCatching {
                composeRule.setContent {
                    BasisTheme.colors
                }
            }.exceptionOrNull()

        assertNotNull(caught)
        val isExpectedException = caught is IllegalStateException || caught.cause is IllegalStateException

        assertTrue(isExpectedException, "Expected IllegalStateException, got: $caught")
        val message = (caught as? IllegalStateException)?.message ?: caught.cause?.message
        assertNotNull(message)
        assertTrue(message.contains("BasisTheme"), "Error message should mention BasisTheme, was: $message")
    }

    @Test
    fun basisThemeConstraints_outsideBasisTheme_throwsIllegalStateException() {
        val caught =
            runCatching {
                composeRule.setContent {
                    BasisTheme.constraints
                }
            }.exceptionOrNull()

        assertNotNull(caught)
        val isExpectedException = caught is IllegalStateException || caught.cause is IllegalStateException

        assertTrue(isExpectedException, "Expected IllegalStateException, got: $caught")
    }

    @Test
    fun composableWithoutTheme_throwsIllegalStateException() {
        val caught =
            runCatching {
                composeRule.setContent {
                    SampleThemedComponent()
                }
            }.exceptionOrNull()

        assertNotNull(caught, "Composable reading BasisTheme must throw when invoked outside BasisTheme")
        val isExpectedException = caught is IllegalStateException || caught.cause is IllegalStateException

        assertTrue(isExpectedException, "Expected IllegalStateException, got: $caught")
        val message = (caught as? IllegalStateException)?.message ?: caught.cause?.message
        assertNotNull(message)

        assertTrue(message.contains("BasisTheme"), "Error message should mention BasisTheme, was: $message")
    }

    @Test
    fun composableWithTheme_doesNotThrow() {
        composeRule.setContent {
            BasisTheme {
                SampleThemedComponent()
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun readThemeOutside(): BasisThemeAmbient = requireAmbient()

@Composable
private fun SampleThemedComponent() {
    val surfaceColor = BasisTheme.colors.surface.default
    val bodyStyle = BasisTheme.typography.content.level1
    val padding = BasisTheme.spacing.level2

    assertNotNull(surfaceColor)
    assertNotNull(bodyStyle)
    assertNotNull(padding)
}

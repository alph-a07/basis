package io.github.alph_a07.basis.theme.intent

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideMode
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import io.github.alph_a07.basis.theme.interchange.ThemeInterchange
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TokenOverridesParityTest {

    @Test
    fun typedSpacingBuildPopulatesPathsMap() {
        val overrides =
            TokenOverrides.build {
                spacing(SpacingTokenPath.Level1, DpValue(12f))
            }

        assertTrue(overrides.paths.containsKey("spacing.level1"))
        assertEquals(OverrideValue.Dp(DpValue(12f)), overrides.paths["spacing.level1"])
    }

    @Test
    fun typedColorBuildPopulatesPathsMap() {
        val color = Oklch(0.5f, 0.1f, 200f)
        val overrides =
            TokenOverrides.build {
                color(ColorTokenPath.SurfaceDefault, OverrideMode.Both(color))
            }

        assertTrue(overrides.paths.containsKey("color.surface.default"))
        assertEquals(OverrideValue.Color(OverrideMode.Both(color)), overrides.paths["color.surface.default"])
    }

    @Test
    fun roundTripPreservesPathsPopulatedFromBuild() {
        val original =
            BasisIntent(
                control =
                    ControlIntent(
                        tokens =
                            TokenOverrides.build {
                                spacing(SpacingTokenPath.Level4, DpValue(24f))
                            },
                    ),
            )

        val json = ThemeInterchange.encodeIntent(original)
        val decoded = ThemeInterchange.decodeIntent(json)

        val tokens = decoded.control?.tokens
        assertNotNull(tokens)
        assertEquals(OverrideValue.Dp(DpValue(24f)), tokens.paths["spacing.level4"])
    }

    @Test
    fun laterEntryWinsWhenScopeRecordsSamePathTwice() {
        val overrides =
            TokenOverrides.build {
                spacing(SpacingTokenPath.Level1, DpValue(12f))

                spacing(SpacingTokenPath.Level1, DpValue(20f))
            }

        assertEquals(OverrideValue.Dp(DpValue(20f)), overrides.paths["spacing.level1"])
    }
}

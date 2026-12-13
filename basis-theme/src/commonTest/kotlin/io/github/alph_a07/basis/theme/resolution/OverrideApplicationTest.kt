package io.github.alph_a07.basis.theme.resolution

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.toOklchOrNull
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideMode
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Path override application for mode-scoped color intake, depth scoping, and float rejection. */
class OverrideApplicationTest {

    @Test
    fun colorSpecHexOverrideMatchesOklchOverride() {
        val hexIntent =
            BasisIntent(
                control =
                    ControlIntent(
                        tokens =
                            TokenOverrides.fromPaths(
                                "color.surface.default" to
                                    OverrideValue.Color(ColorSpec.Hex("#6750A4")),
                            ),
                    ),
            )
        val oklch = ColorSpec.Hex("#6750A4").toOklchOrNull()
        assertNotNull(oklch)
        val oklchIntent =
            BasisIntent(
                control =
                    ControlIntent(
                        tokens =
                            TokenOverrides.fromPaths("color.surface.default" to OverrideValue.Color(oklch)),
                    ),
            )

        assertEquals(resolve(oklchIntent).light?.color, resolve(hexIntent).light?.color)
    }

    @Test
    fun malformedColorOverrideIsRejectedWithoutLocking() {
        val intent =
            BasisIntent(
                control =
                    ControlIntent(
                        tokens =
                            TokenOverrides.fromPaths(
                                "color.surface.default" to OverrideValue.Color(ColorSpec.Hex("junk")),
                            ),
                    ),
            )

        val pair = resolve(intent)

        assertEquals(resolve(BasisIntent()).light?.color?.surface?.default, pair.light?.color?.surface?.default)
        assertEquals(
            ReportStatus.Rejected,
            pair.report.entries.first { it.path == "color.surface.default" }.status,
        )
    }

    @Test
    fun depthOverrideScopesPerMode() {
        val spec =
            DepthSpec(
                elevation = DpValue(9f),
                shadowAlpha = 0.3f,
                shadowBlur = DpValue(20f),
                shadowYOffset = DpValue(3f),
            )
        val intent =
            BasisIntent(
                control =
                    ControlIntent(
                        tokens =
                            TokenOverrides.fromPaths(
                                "depth.level4" to
                                    OverrideValue.Depth(
                                        OverrideMode.LightOnly(
                                            spec,
                                        ),
                                    ),
                            ),
                    ),
            )

        val pair = resolve(intent)
        val plain = resolve(BasisIntent())

        assertEquals(spec, pair.light?.depth?.level4)
        assertEquals(plain.dark?.depth?.level4, pair.dark?.depth?.level4)
    }

    @Test
    fun floatOverrideWithoutConsumerIsRejected() {
        val intent =
            BasisIntent(
                control =
                    ControlIntent(
                        tokens =
                            TokenOverrides.fromPaths("spacing.level1" to OverrideValue.Float(0.5f)),
                    ),
            )

        val pair = resolve(intent)

        assertEquals(resolve(BasisIntent()).light?.spacing, pair.light?.spacing)
        assertEquals(
            ReportStatus.Rejected,
            pair.report.entries.first { it.path == "spacing.level1" }.status,
        )
    }
}

package io.github.alph_a07.basis.components.surface

import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentExtraPatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverride
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.UniversalStylePatch
import io.github.alph_a07.basis.theme.resolution.component.resolveComponentStyle
import io.github.alph_a07.basis.theme.resolution.resolve
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath
import io.github.alph_a07.basis.theme.tokens.core.resolveIn
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.Test

/**
 * Unit tests for [BasisSurface] and [SurfaceVariant].
 */
class BasisSurfaceTest {

    private val resolvedTheme = resolve(BasisIntent()).light!!

    @Test
    fun surfaceVariant_allVariantsExposed() {
        val expected =
            listOf(
                SurfaceVariant.Default,
                SurfaceVariant.Elevated,
                SurfaceVariant.Recessed,
                SurfaceVariant.Outlined,
                SurfaceVariant.Inverse,
            )

        assertEquals(expected, SurfaceVariant.entries)
    }

    @Test
    fun surfaceVariant_namesAndContractsMatchExpected() {
        assertEquals("Default", SurfaceVariant.Default.name)
        assertEquals("Elevated", SurfaceVariant.Elevated.name)
        assertEquals("Recessed", SurfaceVariant.Recessed.name)
        assertEquals("Outlined", SurfaceVariant.Outlined.name)
        assertEquals("Inverse", SurfaceVariant.Inverse.name)
    }

    @Test
    fun surfaceStyleResolution_withOverrides_resolvesUniversalAndExtra() {
        val surfaceExtra =
            ComponentExtraPatch.Surface(
                depth = DepthTokenPath.Level2,
                borderWidth = SpacingTokenPath.Level3,
            )
        val universalPatch =
            UniversalStylePatch(
                surface = ColorTokenPath.SurfaceElevated,
                content = ColorTokenPath.ContentDefault,
                radius = RadiusTokenPath.Level4,
            )
        val overrides =
            ComponentOverrides(
                byComponent =
                    mapOf(
                        ComponentId.Surface to
                            ComponentOverride(
                                all =
                                    ComponentStylePatch(
                                        universal = universalPatch,
                                        extra = surfaceExtra,
                                    ),
                            ),
                    ),
            )

        val resolved =
            resolveComponentStyle(
                id = ComponentId.Surface,
                variant = SurfaceVariant.Default,
                overrides = overrides,
                theme = resolvedTheme,
            )

        assertEquals(
            ColorTokenPath.SurfaceElevated.resolveIn(resolvedTheme.color),
            resolved.universal.surface,
        )
        assertEquals(
            ColorTokenPath.ContentDefault.resolveIn(resolvedTheme.color),
            resolved.universal.content,
        )
        assertEquals(
            RadiusTokenPath.Level4.resolveIn(resolvedTheme.radius),
            resolved.universal.radius,
        )
        assertNotNull(resolved.extra)
        assertTrue(resolved.extra is ComponentExtraPatch.Surface)
        val extra = resolved.extra as ComponentExtraPatch.Surface
        assertEquals(DepthTokenPath.Level2, extra.depth)
        assertEquals(SpacingTokenPath.Level3, extra.borderWidth)
    }

    @Test
    fun surfaceStyleResolution_recessedVariantOverride_resolvesCorrectly() {
        val recessedPatch =
            ComponentStylePatch(
                universal = UniversalStylePatch(surface = ColorTokenPath.SurfaceRecessed),
            )
        val overrides =
            ComponentOverrides(
                byComponent =
                    mapOf(
                        ComponentId.Surface to
                            ComponentOverride(
                                byVariant = mapOf(SurfaceVariant.Recessed to recessedPatch),
                            ),
                    ),
            )

        val resolved =
            resolveComponentStyle(
                id = ComponentId.Surface,
                variant = SurfaceVariant.Recessed,
                overrides = overrides,
                theme = resolvedTheme,
            )

        assertEquals(
            ColorTokenPath.SurfaceRecessed.resolveIn(resolvedTheme.color),
            resolved.universal.surface,
        )
    }
}

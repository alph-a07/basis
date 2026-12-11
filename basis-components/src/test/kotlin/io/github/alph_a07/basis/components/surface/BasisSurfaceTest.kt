package io.github.alph_a07.basis.components.surface

import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.resolution.resolve
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.resolveIn
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import org.junit.Test

/**
 * Unit tests for [BasisSurface] and [SurfaceVariant].
 */
class BasisSurfaceTest {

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

        assertEquals(expected, SurfaceVariant.entries.toList())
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
    fun surfaceStyleResolution_withRules_resolvesPinnedFields() {
        val overrides =
            ComponentOverrides(
                rules =
                    listOf(
                        ComponentRule(
                            component = ComponentId.Surface,
                            patch =
                                ComponentStylePatch(
                                    surface = ColorTokenPath.SurfaceElevated,
                                    content = ColorTokenPath.ContentDefault,
                                    radius = RadiusTokenPath.Level4,
                                    depth = DepthTokenPath.Level2,
                                ),
                        ),
                    ),
            )
        val theme =
            resolve(BasisIntent(control = ControlIntent(components = overrides))).light!!

        val resolved = theme.components.lookup(ComponentId.Surface, SurfaceVariant.Default)

        assertNotNull(resolved)
        assertEquals(
            ColorTokenPath.SurfaceElevated.resolveIn(theme.color),
            resolved.surface,
        )
        assertEquals(
            ColorTokenPath.ContentDefault.resolveIn(theme.color),
            resolved.content,
        )
        assertEquals(
            RadiusTokenPath.Level4.resolveIn(theme.radius),
            resolved.radius,
        )
        assertEquals(
            DepthTokenPath.Level2.resolveIn(theme.depth),
            resolved.depth,
        )
    }

    @Test
    fun surfaceStyleResolution_recessedVariantRule_resolvesCorrectly() {
        val overrides =
            ComponentOverrides(
                rules =
                    listOf(
                        ComponentRule(
                            component = ComponentId.Surface,
                            variant = VariantId.of(SurfaceVariant.Recessed),
                            patch = ComponentStylePatch(surface = ColorTokenPath.SurfaceRecessed),
                        ),
                    ),
            )
        val theme =
            resolve(BasisIntent(control = ControlIntent(components = overrides))).light!!

        val resolved = theme.components.lookup(ComponentId.Surface, SurfaceVariant.Recessed)

        assertNotNull(resolved)
        assertEquals(
            ColorTokenPath.SurfaceRecessed.resolveIn(theme.color),
            resolved.surface,
        )
        // No general rule was declared, so other variants resolve to nothing.
        assertEquals(null, theme.components.lookup(ComponentId.Surface, SurfaceVariant.Default))
    }
}

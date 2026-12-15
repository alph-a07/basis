package io.github.alph_a07.basis.components.surface

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.color.GradientDirection
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.OklchStop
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
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import org.junit.Test

/**
 * Unit tests for [BasisSurface] and [SurfaceVariant].
 */
class BasisSurfaceTest {

    @Test
    fun translucentContentAdaptsToBackdrop() {
        val finish =
            DesignLanguage.Glass(
                alpha = 0.4f,
                blurRadius = DpValue(12f),
                fallbackSurface = Oklch(0.98f, 0.01f, 255f),
            )
        val resolvedContent = Color.Black
        val inverseContent = Color.White

        val overDarkBackdrop =
            resolveGlassContentColor(finish, Color.Black, resolvedContent, inverseContent, Color.Black)
        val overLightBackdrop =
            resolveGlassContentColor(finish, Color.White, resolvedContent, inverseContent, Color.Black)

        // Light fallback at 40% over black still composites light enough for white content;
        // over a white backdrop the composite is near-white and black content wins instead.
        assertEquals(Color.White, overDarkBackdrop)
        assertEquals(Color.Black, overLightBackdrop)
    }

    @Test
    fun gradientContentAdaptsToStopAverage() {
        val darkGradient =
            SurfaceFinish.Gradient(
                stops =
                    listOf(
                        OklchStop(Oklch(0.2f, 0.05f, 255f), 0f),
                        OklchStop(Oklch(0.3f, 0.05f, 255f), 1f),
                    ),
                direction = GradientDirection.Vertical,
            )
        val lightGradient =
            SurfaceFinish.Gradient(
                stops =
                    listOf(
                        OklchStop(Oklch(0.95f, 0.01f, 255f), 0f),
                        OklchStop(Oklch(0.9f, 0.01f, 255f), 1f),
                    ),
                direction = GradientDirection.Vertical,
            )

        assertEquals(Color.White, resolveGradientContentColor(darkGradient, Color.Black, Color.White, Color.Black))
        assertEquals(Color.Black, resolveGradientContentColor(lightGradient, Color.Black, Color.White, Color.Black))
    }

    @Test
    fun glassContentFallsBackToDefaultWhenVariantInksCoincide() {
        val finish =
            DesignLanguage.Glass(
                alpha = 0.4f,
                blurRadius = DpValue(12f),
                fallbackSurface = Oklch(0.98f, 0.01f, 255f),
            )

        // Inverse variant in Light mode: resolved and inverse inks are both white, but the
        // composited glass is near-white, so the default (dark) ink must win.
        val picked = resolveGlassContentColor(finish, Color.White, Color.White, Color.White, Color.Black)

        assertEquals(Color.Black, picked)
    }

    @Test
    fun glassSurfaceColorAdaptsToPolarityWhenFallbackOmitted() {
        val autoGlass = DesignLanguage.Glass(alpha = 0.4f, blurRadius = DpValue(16f))
        val lightFrost = resolveGlassSurfaceColor(autoGlass, isDark = false, elevatedSurface = Color(0xFFFBFBFD))
        val darkFrost = resolveGlassSurfaceColor(autoGlass, isDark = true, elevatedSurface = Color(0xFF1D1F24))

        kotlin.test.assertTrue(
            lightFrost.luminance() > 0.7f,
            "Expected light frost luminance > 0.7, got ${lightFrost.luminance()}",
        )

        kotlin.test.assertTrue(
            darkFrost.luminance() < 0.15f,
            "Expected dark frost luminance < 0.15, got ${darkFrost.luminance()}",
        )
    }

    @Test
    fun compositeOverBlendsPerChannel() {
        val composited = compositeOver(Color.White.copy(alpha = 0.5f), Color.Black)

        assertEquals(0.5f, composited.red, 0.01f)
        assertEquals(1f, composited.alpha, 0.001f)
    }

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
        // Other variants resolve to their compiled defaults, never to the recessed rule.
        val default = theme.components.lookup(ComponentId.Surface, SurfaceVariant.Default)
        assertNotNull(default)
        assertEquals(ColorTokenPath.SurfaceDefault.resolveIn(theme.color), default.surface)
    }
}

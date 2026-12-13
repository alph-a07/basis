package io.github.alph_a07.basis.theme

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.FontWeightValue
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.BrandPresence
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.DensityFeel
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.intent.MotionFeel
import io.github.alph_a07.basis.theme.intent.NeutralTone
import io.github.alph_a07.basis.theme.intent.RadiusFeel
import io.github.alph_a07.basis.theme.intent.SupportingColors
import io.github.alph_a07.basis.theme.intent.TactileFeel
import io.github.alph_a07.basis.theme.intent.TypographyFeel
import io.github.alph_a07.basis.theme.intent.TypographyIdentity
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.intent.controls.ContrastConstraint
import io.github.alph_a07.basis.theme.intent.controls.FontControl
import io.github.alph_a07.basis.theme.intent.controls.FontFeatureSpec
import io.github.alph_a07.basis.theme.intent.controls.MinMaxLevels
import io.github.alph_a07.basis.theme.intent.controls.ModeControl
import io.github.alph_a07.basis.theme.intent.controls.MotionConstraint
import io.github.alph_a07.basis.theme.intent.controls.TouchTargetConstraint
import io.github.alph_a07.basis.theme.intent.controls.WeightClamp
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.DepthSpecPatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideMode
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.intent.dedupedCandidates
import io.github.alph_a07.basis.theme.intent.hasPresenceWithoutBrand
import io.github.alph_a07.basis.theme.intent.isWellFormed
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath
import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import io.github.alph_a07.basis.theme.tokens.typography.GoogleFontId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

private val INTER: FontFamilyRef = FontFamilyRef.Catalog(GoogleFontId("inter"))
private val ROBOTO: FontFamilyRef = FontFamilyRef.Catalog(GoogleFontId("roboto"))

/** Stand-in component variant enum for typed [VariantId] selector tests. */
private enum class TestVariant {
    Filled,
    Outlined,
}

internal class IntentContractsTest {
    @Test
    fun emptyIntentIsValid() {
        assertEquals(BasisIntent(), BasisIntent(identity = null, design = null, control = null))
        assertNull(BasisIntent().identity)
        assertNull(BasisIntent().design)

        assertNull(BasisIntent().control)
    }

    @Test
    fun axesSetIndependently() {
        val identity = BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")))
        val design = BasisIntent(design = DesignIntent(density = DensityFeel.Spacious, radius = RadiusFeel.Rounded))
        val control = BasisIntent(control = ControlIntent(mode = ModeControl(targets = setOf(ThemeMode.Dark))))

        assertNull(identity.design)
        assertNull(design.identity)
        assertNull(design.control)
        assertNull(control.design)
        assertEquals(identity, BasisIntent(identity = identity.identity))
        assertEquals(design, BasisIntent(design = design.design))

        assertEquals(control, BasisIntent(control = control.control))
    }

    @Test
    fun colorSpecIntakeDetectsMalformedValues() {
        assertTrue(ColorSpec.Hex("#6750A4").isWellFormed())
        assertTrue(ColorSpec.Hex("6750A4").isWellFormed())
        assertTrue(ColorSpec.Hex("#886750A4").isWellFormed())
        assertFalse(ColorSpec.Hex("#6750").isWellFormed())
        assertFalse(ColorSpec.Hex("not-a-color").isWellFormed())
        assertFalse(ColorSpec.Hex("").isWellFormed())
        assertTrue(ColorSpec.Argb(0xFF6750A4.toInt()).isWellFormed())
        assertFalse(ColorSpec.Hsl(h = Float.NaN, s = 0.5f, l = 0.5f).isWellFormed())

        assertTrue(Oklch(l = 0.6f, c = 0.1f, h = 250f).isWellFormed())
    }

    @Test
    fun designDefaultsAreCentered() {
        val design = DesignIntent()
        assertEquals(DensityFeel.Balanced, design.density)
        assertEquals(RadiusFeel.Balanced, design.radius)
        assertEquals(TypographyFeel.Balanced, design.typography)
        assertEquals(MotionFeel.Snappy, design.motion)
        assertEquals(TactileFeel.Standard, design.tactile)
    }

    @Test
    fun identityDetectsPresenceWithoutBrand() {
        val anchored = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4"), presence = BrandPresence.Strong)
        assertFalse(anchored.hasPresenceWithoutBrand())

        val supporting = SupportingColors(secondary = ColorSpec.Hex("#388E3C"))
        val unanchored =
            IdentityIntent(
                supportingColors = supporting,
                neutralTone = NeutralTone.Warm,
                presence = BrandPresence.Strong,
            )
        assertEquals(ColorSpec.Hex("#388E3C"), unanchored.supportingColors?.secondary)
        assertEquals(NeutralTone.Warm, unanchored.neutralTone)

        assertTrue(unanchored.hasPresenceWithoutBrand())
    }

    @Test
    fun typographyIdentityDedupesCandidatesAgainstPins() {
        val identity = TypographyIdentity(candidates = listOf(INTER, ROBOTO, INTER), content = ROBOTO)
        assertEquals(listOf(INTER), identity.dedupedCandidates())

        assertEquals(
            listOf(INTER, ROBOTO),
            TypographyIdentity(candidates = listOf(INTER, ROBOTO, INTER)).dedupedCandidates(),
        )
    }

    @Test
    fun identifiersValidateShapeAndLadders() {
        assertFailsWith<IllegalArgumentException> {
            WeightClamp(min = FontWeightValue(600), max = FontWeightValue(400))
        }

        assertFailsWith<IllegalArgumentException> { FontFeatureSpec(setOf(" ")) }
    }

    @Test
    fun hardConstraintsRejectInvalidValues() {
        assertEquals(4.5f, ContrastConstraint(4.5f).minRatio)
        assertFailsWith<IllegalArgumentException> { ContrastConstraint(0.5f) }
        assertFailsWith<IllegalArgumentException> { ContrastConstraint(Float.NaN) }
        assertFailsWith<IllegalArgumentException> { TouchTargetConstraint(DpValue(0f)) }
        assertFailsWith<IllegalArgumentException> { MinMaxLevels(min = DpValue(16f), max = DpValue(8f)) }
        assertFailsWith<IllegalArgumentException> { MotionConstraint(maxDurationBias = 2f) }

        ConstraintsControl(minContrast = ContrastConstraint(7f), motion = MotionConstraint(preferReducedMotion = true))
    }

    @Test
    fun controlShellsCarryOverridesAndDeepTypeLocks() {
        val patch =
            ComponentStylePatch(
                surface = ColorTokenPath.SurfaceDefault,
                depth = DepthTokenPath.Level2,
            )
        val rule =
            ComponentRule(
                component = ComponentId.Surface,
                variant = VariantId.of(TestVariant.Filled),
                state = StateId.Pressed,
                patch = patch,
            )
        val components = ComponentOverrides(rules = listOf(rule))
        assertEquals(listOf(rule), components.rules)
        assertEquals(patch, components.rules.single().patch)
        assertEquals("color.surface.default", ColorTokenPath.SurfaceDefault.path)
        assertEquals("depth.level2", DepthTokenPath.Level2.path)

        val tokens =
            TokenOverrides.build {
                color(ColorTokenPath.SurfaceDefault, OverrideMode.Both(Oklch(0.98f, 0.01f, 255f)))

                spacing(SpacingTokenPath.Level4, DpValue(20f))
            }
        assertEquals(2, tokens.paths.size)
        assertEquals(
            OverrideValue.Color(OverrideMode.Both(Oklch(0.98f, 0.01f, 255f))),
            tokens.paths["color.surface.default"],
        )
        assertEquals(OverrideValue.Dp(DpValue(20f)), tokens.paths["spacing.level4"])

        val fromPaths =
            TokenOverrides.fromPaths(
                "color.surface.default" to OverrideValue.Color(Oklch(0.98f, 0.01f, 255f)),
                "spacing.level4" to OverrideValue.Dp(DpValue(20f)),
            )
        assertEquals(2, fromPaths.paths.size)
        val dp = fromPaths.paths["spacing.level4"] as OverrideValue.Dp
        assertEquals(DpValue(20f), dp.value)

        val fonts =
            FontControl(
                weightClamps = mapOf(TypographyTokenPath.ContentLevel1 to WeightClamp(max = FontWeightValue(600))),
            )
        val control = ControlIntent(tokens = tokens, components = components, fonts = fonts)
        assertEquals(
            WeightClamp(max = FontWeightValue(600)),
            control.fonts?.weightClamps?.get(TypographyTokenPath.ContentLevel1),
        )
        assertEquals(tokens, control.tokens)

        assertEquals(components, control.components)
    }

    @Test
    fun modeScopedOverridesExpressAllFourStates() {
        val light = Oklch(0.98f, 0.01f, 255f)
        val dark = Oklch(0.16f, 0.02f, 255f)
        val tokens =
            TokenOverrides.build {
                color(ColorTokenPath.SurfaceDefault, OverrideMode.Both(light))
                color(ColorTokenPath.SurfaceElevated, OverrideMode.LightOnly(light))
                color(ColorTokenPath.SurfaceRecessed, OverrideMode.DarkOnly(dark))

                color(ColorTokenPath.SurfaceInverse, OverrideMode.Split(light = light, dark = dark))
            }
        assertEquals(
            OverrideValue.Color(OverrideMode.Both(light)),
            tokens.paths["color.surface.default"],
        )
        assertEquals(
            OverrideValue.Color(OverrideMode.LightOnly(light)),
            tokens.paths["color.surface.elevated"],
        )
        assertEquals(
            OverrideValue.Color(OverrideMode.DarkOnly(dark)),
            tokens.paths["color.surface.recessed"],
        )
        assertEquals(
            OverrideValue.Color(OverrideMode.Split(light, dark)),
            tokens.paths["color.surface.inverse"],
        )

        val depth = DepthSpecPatch(elevation = DpValue(4f), shadowAlpha = OverrideMode.Split(0.2f, 0.4f))
        assertEquals(OverrideMode.Split(0.2f, 0.4f), depth.shadowAlpha)
        assertEquals(DpValue(4f), depth.elevation)

        val shared = OverrideValue.Color(light)
        assertEquals(OverrideMode.Both(light), shared.value)
        val scoped = OverrideValue.Color(OverrideMode.DarkOnly(dark))

        assertEquals(OverrideMode.DarkOnly(dark), scoped.value)
    }

    @Test
    fun serializedIntentContainsNoEnvironmentFields() {
        val json = Json.encodeToString(BasisIntent.serializer(), BasisIntent())

        assertFalse(json.contains("darkTheme"))
        assertFalse(json.contains("highContrast"))
        assertFalse(json.contains("fontScale"))
        assertFalse(json.contains("reducedMotion"))
        assertFalse(json.contains("dynamicColor"))
        assertEquals(BasisEnvironment.DEFAULT, BasisEnvironment())
    }
}

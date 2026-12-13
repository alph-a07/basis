package io.github.alph_a07.basis.theme.resolution

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.contrastRatio
import io.github.alph_a07.basis.theme.core.motion.EasingKind
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.BrandPresence
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.DensityFeel
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.intent.MotionFeel
import io.github.alph_a07.basis.theme.intent.RadiusFeel
import io.github.alph_a07.basis.theme.intent.SupportingColors
import io.github.alph_a07.basis.theme.intent.TypographyFeel
import io.github.alph_a07.basis.theme.intent.TypographyIdentity
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.intent.controls.ContrastConstraint
import io.github.alph_a07.basis.theme.intent.controls.ModeControl
import io.github.alph_a07.basis.theme.intent.controls.MotionConstraint
import io.github.alph_a07.basis.theme.intent.controls.TouchTargetConstraint
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.resolution.constants.BaseTables
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath
import io.github.alph_a07.basis.theme.tokens.core.resolveIn
import io.github.alph_a07.basis.theme.tokens.typography.CustomFontKey
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import io.github.alph_a07.basis.theme.tokens.typography.GoogleFontId
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ResolvePipelineTest {

    @Test
    fun emptyIntentResolvesBothModes() {
        val pair = resolve(BasisIntent())

        val light = pair.light
        val dark = pair.dark
        assertNotNull(light)
        assertNotNull(dark)
        assertEquals(ThemeMode.Light, light.mode)
        assertEquals(ThemeMode.Dark, dark.mode)
        assertEquals(setOf(ThemeMode.Light, ThemeMode.Dark), pair.report.modes)
        assertEquals(BaseTables.CURRENT, pair.report.baseVersion)
    }

    @Test
    fun emptyIntentMatchesSeedNeutralTargets() {
        val pair = resolve(BasisIntent())
        val tables = BaseTables.get()

        val lightSurface = pair.light?.color?.surface?.default
        assertNotNull(lightSurface)
        assertNear(tables.lightNeutrals.surfaceL, lightSurface.l, "light surface")

        val darkSurface = pair.dark?.color?.surface?.default
        assertNotNull(darkSurface)
        assertNear(tables.darkNeutrals.surfaceL, darkSurface.l, "dark surface")
    }

    @Test
    fun brandColorOnlyHonorsBrandAnchor() {
        val pair = resolve(BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4"))))
        val entry = pair.report.entries.first { it.path == "identity.brandColor" }

        assertEquals(ReportStatus.Honored, entry.status)
        val primary = pair.light?.color?.brand?.primary
        assertNotNull(primary)
        assertTrue(primary.c > 0f)
    }

    @Test
    fun invalidBrandColorIsRejected() {
        val pair = resolve(BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("not-a-color"))))
        val entry = pair.report.entries.first { it.path == "identity.brandColor" }

        assertEquals(ReportStatus.Rejected, entry.status)
        val primary = pair.light?.color?.brand?.primary
        assertNotNull(primary)
        assertTrue(primary.c > 0f)
    }

    @Test
    fun presenceWithoutBrandIsModulated() {
        val pair = resolve(BasisIntent(identity = IdentityIntent(presence = BrandPresence.Dominant)))
        val entry = pair.report.entries.first { it.path == "identity.presence" }

        assertEquals(ReportStatus.Modulated, entry.status)
    }

    @Test
    fun supportingColorsOnlyTreatsAsAccentAnchorsAndDerivesNeutrals() {
        val identity =
            IdentityIntent(
                supportingColors =
                    SupportingColors(
                        secondary = ColorSpec.Hex("#FF8800"),
                        tertiary = ColorSpec.Hex("#00AAFF"),
                    ),
            )
        val pair = resolve(BasisIntent(identity = identity))

        val entries = pair.report.entries
        assertEquals(ReportStatus.Honored, entries.first { it.path == "identity.supportingColors[0]" }.status)
        assertEquals(ReportStatus.Honored, entries.first { it.path == "identity.supportingColors[1]" }.status)

        val lightSurface = pair.light?.color?.surface?.default
        assertNotNull(lightSurface)
        assertTrue(lightSurface.l > 0.9f, "neutral surface must derive bright lightness")
        assertNear(NEUTRAL_HUE_TARGET, lightSurface.h, "neutral surface hue")
    }

    @Test
    fun roughFontListAssignsLaddersIntelligently() {
        val inter = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val roboto = FontFamilyRef.Catalog(GoogleFontId("roboto"))
        val openSans = FontFamilyRef.Catalog(GoogleFontId("open-sans"))
        val identity = IdentityIntent(typography = TypographyIdentity(candidates = listOf(inter, roboto, openSans)))
        val pair = resolve(BasisIntent(identity = identity))

        val assignments = pair.report.fontAssignments
        assertEquals(inter, assignments.structure)
        assertEquals(roboto, assignments.content)
        assertEquals(openSans, assignments.metadata)
        assertTrue(assignments.unusedCandidates.isEmpty())

        val light = pair.light
        assertNotNull(light)
        assertEquals(inter, light.typography.structure.level1.family)
        assertEquals(roboto, light.typography.content.level1.family)
        assertEquals(openSans, light.typography.metadata.level1.family)

        val report = pair.report.entries.first { it.path == "typography.structure" }
        assertEquals(ReportStatus.Modulated, report.status)
    }

    @Test
    fun roleMappedFontsHonorsPinsAndDerivesGaps() {
        val playfair = FontFamilyRef.Catalog(GoogleFontId("playfair-display"))
        val identity = IdentityIntent(typography = TypographyIdentity(structure = playfair))
        val pair = resolve(BasisIntent(identity = identity))

        val light = pair.light
        assertNotNull(light)
        assertEquals(playfair, light.typography.structure.level1.family)
        assertTrue(light.typography.content.level1.family is FontFamilyRef.Catalog)
        assertTrue(light.typography.metadata.level1.family is FontFamilyRef.Catalog)

        val structureEntry = pair.report.entries.first { it.path == "typography.structure" }
        assertEquals(ReportStatus.Honored, structureEntry.status)
        val contentEntry = pair.report.entries.first { it.path == "typography.content" }
        assertEquals(ReportStatus.Absent, contentEntry.status)
    }

    @Test
    fun hybridFontsPrefersPinsAndFillsRemainingWithCandidates() {
        val merriweather = FontFamilyRef.Catalog(GoogleFontId("merriweather"))
        val inter = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val roboto = FontFamilyRef.Catalog(GoogleFontId("roboto"))
        val identity =
            IdentityIntent(
                typography =
                    TypographyIdentity(
                        structure = merriweather,
                        candidates = listOf(merriweather, inter, roboto),
                    ),
            )
        val pair = resolve(BasisIntent(identity = identity))

        val light = pair.light
        assertNotNull(light)
        assertEquals(merriweather, light.typography.structure.level1.family)
        assertEquals(inter, light.typography.content.level1.family)
        assertEquals(roboto, light.typography.metadata.level1.family)

        val structureEntry = pair.report.entries.first { it.path == "typography.structure" }
        assertEquals(ReportStatus.Honored, structureEntry.status)
        val contentEntry = pair.report.entries.first { it.path == "typography.content" }
        assertEquals(ReportStatus.Modulated, contentEntry.status)
    }

    @Test
    fun catalogVsCustomFontPreservesRefTypesAndDiagnostics() {
        val catalogRef = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val customRef = FontFamilyRef.Custom(CustomFontKey("custom-brand-sans"))
        val identity = IdentityIntent(typography = TypographyIdentity(structure = customRef, content = catalogRef))
        val pair = resolve(BasisIntent(identity = identity))

        val light = pair.light
        assertNotNull(light)
        assertEquals(customRef, light.typography.structure.level1.family)
        assertEquals(catalogRef, light.typography.content.level1.family)

        val structureReport = pair.report.entries.first { it.path == "typography.structure" }
        assertEquals("custom:custom-brand-sans", structureReport.requested)
        val contentReport = pair.report.entries.first { it.path == "typography.content" }
        assertEquals("catalog:inter", contentReport.requested)
    }

    @Test
    fun designOnlyProjectsOntoModulators() {
        val spacious =
            resolve(BasisIntent(design = DesignIntent(density = DensityFeel.Spacious, radius = RadiusFeel.Rounded)))
        val compact =
            resolve(BasisIntent(design = DesignIntent(density = DensityFeel.Compact, radius = RadiusFeel.Sharp)))

        val spaciousLight = spacious.light
        val compactLight = compact.light
        assertNotNull(spaciousLight)
        assertNotNull(compactLight)
        assertTrue(spaciousLight.spacing.level4.value > compactLight.spacing.level4.value, "spacious spacing airier")
        assertTrue(spaciousLight.radius.level4.value > compactLight.radius.level4.value, "rounded radius rounder")
    }

    @Test
    fun designFeelTweakModulatesAroundAnchorsWithoutTokenWrites() {
        val base =
            resolve(BasisIntent(design = DesignIntent(density = DensityFeel.Spacious, radius = RadiusFeel.Rounded)))
        val tweaked =
            resolve(BasisIntent(design = DesignIntent(density = DensityFeel.Compact, radius = RadiusFeel.Sharp)))

        val baseSpacing = base.light?.spacing?.level4?.value ?: 0f
        val tweakedSpacing = tweaked.light?.spacing?.level4?.value ?: 0f
        assertTrue(tweakedSpacing < baseSpacing, "compact feel should compact spacing")

        val baseRadius = base.light?.radius?.level4?.value ?: 0f
        val tweakedRadius = tweaked.light?.radius?.level4?.value ?: 0f
        assertTrue(tweakedRadius < baseRadius, "sharp feel should sharpen radius")

        assertEquals(ReportStatus.Honored, tweaked.report.entries.first { it.path == "design" }.status)
    }

    @Test
    fun hotBrandCalmDesignLocksBrandHueWhileModulatingEnergy() {
        val hotBrand = ColorSpec.Hex("#FF3B30")
        val calmPair =
            resolve(
                BasisIntent(
                    identity = IdentityIntent(brandColor = hotBrand),
                    design = DesignIntent(density = DensityFeel.Spacious, motion = MotionFeel.Calm),
                ),
            )
        val boldPair =
            resolve(
                BasisIntent(
                    identity = IdentityIntent(brandColor = hotBrand),
                    design = DesignIntent(density = DensityFeel.Compact, motion = MotionFeel.Spring),
                ),
            )

        val calmPrimary = calmPair.light?.color?.brand?.primary
        val boldPrimary = boldPair.light?.color?.brand?.primary
        assertNotNull(calmPrimary)
        assertNotNull(boldPrimary)
        assertNear(calmPrimary.h, boldPrimary.h, "brand primary hue locks across calm and bold designs")

        val calmLight = calmPair.light
        val boldLight = boldPair.light
        assertNotNull(calmLight)
        assertNotNull(boldLight)
        assertTrue(
            calmLight.spacing.level4.value > boldLight.spacing.level4.value,
            "spacious spaces wider than compact",
        )
        assertTrue(
            calmLight.motion.feedback.duration.milliseconds > boldLight.motion.feedback.duration.milliseconds,
            "calm motion duration is gentler than spring",
        )
    }

    @Test
    fun designOnlySeedsFeelsWithoutInventingColor() {
        val pair = resolve(BasisIntent(design = DesignIntent(density = DensityFeel.Compact)))

        val entry = pair.report.entries.first { it.path == "design" }
        assertEquals(ReportStatus.Honored, entry.status)
        assertTrue((pair.light?.spacing?.level4?.value ?: 0f) < 16f, "compact density should compact spacing")
    }

    @Test
    fun designIntentDeterministicallyResolvesAndReports() {
        val designIntent =
            DesignIntent(
                density = DensityFeel.Compact,
                radius = RadiusFeel.Rounded,
                motion = MotionFeel.Spring,
            )
        val pair1 = resolve(BasisIntent(design = designIntent))
        val pair2 = resolve(BasisIntent(design = designIntent))

        val light1 = pair1.light
        val light2 = pair2.light
        assertNotNull(light1)
        assertNotNull(light2)
        assertEquals(light1.spacing.level4.value, light2.spacing.level4.value, "deterministic spacing")
        assertEquals(light1.motion.feedback.duration, light2.motion.feedback.duration, "motion")

        assertEquals(ReportStatus.Honored, pair1.report.entries.first { it.path == "design" }.status)
    }

    @Test
    fun compactDensityCompactsSpacingAgainstDefault() {
        val compactPair = resolve(BasisIntent(design = DesignIntent(density = DensityFeel.Compact)))
        val defaultPair = resolve(BasisIntent())

        val compactSpacing = compactPair.light?.spacing?.level4?.value ?: 0f
        val defaultSpacing = defaultPair.light?.spacing?.level4?.value ?: 0f
        assertTrue(compactSpacing < defaultSpacing, "compact density should compact spacing")
        assertEquals(ReportStatus.Honored, compactPair.report.entries.first { it.path == "design" }.status)
    }

    @Test
    fun a11yFirstEnforcesFloorsAndReportsRepairs() {
        val constraints =
            ConstraintsControl(
                minContrast = ContrastConstraint(7f),
                minTouchTarget = TouchTargetConstraint(DpValue(48f)),
            )
        val pair =
            resolve(
                BasisIntent(
                    identity = IdentityIntent(brandColor = ColorSpec.Hex("#F4D03F")),
                    control = ControlIntent(constraints = constraints),
                ),
            )

        val light = pair.light
        assertNotNull(light)
        val ratio = contrastRatio(light.color.content.default, light.color.surface.default)
        assertTrue(ratio >= 7f, "contrast ratio $ratio must meet 7.0 floor")
        // Visual control sizes are never raised to the touch floor; the floor is enforced as
        // expanded hit bounds at runtime, so sizes match the unconstrained resolution.
        val unconstrained =
            resolve(BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("#F4D03F")))).light
        assertNotNull(unconstrained)
        assertNear(unconstrained.size.control.level1.value, light.size.control.level1.value, "visual control size")
        assertTrue(pair.report.entries.any { it.status == ReportStatus.OverriddenByConstraint })
    }

    @Test
    fun darkFirstProductGeneratesPairedThemesWithEqualDarkAttention() {
        val control =
            ControlIntent(
                mode =
                    ModeControl(
                        targets = setOf(ThemeMode.Light, ThemeMode.Dark),
                    ),
            )
        val pair = resolve(BasisIntent(control = control))

        assertNotNull(pair.light)
        val dark = pair.dark
        assertNotNull(dark)
        assertEquals(setOf(ThemeMode.Light, ThemeMode.Dark), pair.report.modes)

        val darkSurface = dark.color.surface.default
        assertTrue(darkSurface.l < 0.3f, "dark surface must be properly dark")
        assertNear(NEUTRAL_HUE_TARGET, darkSurface.h, "dark neutral hue")
        assertTrue(contrastRatio(dark.color.content.default, darkSurface) >= 4.5f, "dark contrast meets floor")
    }

    @Test
    fun partialTokenLockPreservesUnspecifiedTokenDerivations() {
        val overrides = TokenOverrides.fromPaths("spacing.level4" to OverrideValue.Dp(DpValue(22f)))
        val control = ControlIntent(tokens = overrides)
        val pair = resolve(BasisIntent(design = DesignIntent(density = DensityFeel.Compact), control = control))
        val defaultBold = resolve(BasisIntent(design = DesignIntent(density = DensityFeel.Compact)))

        val light = pair.light
        val defaultLight = defaultBold.light
        assertNotNull(light)
        assertNotNull(defaultLight)
        assertNear(22f, light.spacing.level4.value, "overridden spacing level4")
        assertNear(defaultLight.spacing.level1.value, light.spacing.level1.value, "unspecified spacing level1 derives")
        assertNear(defaultLight.radius.level1.value, light.radius.level1.value, "unspecified radius level1 derives")
    }

    @Test
    fun fullDesignSystemHandoffResolvesCleanlyWithoutDesign() {
        val denseOverrides =
            TokenOverrides.fromPaths(
                "spacing.level1" to OverrideValue.Dp(DpValue(4f)),
                "spacing.level2" to OverrideValue.Dp(DpValue(8f)),
                "spacing.level3" to OverrideValue.Dp(DpValue(12f)),
                "spacing.level4" to OverrideValue.Dp(DpValue(16f)),
                "radius.level1" to OverrideValue.Dp(DpValue(2f)),
                "radius.level2" to OverrideValue.Dp(DpValue(4f)),
            )
        val control =
            ControlIntent(
                tokens = denseOverrides,
                constraints = ConstraintsControl(minTouchTarget = TouchTargetConstraint(DpValue(44f))),
            )
        val pair = resolve(BasisIntent(control = control))

        val light = pair.light
        assertNotNull(light)
        val spacing = light.spacing
        val radius = light.radius
        assertNear(4f, spacing.level1.value, "dense spacing level1")
        assertNear(16f, spacing.level4.value, "dense spacing level4")
        assertNear(2f, radius.level1.value, "dense radius level1")
        assertNear(4f, radius.level2.value, "dense radius level2")
        // The touch-target constraint does not raise visual control sizes.
        val unconstrained = resolve(BasisIntent(control = ControlIntent(tokens = denseOverrides))).light
        assertNotNull(unconstrained)
        assertNear(
            unconstrained.size.control.level1.value,
            light.size.control.level1.value,
            "visual control size",
        )

        assertEquals(ReportStatus.Absent, pair.report.entries.first { it.path == "design" }.status)
    }

    @Test
    fun componentFamilyPrefsConfiguredWithoutInstanceLevelContamination() {
        val componentOverrides =
            ComponentOverrides(
                rules =
                    listOf(
                        ComponentRule(
                            component = ComponentId.Surface,
                            patch = ComponentStylePatch(radius = RadiusTokenPath.Level2),
                        ),
                        ComponentRule(
                            component = ComponentId.Surface,
                            variant = VariantId.of(TestSurfaceVariant.Primary),
                            patch = ComponentStylePatch(padding = SpacingTokenPath.Level2),
                        ),
                        ComponentRule(
                            component = ComponentId.Surface,
                            state = StateId.Pressed,
                            patch = ComponentStylePatch(surface = ColorTokenPath.SurfaceElevated),
                        ),
                    ),
            )
        val pair = resolve(BasisIntent(control = ControlIntent(components = componentOverrides)))

        val light = pair.light
        val dark = pair.dark
        assertNotNull(light)
        assertNotNull(dark)

        val radius = light.components.lookup(ComponentId.Surface)?.radius
        assertNotNull(radius)
        assertEquals(RadiusTokenPath.Level2.resolveIn(light.radius), radius)

        val pressedSurface =
            light.components.lookup(ComponentId.Surface, TestSurfaceVariant.Primary, StateId.Pressed)?.surface
        assertEquals(ColorTokenPath.SurfaceElevated.resolveIn(light.color), pressedSurface)
    }

    @Test
    fun enterpriseRestrainedCombinesAllAxesWithoutClash() {
        val constraints =
            ConstraintsControl(
                minContrast = ContrastConstraint(4.5f),
                minTouchTarget = TouchTargetConstraint(DpValue(44f)),
            )
        val intent =
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#003366"), presence = BrandPresence.Subtle),
                design =
                    DesignIntent(
                        density = DensityFeel.Compact,
                        typography = TypographyFeel.Restrained,
                    ),
                control = ControlIntent(constraints = constraints),
            )
        val pair = resolve(intent)

        assertEquals(ReportStatus.Honored, pair.report.entries.first { it.path == "identity.brandColor" }.status)
        assertEquals(ReportStatus.Honored, pair.report.entries.first { it.path == "design" }.status)

        val light = pair.light
        assertNotNull(light)
        assertTrue(contrastRatio(light.color.content.default, light.color.surface.default) >= 4.5f)
        // The touch-target constraint does not raise visual control sizes.
        val unconstrained = resolve(intent.copy(control = ControlIntent())).light
        assertNotNull(unconstrained)
        assertNear(
            unconstrained.size.control.level1.value,
            light.size.control.level1.value,
            "visual control size",
        )
        assertTrue(light.color.surface.default.l > 0.9f, "subtle presence keeps clean default surface")
    }

    @Test
    fun mixedIntentKeepsBrandHue() {
        val intent =
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#E10600")),
                design = DesignIntent(density = DensityFeel.Spacious),
            )
        val pair = resolve(intent)

        val light = pair.light
        assertNotNull(light)
        val brandPrimary = light.color.brand.primary
        val brandHue = brandPrimary.h
        assertNear(29.47641f, brandHue, "brand hue must not drift with warmth")

        val brandStops = light.color.gradient.brand.stops
        val derivativeHue = brandStops.last().color.h
        assertNotNull(derivativeHue)
        val brandSecondHue = (brandHue + 28f + 180f).rem(360f) - 180f
        val circularDist = (derivativeHue - brandSecondHue + 180f).rem(360f) - 180f
        assertTrue(
            abs(circularDist.coerceIn(-180f, 180f)) <= 6.5f,
            "brand derivative must land 28 degrees from brand primary",
        )
    }

    @Test
    fun lightAndDarkNeutralsAreDualSeeded() {
        val pair = resolve(BasisIntent())

        val lightSurface = pair.light?.color?.surface?.default
        val darkSurface = pair.dark?.color?.surface?.default

        assertNotNull(lightSurface)
        assertNotNull(darkSurface)
        assertTrue(lightSurface.l > 0.9f, "light surface must be bright")
        assertTrue(darkSurface.l < 0.3f, "dark surface must be dark")
        assertNear(NEUTRAL_HUE_TARGET, lightSurface.h, "light neutral hue")
        assertNear(NEUTRAL_HUE_TARGET, darkSurface.h, "dark neutral hue")
    }

    @Test
    fun lightOnlyGenerationOmitsDark() {
        val control = ControlIntent(mode = ModeControl(targets = setOf(ThemeMode.Light)))
        val pair = resolve(BasisIntent(control = control))

        assertNotNull(pair.light)
        assertNull(pair.dark)
        assertEquals(setOf(ThemeMode.Light), pair.report.modes)
    }

    @Test
    fun touchFloorDoesNotRaiseVisualControlSizes() {
        val constraints = ConstraintsControl(minTouchTarget = TouchTargetConstraint(DpValue(56f)))
        val pair = resolve(BasisIntent(control = ControlIntent(constraints = constraints)))
        val unconstrained = resolve(BasisIntent())

        assertEquals(constraints, pair.light?.constraints)
        assertEquals(unconstrained.light?.size, pair.light?.size)
        assertEquals(unconstrained.dark?.size, pair.dark?.size)
        assertTrue(
            pair.report.entries.none {
                it.status == ReportStatus.OverriddenByConstraint && it.path.startsWith("size.control")
            },
            "visual control sizes must not be raised to the touch floor",
        )
    }

    @Test
    fun reducedMotionCollapsesSpatialMotionAndRetainsFeedbackFade() {
        val constraints = ConstraintsControl(motion = MotionConstraint(preferReducedMotion = true))
        val pair = resolve(BasisIntent(control = ControlIntent(constraints = constraints)))

        val motion = pair.light?.motion
        assertNotNull(motion)

        listOf(motion.feedback, motion.stateTransition).forEach {
            assertEquals(100L, it.duration.milliseconds)
            assertEquals(EasingKind.Linear, it.easing)
        }

        listOf(
            motion.transformation,
            motion.expansion,
            motion.reposition,
            motion.emphasis,
        ).forEach {
            assertEquals(0L, it.duration.milliseconds)
            assertEquals(EasingKind.Linear, it.easing)
        }
    }

    @Test
    fun ownedContrastPairsMeetDefaultFloor() {
        val pair = resolve(BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4"))))

        pair.light?.let { light ->
            assertTrue(
                contrastRatio(light.color.content.default, light.color.surface.default) >= 4.5f,
                "light body contrast below the floor",
            )
        }

        pair.dark?.let { dark ->
            assertTrue(
                contrastRatio(dark.color.content.default, dark.color.surface.default) >= 4.5f,
                "dark body contrast below the floor",
            )
        }
    }

    @Test
    fun controlOverrideWinsOverDerivation() {
        val overrides = TokenOverrides.fromPaths("spacing.level4" to OverrideValue.Dp(DpValue(20f)))
        val pair = resolve(BasisIntent(control = ControlIntent(tokens = overrides)))

        assertNear(20f, pair.light?.spacing?.level4?.value, "overridden spacing level4")
    }

    @Test
    fun environmentReducedMotionCollapsesSpatialMotion() {
        val pair = resolve(BasisIntent(), BasisEnvironment(reducedMotion = true))

        val light = pair.light
        assertNotNull(light)
        assertEquals(0L, light.motion.expansion.duration.milliseconds)
        assertEquals(0L, light.motion.transformation.duration.milliseconds)
        assertTrue(light.motion.feedback.duration.milliseconds > 0L, "feedback keeps a short fade")
    }

    @Test
    fun environmentHighContrastRaisesContrastFloor() {
        val pair = resolve(BasisIntent(), BasisEnvironment(highContrast = true))

        val light = pair.light
        assertNotNull(light)
        assertTrue(
            contrastRatio(light.color.content.default, light.color.surface.default) >= 6.9f,
            "high contrast environment must repair body text to the 7.0 floor",
        )
    }

    @Test
    fun environmentFontScaleDoesNotBakeIntoTokens() {
        val scaled = resolve(BasisIntent(), BasisEnvironment(fontScale = 1.5f))
        val plain = resolve(BasisIntent())

        val plainContent = plain.light?.typography?.content
        val scaledContent = scaled.light?.typography?.content
        val plainSize = plainContent?.level1?.size
        val scaledSize = scaledContent?.level1?.size

        assertEquals(
            plainSize,
            scaledSize,
            "fontScale is applied by the host render density, not baked into sp tokens",
        )
        assertEquals(ReportStatus.Honored, scaled.report.entries.first { it.path == "environment" }.status)
    }

    private fun assertNear(expected: Float, actual: Float?, label: String = "") {
        assertTrue(
            actual != null && abs(expected - actual) <= 1e-3f,
            "Expected $expected but was $actual ($label)",
        )
    }

    private companion object {
        private const val NEUTRAL_HUE_TARGET: Float = 255f
    }
}

/** Stand-in surface variant enum for typed [VariantId] selector tests. */
private enum class TestSurfaceVariant {
    Primary,
}

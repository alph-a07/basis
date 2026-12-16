package io.github.alph_a07.basis.theme.resolution

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.FontWeightValue
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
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
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Safe-resolve contract: malformed typed inputs normalize and report instead of throwing,
 * and pinned tokens are never mutated by enforcement.
 */
class SafeResolveTest {

    @Test
    fun invalidContrastConstraintIsClampedOrDropped() {
        val clamped = resolve(constraintsIntent(ConstraintsControl(minContrast = ContrastConstraint(0.5f))))

        assertEquals(
            ReportStatus.OverriddenByConstraint,
            clamped.report.entries.first { it.path == "control.constraints.minContrast.minRatio" }.status,
        )

        val dropped = resolve(constraintsIntent(ConstraintsControl(minContrast = ContrastConstraint(Float.NaN))))
        val fallback = resolve(BasisIntent())

        assertEquals(
            ReportStatus.Rejected,
            dropped.report.entries.first { it.path == "control.constraints.minContrast.minRatio" }.status,
        )
        assertEquals(fallback.light?.color, dropped.light?.color)
    }

    @Test
    fun invertedMinMaxLevelsAreSwapped() {
        val inverted =
            resolve(
                constraintsIntent(ConstraintsControl(spacing = MinMaxLevels(min = DpValue(32f), max = DpValue(8f)))),
            )
        val swapped =
            resolve(
                constraintsIntent(ConstraintsControl(spacing = MinMaxLevels(min = DpValue(8f), max = DpValue(32f)))),
            )

        assertEquals(swapped.light?.spacing, inverted.light?.spacing)
        assertEquals(
            ReportStatus.OverriddenByConstraint,
            inverted.report.entries.first { it.path == "control.constraints.spacing" }.status,
        )
    }

    @Test
    fun touchTargetIsRaisedOrDropped() {
        val raised =
            resolve(constraintsIntent(ConstraintsControl(minTouchTarget = TouchTargetConstraint(DpValue(24f)))))

        assertEquals(DpValue(48f), raised.light?.constraints?.minTouchTarget?.minSize)

        val dropped =
            resolve(constraintsIntent(ConstraintsControl(minTouchTarget = TouchTargetConstraint(DpValue(0f)))))

        assertEquals(null, dropped.light?.constraints?.minTouchTarget)
        assertEquals(
            ReportStatus.Rejected,
            dropped.report.entries.first { it.path == "control.constraints.minTouchTarget.minSize" }.status,
        )
    }

    @Test
    fun invalidMotionBiasIsClampedOrDropped() {
        val clamped =
            resolve(constraintsIntent(ConstraintsControl(motion = MotionConstraint(maxDurationBias = 2f))))
        assertEquals(
            ReportStatus.OverriddenByConstraint,
            clamped.report.entries.first { it.path == "control.constraints.motion.maxDurationBias" }.status,
        )

        val dropped =
            resolve(constraintsIntent(ConstraintsControl(motion = MotionConstraint(maxDurationBias = Float.NaN))))
        assertEquals(
            ReportStatus.Rejected,
            dropped.report.entries.first { it.path == "control.constraints.motion.maxDurationBias" }.status,
        )
    }

    @Test
    fun invalidFontControlIsSwappedAndFiltered() {
        val raw =
            BasisIntent(
                control =
                    ControlIntent(
                        fonts =
                            FontControl(
                                weightClamps =
                                    mapOf(
                                        TypographyTokenPath.ContentLevel1 to
                                            WeightClamp(min = FontWeightValue(700), max = FontWeightValue(300)),
                                    ),
                                features =
                                    mapOf(
                                        TypographyTokenPath.ContentLevel1 to FontFeatureSpec(setOf("tnum", " ")),
                                    ),
                            ),
                    ),
            )

        val pair = resolve(raw)

        assertEquals(
            ReportStatus.OverriddenByConstraint,
            pair.report.entries.first { it.path == "control.fonts.weightClamps.typography.content.level1" }.status,
        )
        assertEquals(
            ReportStatus.Modulated,
            pair.report.entries.first { it.path == "control.fonts.features.typography.content.level1" }.status,
        )
    }

    @Test
    fun fontFeaturesLandOnResolvedTypeRoles() {
        val raw =
            BasisIntent(
                control =
                    ControlIntent(
                        fonts =
                            FontControl(
                                features =
                                    mapOf(
                                        TypographyTokenPath.MetadataLevel1 to FontFeatureSpec(setOf("tnum")),
                                        TypographyTokenPath.ContentLevel1 to FontFeatureSpec(setOf("ss01")),
                                    ),
                            ),
                    ),
            )

        val resolved = resolve(raw).light!!.typography

        assertEquals(setOf("tnum"), resolved.metadata.level1.features)
        assertEquals(setOf("ss01"), resolved.content.level1.features)
        assertTrue(resolved.structure.level1.features.isEmpty())
        assertTrue(resolved.metadata.level2.features.isEmpty())
    }

    @Test
    fun tabularMetadataUnionsTnumOnMetadataLevels() {
        val raw =
            BasisIntent(
                identity = IdentityIntent(typography = TypographyIdentity(tabularMetadata = true)),
            )

        val resolved = resolve(raw).light!!.typography

        assertTrue(resolved.metadata.level1.features.contains("tnum"))
        assertTrue(resolved.metadata.level3.features.contains("tnum"))
        assertTrue(resolved.content.level1.features.isEmpty())
    }

    @Test
    fun uppercaseVariantNormalizesAndBlankVariantDropsRule() {
        val normalized =
            resolve(
                componentIntent(
                    listOf(
                        ComponentRule(
                            component = ComponentId.Surface,
                            variant = VariantId("PRIMARY"),
                            patch = ComponentStylePatch(radius = RadiusTokenPath.Level2),
                        ),
                    ),
                ),
            )
        val lowercase =
            resolve(
                componentIntent(
                    listOf(
                        ComponentRule(
                            component = ComponentId.Surface,
                            variant = VariantId.of(TestSurfaceEnum.Primary),
                            patch = ComponentStylePatch(radius = RadiusTokenPath.Level2),
                        ),
                    ),
                ),
            )

        assertEquals(lowercase.light?.components, normalized.light?.components)
        assertEquals(
            ReportStatus.Modulated,
            normalized.report.entries.first { it.path == "control.components.rules[0].variant" }.status,
        )

        val blank =
            resolve(
                componentIntent(
                    listOf(
                        ComponentRule(
                            component = ComponentId.Surface,
                            variant = VariantId("  "),
                            patch = ComponentStylePatch(radius = RadiusTokenPath.Level2),
                        ),
                    ),
                ),
            )

        assertEquals(
            ReportStatus.Rejected,
            blank.report.entries.first { it.path == "control.components.rules[0].variant" }.status,
        )
    }

    @Test
    fun emptyModeTargetsFallBackToBothModes() {
        val pair =
            resolve(BasisIntent(control = ControlIntent(mode = ModeControl(targets = emptySet()))))

        assertNotNull(pair.light)
        assertNotNull(pair.dark)
        assertEquals(
            ReportStatus.Modulated,
            pair.report.entries.first { it.path == "control.mode.targets" }.status,
        )
    }

    @Test
    fun nonFiniteFontScaleFallsBackToOne() {
        val pair = resolve(BasisIntent(), BasisEnvironment(fontScale = Float.NaN))

        assertNotNull(pair.light)
        assertEquals(
            ReportStatus.Modulated,
            pair.report.entries.first { it.path == "environment.fontScale" }.status,
        )
    }

    @Test
    fun pinnedColorsAreNeverMutatedByEnforcement() {
        val surface = Oklch(0.5f, 0.02f, 255f)
        val content = Oklch(0.55f, 0.02f, 255f)
        val intent =
            BasisIntent(
                control =
                    ControlIntent(
                        tokens =
                            TokenOverrides.fromPaths(
                                "color.surface.default" to OverrideValue.Color(surface),
                                "color.content.default" to OverrideValue.Color(content),
                            ),
                        components =
                            ComponentOverrides(
                                rules =
                                    listOf(
                                        ComponentRule(
                                            component = ComponentId.Surface,
                                            patch =
                                                ComponentStylePatch(
                                                    surface = ColorTokenPath.SurfaceDefault,
                                                    content = ColorTokenPath.ContentDefault,
                                                ),
                                        ),
                                    ),
                            ),
                    ),
            )

        val pair = resolve(intent)
        val light = pair.light
        assertNotNull(light)
        assertEquals(surface, light.color.surface.default)
        assertEquals(content, light.color.content.default)

        val entry = light.components.entries.first { it.component == ComponentId.Surface }
        assertEquals(surface, entry.style.surface)
        assertEquals(content, entry.style.content)
        assertTrue(
            pair.report.entries.any { it.status == ReportStatus.ContrastViolation },
            "dual-pinned low-contrast pair must be reported, not repaired",
        )
    }

    @Test
    fun fuzzedMalformedIntentsNeverThrow() {
        val random = Random(42)
        val ratios = listOf(Float.NaN, Float.POSITIVE_INFINITY, -1f, 0f, 0.5f, 1f, 4.5f, 21f, 100f)
        val biases = listOf(Float.NaN, Float.NEGATIVE_INFINITY, -5f, -1f, 0f, 1f, 5f)
        val scales = listOf(Float.NaN, Float.POSITIVE_INFINITY, -1f, 0f, 1f, 1.5f)

        repeat(200) {
            val intent =
                BasisIntent(
                    identity =
                        IdentityIntent(
                            brandColor =
                                if (random.nextBoolean()) ColorSpec.Hex("#6750A4") else ColorSpec.Hex("junk"),
                        ),
                    control =
                        ControlIntent(
                            mode =
                                ModeControl(
                                    targets =
                                        listOf<Set<ThemeMode>>(
                                            setOf(ThemeMode.Light),
                                            setOf(ThemeMode.Dark),
                                            emptySet(),
                                        )
                                            .random(random),
                                ),
                            constraints =
                                ConstraintsControl(
                                    minContrast = ContrastConstraint(ratios.random(random)),
                                    minTouchTarget = TouchTargetConstraint(DpValue(random.nextFloat() * 64f)),
                                    spacing =
                                        MinMaxLevels(
                                            min = DpValue(random.nextFloat() * 32f),
                                            max = DpValue(random.nextFloat() * 32f),
                                        ),
                                    motion = MotionConstraint(maxDurationBias = biases.random(random)),
                                ),
                        ),
                )
            val environment =
                BasisEnvironment(
                    fontScale = scales.random(random),
                    reducedMotion = random.nextBoolean(),
                    highContrast = random.nextBoolean(),
                )

            val pair = resolve(intent, environment)

            assertTrue(pair.light != null || pair.dark != null)
        }
    }

    private fun constraintsIntent(constraints: ConstraintsControl): BasisIntent =
        BasisIntent(control = ControlIntent(constraints = constraints))

    private fun componentIntent(rules: List<ComponentRule>): BasisIntent =
        BasisIntent(control = ControlIntent(components = ComponentOverrides(rules = rules)))

    private enum class TestSurfaceEnum {
        Primary,
    }
}

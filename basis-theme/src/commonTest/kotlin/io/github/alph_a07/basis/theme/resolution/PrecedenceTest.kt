package io.github.alph_a07.basis.theme.resolution

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.contrastRatio
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.BrandPresence
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.DensityFeel
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.intent.SupportingColors
import io.github.alph_a07.basis.theme.intent.TypographyFeel
import io.github.alph_a07.basis.theme.intent.TypographyIdentity
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.intent.controls.ContrastConstraint
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.resolution.report.TokenOrigin
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import io.github.alph_a07.basis.theme.tokens.typography.GoogleFontId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Precedence chain: `control` over `design`/`identity` over derived defaults.
 *
 * Every applied override and enforcement repair must be auditable in the report.
 */
class PrecedenceTest {

    @Test
    fun controlOverrideReportsItsWinOnceAcrossModes() {
        val intent =
            BasisIntent(
                control =
                    ControlIntent(
                        tokens = TokenOverrides.fromPaths("spacing.level4" to OverrideValue.Dp(DpValue(20f))),
                    ),
            )

        val pair = resolve(intent)

        val entries =
            pair.report.entries.filter {
                it.path == "spacing.level4" && it.stage == ResolutionStage.Control
            }
        assertEquals(1, entries.size)
        assertEquals(ReportStatus.Honored, entries.single().status)
        assertEquals(DpValue(20f), pair.light?.spacing?.level4)
        assertEquals(DpValue(20f), pair.dark?.spacing?.level4)
    }

    @Test
    fun controlBeatsDesignDerivedSpacing() {
        val intent =
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                design = DesignIntent(density = DensityFeel.Compact),
                control =
                    ControlIntent(
                        tokens = TokenOverrides.fromPaths("spacing.level4" to OverrideValue.Dp(DpValue(40f))),
                    ),
            )

        val pair = resolve(intent)

        assertEquals(DpValue(40f), pair.light?.spacing?.level4)
    }

    @Test
    fun identityTypographyPinBeatsDesignDerivation() {
        val pin = FontFamilyRef.Catalog(GoogleFontId("inter"))
        val intent =
            BasisIntent(
                identity = IdentityIntent(typography = TypographyIdentity(structure = pin)),
                design = DesignIntent(typography = TypographyFeel.Editorial),
            )

        val pair = resolve(intent)
        val assignments = pair.report.fontAssignments

        assertEquals(pin, assignments.structure)
        assertEquals(
            ReportStatus.Honored,
            pair.report.entries.first { it.path == "typography.structure" }.status,
        )
    }

    @Test
    fun designFeelsBeatDerivedDefaultsAndDefaultsMatchBase() {
        val compact = resolve(BasisIntent(design = DesignIntent(density = DensityFeel.Compact)))
        val plain = resolve(BasisIntent())
        val balanced = resolve(BasisIntent(design = DesignIntent()))

        val compactSpacing = compact.light?.spacing?.level4?.value ?: 0f
        val plainSpacing = plain.light?.spacing?.level4?.value ?: 0f

        assertTrue(compactSpacing < plainSpacing, "compact feel must beat the derived default spacing")
        assertEquals(plain.light?.spacing, balanced.light?.spacing)
    }

    @Test
    fun supportingAnchorsAppearAsBrandGradientStops() {
        val intent =
            BasisIntent(
                identity =
                    IdentityIntent(
                        brandColor = ColorSpec.Hex("#6750A4"),
                        supportingColors =
                            SupportingColors(
                                secondary = ColorSpec.Hex("#388E3C"),
                                tertiary = ColorSpec.Hex("#F57C00"),
                                quaternary = ColorSpec.Hex("#7B1FA2"),
                            ),
                    ),
            )

        val pair = resolve(intent)
        val gradient = pair.light?.color?.gradient?.brand
        val stops = gradient?.stops

        assertEquals(4, stops?.size)
        assertEquals(0f, stops?.first()?.offset)
        assertEquals(1f, stops?.last()?.offset)
    }

    @Test
    fun dominantPresenceTintsDefaultSurfaceMoreThanBalanced() {
        fun defaultChroma(presence: BrandPresence): Float {
            val intent =
                BasisIntent(
                    identity =
                        IdentityIntent(
                            brandColor = ColorSpec.Hex("#6750A4"),
                            presence = presence,
                        ),
                )

            val surface = resolve(intent).light?.color?.surface

            return surface?.default?.c ?: 0f
        }

        assertTrue(
            defaultChroma(BrandPresence.Dominant) > defaultChroma(BrandPresence.Balanced),
            "dominant presence must tint the default surface harder than balanced.",
        )
    }

    @Test
    fun constraintsRepairDerivedTokensAndReportIt() {
        val intent =
            BasisIntent(
                control = ControlIntent(constraints = ConstraintsControl(minContrast = ContrastConstraint(21f))),
            )

        val pair = resolve(intent)
        val light = pair.light
        assertNotNull(light)

        assertTrue(
            contrastRatio(light.color.content.default, light.color.surface.default) >= 6.9f,
            "authored contrast floor must repair derived tokens",
        )
        assertTrue(
            pair.report.entries.any { it.status == ReportStatus.OverriddenByConstraint },
            "enforcement repairs must be reported",
        )
    }

    @Test
    fun provenanceTracesWinningAxisPerToken() {
        val branded = resolve(BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4"))))

        assertEquals(TokenOrigin.Identity, branded.report.provenance[ThemeMode.Light]?.get("color.brand.primary"))
        assertEquals(null, branded.report.provenance[ThemeMode.Light]?.get("color.surface.default"))

        val overridden =
            resolve(
                BasisIntent(
                    control =
                        ControlIntent(
                            tokens =
                                TokenOverrides.fromPaths(
                                    "spacing.level4" to OverrideValue.Dp(DpValue(20f)),
                                ),
                        ),
                ),
            )

        assertEquals(TokenOrigin.Override, overridden.report.provenance[ThemeMode.Light]?.get("spacing.level4"))
        assertEquals(TokenOrigin.Override, overridden.report.provenance[ThemeMode.Dark]?.get("spacing.level4"))

        val repaired =
            resolve(
                BasisIntent(
                    control =
                        ControlIntent(constraints = ConstraintsControl(minContrast = ContrastConstraint(21f))),
                ),
            )

        assertEquals(
            TokenOrigin.Enforce,
            repaired.report.provenance[ThemeMode.Light]?.get("color.content.default"),
        )
    }

    @Test
    fun typographyPinProvenanceIsIdentity() {
        val pin = TypographyIdentity(structure = FontFamilyRef.Catalog(GoogleFontId("inter")))
        val pair = resolve(BasisIntent(identity = IdentityIntent(typography = pin)))

        assertEquals(
            TokenOrigin.Identity,
            pair.report.provenance[ThemeMode.Light]?.get("typography.structure.level1"),
        )
        assertEquals(null, pair.report.provenance[ThemeMode.Light]?.get("typography.content.level1"))
    }

    @Test
    fun translucentFinishRepairsContentAgainstWorstCaseBackdrop() {
        val finish =
            SurfaceFinish.Translucent(
                alpha = 0.4f,
                blurRadius = DpValue(12f),
                fallbackSurface = Oklch(0.98f, 0.01f, 255f),
            )
        val intent =
            BasisIntent(
                control =
                    ControlIntent(
                        components =
                            ComponentOverrides(
                                rules =
                                    listOf(
                                        ComponentRule(
                                            component = ComponentId.Surface,
                                            patch = ComponentStylePatch(finish = finish),
                                        ),
                                    ),
                            ),
                    ),
            )

        val pair = resolve(intent)
        val entry = pair.light?.components?.entries?.first { it.component == ComponentId.Surface }

        assertNotNull(entry?.style?.content)
        assertTrue(
            pair.report.entries.any {
                it.path.startsWith("components.surface") && it.status == ReportStatus.OverriddenByConstraint
            },
            "translucent worst-case repair must be reported",
        )
    }

    @Test
    fun translucentFinishReportsPinnedContentViolation() {
        val finish =
            SurfaceFinish.Translucent(
                alpha = 0.4f,
                blurRadius = DpValue(12f),
                fallbackSurface = Oklch(0.98f, 0.01f, 255f),
            )
        val intent =
            BasisIntent(
                control =
                    ControlIntent(
                        components =
                            ComponentOverrides(
                                rules =
                                    listOf(
                                        ComponentRule(
                                            component = ComponentId.Surface,
                                            patch =
                                                ComponentStylePatch(
                                                    content = ColorTokenPath.ContentDefault,
                                                    finish = finish,
                                                ),
                                        ),
                                    ),
                            ),
                    ),
            )

        val pair = resolve(intent)
        val light = pair.light
        assertNotNull(light)
        val entry = light.components.entries.first { it.component == ComponentId.Surface }

        assertEquals(light.color.content.default, entry.style.content)
        assertTrue(
            pair.report.entries.any { it.status == ReportStatus.ContrastViolation },
            "pinned content failing a worst-case backdrop must be reported, not moved",
        )
    }
}

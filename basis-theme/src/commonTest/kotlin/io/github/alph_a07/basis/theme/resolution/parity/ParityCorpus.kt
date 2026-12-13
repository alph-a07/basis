package io.github.alph_a07.basis.theme.resolution.parity

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.SpValue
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
import io.github.alph_a07.basis.theme.intent.RadiusFeel
import io.github.alph_a07.basis.theme.intent.SupportingColors
import io.github.alph_a07.basis.theme.intent.TactileFeel
import io.github.alph_a07.basis.theme.intent.TypographyFeel
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.intent.controls.ContrastConstraint
import io.github.alph_a07.basis.theme.intent.controls.ModeControl
import io.github.alph_a07.basis.theme.intent.controls.MotionConstraint
import io.github.alph_a07.basis.theme.intent.controls.TouchTargetConstraint
import io.github.alph_a07.basis.theme.intent.controls.TypographyConstraints
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath

data class CorpusCase(
    val id: String,
    val intent: BasisIntent,
    val environment: BasisEnvironment = BasisEnvironment.DEFAULT,
)

object ParityCorpus {
    val cases: List<CorpusCase> = buildCorpus()

    @Suppress("LongMethod")
    private fun buildCorpus(): List<CorpusCase> {
        val list = mutableListOf<CorpusCase>()

        // 1. Empty / Default
        list += CorpusCase("empty_default", BasisIntent())

        // 2. Each design feel value, one axis at a time
        for (feel in DensityFeel.entries) {
            list += CorpusCase("density_${feel.name.lowercase()}", BasisIntent(design = DesignIntent(density = feel)))
        }
        for (feel in RadiusFeel.entries) {
            list += CorpusCase("radius_${feel.name.lowercase()}", BasisIntent(design = DesignIntent(radius = feel)))
        }
        for (feel in TypographyFeel.entries) {
            list +=
                CorpusCase(
                    "typography_${feel.name.lowercase()}",
                    BasisIntent(design = DesignIntent(typography = feel)),
                )
        }
        for (feel in MotionFeel.entries) {
            list += CorpusCase("motion_${feel.name.lowercase()}", BasisIntent(design = DesignIntent(motion = feel)))
        }
        for (feel in TactileFeel.entries) {
            list += CorpusCase("tactile_${feel.name.lowercase()}", BasisIntent(design = DesignIntent(tactile = feel)))
        }

        // 3. Design feel combinations
        list +=
            CorpusCase(
                "design_compact_sharp",
                BasisIntent(design = DesignIntent(density = DensityFeel.Compact, radius = RadiusFeel.Sharp)),
            )
        list +=
            CorpusCase(
                "design_spacious_rounded",
                BasisIntent(design = DesignIntent(density = DensityFeel.Spacious, radius = RadiusFeel.Rounded)),
            )
        list +=
            CorpusCase(
                "design_editorial_spring",
                BasisIntent(
                    design =
                        DesignIntent(
                            typography = TypographyFeel.Editorial,
                            motion = MotionFeel.Spring,
                            tactile = TactileFeel.Plush,
                        ),
                ),
            )
        list +=
            CorpusCase(
                "design_calm_restrained",
                BasisIntent(
                    design =
                        DesignIntent(
                            typography = TypographyFeel.Restrained,
                            motion = MotionFeel.Calm,
                            tactile = TactileFeel.Subtle,
                        ),
                ),
            )

        // 5b. Environment variations
        list +=
            CorpusCase(
                "environment_high_contrast",
                BasisIntent(),
                environment = BasisEnvironment(highContrast = true),
            )
        list +=
            CorpusCase(
                "environment_reduced_motion",
                BasisIntent(),
                environment = BasisEnvironment(reducedMotion = true),
            )

        // 6. Brand Colors
        list +=
            CorpusCase(
                "brand_malformed_hex",
                BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("not-a-color"))),
            )
        list +=
            CorpusCase(
                "brand_achromatic_gray",
                BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("#808080"))),
            )
        list +=
            CorpusCase(
                "brand_achromatic_black",
                BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("#000000"))),
            )
        list +=
            CorpusCase(
                "brand_achromatic_white",
                BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("#FFFFFF"))),
            )
        list +=
            CorpusCase(
                "brand_out_of_gamut_high_chroma",
                BasisIntent(identity = IdentityIntent(brandColor = Oklch(0.7f, 0.45f, 150f))),
            )
        list +=
            CorpusCase(
                "brand_with_supporting_single",
                BasisIntent(
                    identity =
                        IdentityIntent(
                            brandColor = ColorSpec.Hex("#1976D2"),
                            supportingColors = SupportingColors(secondary = ColorSpec.Hex("#388E3C")),
                        ),
                ),
            )
        list +=
            CorpusCase(
                "brand_with_supporting_three",
                BasisIntent(
                    identity =
                        IdentityIntent(
                            brandColor = ColorSpec.Hex("#1976D2"),
                            supportingColors =
                                SupportingColors(
                                    secondary = ColorSpec.Hex("#388E3C"),
                                    tertiary = ColorSpec.Hex("#F57C00"),
                                    quaternary = ColorSpec.Hex("#7B1FA2"),
                                ),
                        ),
                ),
            )
        list +=
            CorpusCase(
                "brand_with_supporting_partial",
                BasisIntent(
                    identity =
                        IdentityIntent(
                            brandColor = ColorSpec.Hex("#1976D2"),
                            supportingColors = SupportingColors(quaternary = ColorSpec.Hex("#D32F2F")),
                        ),
                ),
            )
        for (presence in BrandPresence.entries) {
            list +=
                CorpusCase(
                    "brand_presence_${presence.name.lowercase()}",
                    BasisIntent(
                        identity =
                            IdentityIntent(
                                brandColor = ColorSpec.Hex("#0066CC"),
                                presence = presence,
                            ),
                    ),
                )
        }
        list +=
            CorpusCase(
                "brand_derive_colors_false",
                BasisIntent(identity = IdentityIntent(deriveColors = false)),
            )

        // 7. Design feel extremes
        list +=
            CorpusCase(
                "feels_extreme_positive",
                BasisIntent(
                    design =
                        DesignIntent(
                            density = DensityFeel.Compact,
                            radius = RadiusFeel.Rounded,
                            typography = TypographyFeel.Editorial,
                            motion = MotionFeel.Spring,
                            tactile = TactileFeel.Plush,
                        ),
                ),
            )
        list +=
            CorpusCase(
                "feels_extreme_negative",
                BasisIntent(
                    design =
                        DesignIntent(
                            density = DensityFeel.Spacious,
                            radius = RadiusFeel.Sharp,
                            typography = TypographyFeel.Restrained,
                            motion = MotionFeel.Calm,
                            tactile = TactileFeel.Subtle,
                        ),
                ),
            )
        list +=
            CorpusCase(
                "feels_extreme_mixed",
                BasisIntent(
                    design =
                        DesignIntent(
                            density = DensityFeel.Compact,
                            radius = RadiusFeel.Sharp,
                            typography = TypographyFeel.Editorial,
                            motion = MotionFeel.Calm,
                            tactile = TactileFeel.Plush,
                        ),
                ),
            )

        // 8. Constraints
        list +=
            CorpusCase(
                "constraints_high_contrast",
                BasisIntent(
                    control =
                        ControlIntent(
                            constraints =
                                ConstraintsControl(
                                    minContrast = ContrastConstraint(7.0f),
                                ),
                        ),
                ),
            )
        list +=
            CorpusCase(
                "constraints_touch_target_and_scale",
                BasisIntent(
                    control =
                        ControlIntent(
                            constraints =
                                ConstraintsControl(
                                    minTouchTarget = TouchTargetConstraint(DpValue(56f)),
                                    typography = TypographyConstraints(minReadableSize = SpValue(14f)),
                                ),
                        ),
                ),
            )
        list +=
            CorpusCase(
                "constraints_motion_reduced",
                BasisIntent(
                    control =
                        ControlIntent(
                            constraints =
                                ConstraintsControl(
                                    motion = MotionConstraint(preferReducedMotion = true),
                                ),
                        ),
                ),
            )

        // 9. Mode combinations
        list +=
            CorpusCase(
                "mode_light_only",
                BasisIntent(control = ControlIntent(mode = ModeControl(targets = setOf(ThemeMode.Light)))),
            )
        list +=
            CorpusCase(
                "mode_dark_only",
                BasisIntent(control = ControlIntent(mode = ModeControl(targets = setOf(ThemeMode.Dark)))),
            )
        list +=
            CorpusCase(
                "mode_light_and_dark",
                BasisIntent(
                    control = ControlIntent(mode = ModeControl(targets = setOf(ThemeMode.Light, ThemeMode.Dark))),
                ),
            )

        // 10. Overrides
        list +=
            CorpusCase(
                "overrides_token_color_and_radius",
                BasisIntent(
                    control =
                        ControlIntent(
                            tokens =
                                TokenOverrides(
                                    paths =
                                        mapOf(
                                            ColorTokenPath.BrandPrimary.path to
                                                OverrideValue.Color(Oklch(0.4f, 0.2f, 250f)),
                                            RadiusTokenPath.Level4.path to OverrideValue.Dp(DpValue(16f)),
                                            SpacingTokenPath.Level4.path to OverrideValue.Dp(DpValue(24f)),
                                        ),
                                ),
                        ),
                ),
            )

        return list
    }
}

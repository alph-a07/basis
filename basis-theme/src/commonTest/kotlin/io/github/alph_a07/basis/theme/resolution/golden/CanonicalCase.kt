package io.github.alph_a07.basis.theme.resolution.golden

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.DurationValue
import io.github.alph_a07.basis.theme.core.EmValue
import io.github.alph_a07.basis.theme.core.FontWeightValue
import io.github.alph_a07.basis.theme.core.LineHeightValue
import io.github.alph_a07.basis.theme.core.SpValue
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.motion.EasingKind
import io.github.alph_a07.basis.theme.core.motion.MotionSpec
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.DensityFeel
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.intent.MotionFeel
import io.github.alph_a07.basis.theme.intent.RadiusFeel
import io.github.alph_a07.basis.theme.intent.TactileFeel
import io.github.alph_a07.basis.theme.intent.TypographyFeel
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.intent.controls.ContrastConstraint
import io.github.alph_a07.basis.theme.intent.controls.DarkSurfaceStyle
import io.github.alph_a07.basis.theme.intent.controls.ModeControl
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.scalars.ShadowLayer
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import io.github.alph_a07.basis.theme.tokens.typography.GoogleFontId
import io.github.alph_a07.basis.theme.tokens.typography.TypeColorRef
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole

/**
 * One canonical resolution input shared by the golden snapshot and invariant suites.
 *
 * @property id Stable golden file stem and mismatch label.
 * @property intent Consumer intent under test.
 * @property environment Host environment supplied alongside the intent.
 */
internal data class CanonicalCase(
    val id: String,
    val intent: BasisIntent,
    val environment: BasisEnvironment = BasisEnvironment.DEFAULT,
)

/** Canonical intents every cross-corpus suite must resolve identically on JVM and JS. */
internal val canonicalCases: List<CanonicalCase> =
    listOf(
        CanonicalCase("empty_default", BasisIntent()),

        CanonicalCase(
            "brand_only_light",
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                control = ControlIntent(mode = ModeControl(targets = setOf(ThemeMode.Light))),
            ),
        ),
        CanonicalCase(
            "brand_only_dark",
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                control = ControlIntent(mode = ModeControl(targets = setOf(ThemeMode.Dark))),
            ),
        ),

        CanonicalCase("design_balanced", BasisIntent(design = DesignIntent())),
        CanonicalCase(
            "design_compact_sharp",
            BasisIntent(design = DesignIntent(density = DensityFeel.Compact, radius = RadiusFeel.Sharp)),
        ),
        CanonicalCase(
            "design_spacious_rounded_editorial",
            BasisIntent(
                design =
                    DesignIntent(
                        density = DensityFeel.Spacious,
                        radius = RadiusFeel.Rounded,
                        typography = TypographyFeel.Editorial,
                    ),
            ),
        ),
        CanonicalCase(
            "design_calm_subtle",
            BasisIntent(design = DesignIntent(motion = MotionFeel.Calm, tactile = TactileFeel.Subtle)),
        ),
        CanonicalCase(
            "design_spring_plush",
            BasisIntent(design = DesignIntent(motion = MotionFeel.Spring, tactile = TactileFeel.Plush)),
        ),

        CanonicalCase(
            "high_contrast",
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                control = ControlIntent(constraints = ConstraintsControl(minContrast = ContrastConstraint(7f))),
            ),
        ),

        CanonicalCase("all_pinned", allPinnedIntent()),

        CanonicalCase(
            "environment_high_contrast",
            BasisIntent(),
            environment = BasisEnvironment(highContrast = true),
        ),
        CanonicalCase(
            "environment_reduced_motion",
            BasisIntent(),
            environment = BasisEnvironment(reducedMotion = true),
        ),

        CanonicalCase(
            "oled_black",
            BasisIntent(
                control =
                    ControlIntent(
                        mode =
                            ModeControl(
                                darkSurface = DarkSurfaceStyle.OledBlack,
                            ),
                    ),
            ),
        ),

        CanonicalCase(
            "design_all_feels",
            BasisIntent(
                design =
                    DesignIntent(
                        density = DensityFeel.Spacious,
                        radius = RadiusFeel.Sharp,
                        typography = TypographyFeel.Restrained,
                        motion = MotionFeel.Spring,
                        tactile = TactileFeel.Plush,
                    ),
            ),
        ),
    )

private fun allPinnedIntent(): BasisIntent =
    BasisIntent(
        control =
            ControlIntent(
                tokens =
                    TokenOverrides.fromPaths(
                        "color.surface.default" to OverrideValue.Color(Oklch(0.98f, 0.0075f, 255f)),
                        "color.content.default" to OverrideValue.Color(Oklch(0.2f, 0.03f, 255f)),
                        "spacing.level4" to OverrideValue.Dp(DpValue(16f)),
                        "radius.level4" to OverrideValue.Dp(DpValue(10f)),
                        "depth.level4" to
                            OverrideValue.Depth(
                                DepthSpec(
                                    elevation = DpValue(8f),
                                    layers =
                                        listOf(
                                            ShadowLayer(
                                                offsetX = DpValue(0f),
                                                offsetY = DpValue(4f),
                                                blur = DpValue(24f),
                                                spread = DpValue(0f),
                                                color = Oklch(0f, 0f, 0f),
                                                alpha = 0.2f,
                                            ),
                                        ),
                                ),
                            ),
                        "motion.feedback" to
                            OverrideValue.Motion(
                                MotionSpec(duration = DurationValue(120L), easing = EasingKind.Standard),
                            ),
                        "typography.content.level1" to
                            OverrideValue.Typography(
                                TypeRole(
                                    family = FontFamilyRef.Catalog(GoogleFontId("inter")),
                                    size = SpValue(17f),
                                    weight = FontWeightValue(400),
                                    lineHeight = LineHeightValue(1.5f),
                                    letterSpacing = EmValue(0f),
                                    color = TypeColorRef.ContentDefault,
                                ),
                            ),
                    ),
            ),
    )

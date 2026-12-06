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
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.DomainIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.intent.InteractionPattern
import io.github.alph_a07.basis.theme.intent.MoodIntent
import io.github.alph_a07.basis.theme.intent.MoodPreset
import io.github.alph_a07.basis.theme.intent.ProductDomain
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.intent.controls.ContrastConstraint
import io.github.alph_a07.basis.theme.intent.controls.ModeControl
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import io.github.alph_a07.basis.theme.tokens.typography.GoogleFontId
import io.github.alph_a07.basis.theme.tokens.typography.TypeColorRef
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole

/**
 * One canonical resolution input shared by the golden snapshot and invariant suites.
 *
 * @property id Stable golden file stem and mismatch label.
 * @property intent Consumer intent under test.
 */
internal data class CanonicalCase(
    val id: String,
    val intent: BasisIntent,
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

        CanonicalCase("mood_preset_neutral", BasisIntent(mood = MoodIntent(preset = MoodPreset.Neutral))),
        CanonicalCase("mood_preset_calm", BasisIntent(mood = MoodIntent(preset = MoodPreset.Calm))),
        CanonicalCase("mood_preset_professional", BasisIntent(mood = MoodIntent(preset = MoodPreset.Professional))),
        CanonicalCase("mood_preset_bold", BasisIntent(mood = MoodIntent(preset = MoodPreset.Bold))),
        CanonicalCase("mood_preset_playful", BasisIntent(mood = MoodIntent(preset = MoodPreset.Playful))),
        CanonicalCase("mood_preset_minimal", BasisIntent(mood = MoodIntent(preset = MoodPreset.Minimal))),
        CanonicalCase("mood_preset_expressive", BasisIntent(mood = MoodIntent(preset = MoodPreset.Expressive))),

        CanonicalCase(
            "high_contrast",
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                control = ControlIntent(constraints = ConstraintsControl(minContrast = ContrastConstraint(7f))),
            ),
        ),

        CanonicalCase("all_pinned", allPinnedIntent()),

        CanonicalCase(
            "domain_heavy",
            BasisIntent(
                domain =
                    DomainIntent(
                        domains =
                            setOf(
                                ProductDomain.Finance,
                                ProductDomain.Commerce,
                                ProductDomain.Social,
                                ProductDomain.Media,
                            ),
                        interactions =
                            setOf(
                                InteractionPattern.DataNavigation,
                                InteractionPattern.CheckoutCommerce,
                                InteractionPattern.ChatMessaging,
                                InteractionPattern.ContentFeed,
                            ),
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
                                    shadowAlpha = 0.2f,
                                    shadowBlur = DpValue(24f),
                                    shadowYOffset = DpValue(4f),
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

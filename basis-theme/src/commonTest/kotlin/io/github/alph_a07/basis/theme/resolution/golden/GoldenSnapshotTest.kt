package io.github.alph_a07.basis.theme.resolution.golden

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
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
import io.github.alph_a07.basis.theme.resolution.resolve
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

/**
 * Golden snapshot tests for the theme resolution pipeline.
 *
 * Tests resolve() for canonical intents and compare the serialized JSON output
 * against golden files in src/commonTest/resources/golden/.
 *
 * To regenerate golden files, run with the UPDATE_GOLDEN=1 environment variable:
 *   UPDATE_GOLDEN=1 ./gradlew :basis-theme:jvmTest --tests "*.GoldenSnapshotTest"
 *   UPDATE_GOLDEN=1 ./gradlew :basis-theme:jsNodeTest --tests "*.GoldenSnapshotTest"
 */
class GoldenSnapshotTest {

    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = false
        }

    private data class GoldenCase(
        val id: String,
        val intent: BasisIntent,
    )

    private val cases =
        listOf<GoldenCase>(
            // 1. Empty / Default
            GoldenCase("empty_default", BasisIntent()),

            // 2. Brand-only light and dark
            GoldenCase(
                "brand_only_light",
                BasisIntent(
                    identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                    control = ControlIntent(mode = ModeControl(targets = setOf(ThemeMode.Light))),
                ),
            ),
            GoldenCase(
                "brand_only_dark",
                BasisIntent(
                    identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                    control = ControlIntent(mode = ModeControl(targets = setOf(ThemeMode.Dark))),
                ),
            ),

            // 3. Each MoodPreset
            GoldenCase("mood_preset_neutral", BasisIntent(mood = MoodIntent(preset = MoodPreset.Neutral))),
            GoldenCase("mood_preset_calm", BasisIntent(mood = MoodIntent(preset = MoodPreset.Calm))),
            GoldenCase("mood_preset_professional", BasisIntent(mood = MoodIntent(preset = MoodPreset.Professional))),
            GoldenCase("mood_preset_bold", BasisIntent(mood = MoodIntent(preset = MoodPreset.Bold))),
            GoldenCase("mood_preset_playful", BasisIntent(mood = MoodIntent(preset = MoodPreset.Playful))),
            GoldenCase("mood_preset_minimal", BasisIntent(mood = MoodIntent(preset = MoodPreset.Minimal))),
            GoldenCase("mood_preset_expressive", BasisIntent(mood = MoodIntent(preset = MoodPreset.Expressive))),

            // 4. High contrast (WCAG AAA 7:1)
            GoldenCase(
                "high_contrast",
                BasisIntent(
                    identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                    control = ControlIntent(constraints = ConstraintsControl(minContrast = ContrastConstraint(7f))),
                ),
            ),

            // 5. All-pinned (explicit tokens via TokenOverrides)
            GoldenCase(
                "all_pinned",
                BasisIntent(
                    control =
                        ControlIntent(
                            tokens =
                                io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides.fromPaths(
                                    "color.surface.default" to
                                        io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue.Color(
                                            Oklch(0.98f, 0.0075f, 255f),
                                        ),
                                    "color.content.default" to
                                        io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue.Color(
                                            Oklch(0.2f, 0.03f, 255f),
                                        ),
                                    "spacing.level4" to
                                        io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue.Dp(
                                            io.github.alph_a07.basis.theme.core.DpValue(16f),
                                        ),
                                    "radius.level4" to
                                        io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue.Dp(
                                            io.github.alph_a07.basis.theme.core.DpValue(10f),
                                        ),
                                ),
                        ),
                ),
            ),

            // 6. Domain-heavy (multiple domains + interactions)
            GoldenCase(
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

    @Test
    fun goldenSnapshotsMatch() {
        val mismatches = mutableListOf<String>()

        for (goldenCase in cases) {
            val pair = resolve(goldenCase.intent)
            val actualJson = json.encodeToString(pair)
            val actualJsonElement = json.parseToJsonElement(actualJson)

            // On JS, readGolden returns null and updateMode is false, so we skip comparison
            // and just verify resolution produces valid JSON.
            val expectedJson = readGolden(goldenCase.id)
            if (expectedJson == null) {
                if (updateMode()) {
                    writeGolden(goldenCase.id, actualJson)
                    println("Updated golden: ${goldenCase.id}")
                }
                // On JS or when golden missing, just verify JSON is well-formed and non-empty
                assertTrue(actualJson.isNotBlank(), "Resolution produced empty JSON for ${goldenCase.id}")
                assertTrue(
                    actualJson.startsWith("{") && actualJson.endsWith("}"),
                    "Resolution produced invalid JSON for ${goldenCase.id}",
                )
            } else {
                // Normalize both by parsing and re-serializing with the same instance config
                val expectedJsonElement = json.parseToJsonElement(expectedJson)
                val expectedNormalized = json.encodeToString(expectedJsonElement)
                val actualNormalized = json.encodeToString(actualJsonElement)
                if (expectedNormalized != actualNormalized) {
                    mismatches += "Golden mismatch for '${goldenCase.id}' (see diff below):\n" +
                        diffStrings(expectedNormalized, actualNormalized)
                }
            }
        }

        if (updateMode()) {
            println("All golden files updated in ${goldenDir()}")
        } else {
            assertTrue(
                mismatches.isEmpty(),
                "Found ${mismatches.size} golden mismatch(es):\n" + mismatches.joinToString("\n\n"),
            )
        }
    }

    private fun diffStrings(expected: String, actual: String): String {
        val expLines = expected.lines().toList()
        val actLines = actual.lines().toList()
        val diffs = mutableListOf<String>()
        val maxLines = maxOf(expLines.size, actLines.size)

        for (i in 0 until maxLines) {
            val exp = expLines.getOrNull(i)
            val act = actLines.getOrNull(i)
            if (exp != act) {
                diffs += "  Line $i:\n    expected: $exp\n    actual:   $act"
            }
        }

        return diffs.joinToString("\n")
    }
}

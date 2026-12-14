package io.github.alph_a07.basis.theme.resolution

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.contrastRatio
import io.github.alph_a07.basis.theme.core.motion.EasingKind
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.BrandPresence
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.intent.MotionFeel
import io.github.alph_a07.basis.theme.intent.NeutralTone
import io.github.alph_a07.basis.theme.intent.TypographyFeel
import io.github.alph_a07.basis.theme.intent.TypographyIdentity
import io.github.alph_a07.basis.theme.intent.controls.DarkSurfaceStyle
import io.github.alph_a07.basis.theme.resolution.constants.BaseTables
import io.github.alph_a07.basis.theme.resolution.enforce.ContrastPair
import io.github.alph_a07.basis.theme.resolution.enforce.ownedContrastPairs
import io.github.alph_a07.basis.theme.resolution.golden.canonicalCases
import io.github.alph_a07.basis.theme.resolution.parity.ParityCorpus
import io.github.alph_a07.basis.theme.tokens.color.ColorTokens
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import io.github.alph_a07.basis.theme.tokens.core.ResolvedThemePair
import io.github.alph_a07.basis.theme.tokens.core.resolveIn
import io.github.alph_a07.basis.theme.tokens.scalars.RadiusTokens
import io.github.alph_a07.basis.theme.tokens.scalars.SpacingTokens
import io.github.alph_a07.basis.theme.tokens.typography.ContentType
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import io.github.alph_a07.basis.theme.tokens.typography.GoogleFontId
import io.github.alph_a07.basis.theme.tokens.typography.MetadataType
import io.github.alph_a07.basis.theme.tokens.typography.StructureType
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Cross-corpus invariants the resolution pipeline must hold for every canonical intent.
 *
 * The suite runs on JVM and JS over the parity corpus plus the canonical golden intents. Invariants
 * that the pipeline does not yet guarantee are deliberately absent; they are added by the stage that
 * makes them true.
 */
class ThemeInvariantsTest {

    private val corpus: List<Pair<String, BasisIntent>> =
        ParityCorpus.cases.map { it.id to it.intent } + canonicalCases.map { it.id to it.intent }

    @Test
    fun resolutionIsDeterministic() {
        val failures = mutableListOf<String>()

        for ((id, intent) in corpus) {
            if (resolve(intent) != resolve(intent)) {
                failures += "$id: two resolutions of the same intent differ."
            }
        }

        assertTrue(failures.isEmpty(), "Determinism violations:\n" + failures.joinToString("\n"))
    }

    @Test
    fun surfaceLightnessHierarchyHolds() {
        val failures = mutableListOf<String>()

        for ((id, intent) in corpus) {
            failures += surfaceHierarchyViolations(id, intent, resolve(intent))
        }

        assertTrue(failures.isEmpty(), "Surface hierarchy violations:\n" + failures.joinToString("\n"))
    }

    @Test
    fun ownedContrastPairsMeetFloor() {
        val failures = mutableListOf<String>()

        for ((id, intent) in corpus) {
            failures += contrastViolations(id, intent, resolve(intent))
        }

        assertTrue(failures.isEmpty(), "Contrast violations:\n" + failures.joinToString("\n"))
    }

    @Test
    fun textRolesMeetReadableFloor() {
        val failures = mutableListOf<String>()

        for ((id, intent) in corpus) {
            failures += textFloorViolations(id, intent, resolve(intent))
        }

        assertTrue(failures.isEmpty(), "Text floor violations:\n" + failures.joinToString("\n"))
    }

    @Test
    fun depthLadderIsStrictlyProgressive() {
        val pair = resolve(BasisIntent())

        for (theme in modes(pair)) {
            val levels =
                listOf(
                    theme.depth.level1,
                    theme.depth.level2,
                    theme.depth.level3,
                    theme.depth.level4,
                )
            val label = theme.mode.name.lowercase()

            assertTrue(
                levels.zipWithNext().all { (lower, higher) -> higher.elevation.value > lower.elevation.value },
                "$label: depth elevations must strictly increase.",
            )
            assertTrue(
                levels.zipWithNext().all { (lower, higher) ->
                    higher.layers.first().blur.value >
                        lower.layers.first().blur.value
                },
                "$label: depth shadow blurs must strictly increase.",
            )
            assertTrue(
                levels.zipWithNext().all { (lower, higher) ->
                    higher.layers.first().offsetY.value >
                        lower.layers.first().offsetY.value
                },
                "$label: depth shadow offsets must strictly increase.",
            )
            assertTrue(
                levels.zipWithNext().all { (lower, higher) ->
                    higher.layers.first().alpha > lower.layers.first().alpha
                },
                "$label: depth shadow alphas must strictly increase.",
            )
        }
    }

    @Test
    fun motionDurationsAreDistinct() {
        val pair = resolve(BasisIntent())

        for (theme in modes(pair)) {
            val durations =
                listOf(
                    theme.motion.feedback.duration.milliseconds,
                    theme.motion.stateTransition.duration.milliseconds,
                    theme.motion.transformation.duration.milliseconds,
                    theme.motion.expansion.duration.milliseconds,
                    theme.motion.reposition.duration.milliseconds,
                    theme.motion.emphasis.duration.milliseconds,
                )
            val label = theme.mode.name.lowercase()

            assertEquals(durations.size, durations.distinct().size, "$label: motion durations must all differ.")
            assertTrue(
                theme.motion.feedback.duration.milliseconds in 100L..120L,
                "$label: feedback duration must stay in the 100..120ms band.",
            )
            assertTrue(
                theme.motion.expansion.duration.milliseconds in 250L..300L,
                "$label: expansion duration must stay in the 250..300ms band.",
            )
        }
    }

    @Test
    fun neutralSpacingAndRadiusMatchBaseTables() {
        val tables = BaseTables.get()
        val pair = resolve(BasisIntent())

        val expectedSpacing =
            SpacingTokens(
                level1 = DpValue(tables.spacing[0]),
                level2 = DpValue(tables.spacing[1]),
                level3 = DpValue(tables.spacing[2]),
                level4 = DpValue(tables.spacing[3]),
                level5 = DpValue(tables.spacing[4]),
                level6 = DpValue(tables.spacing[5]),
                level7 = DpValue(tables.spacing[6]),
                level8 = DpValue(tables.spacing[7]),
            )
        val expectedRadius =
            RadiusTokens(
                none = DpValue(0f),
                level1 = DpValue(tables.radiusLevels[0]),
                level2 = DpValue(tables.radiusLevels[1]),
                level3 = DpValue(tables.radiusLevels[2]),
                level4 = DpValue(tables.radiusLevels[3]),
                level5 = DpValue(tables.radiusLevels[4]),
                level6 = DpValue(tables.radiusLevels[5]),
                level7 = DpValue(tables.radiusLevels[6]),
                level8 = DpValue(tables.radiusLevels[7]),
                full = DpValue(9999f),
            )

        for (theme in modes(pair)) {
            assertEquals(expectedSpacing, theme.spacing, "${theme.mode}: neutral spacing must equal the base ladder.")
            assertEquals(expectedRadius, theme.radius, "${theme.mode}: neutral radius must equal the base ladder.")
        }
    }

    @Test
    fun balancedTypographyBiasIsCentered() {
        val pin = TypographyIdentity(structure = FontFamilyRef.Catalog(GoogleFontId("inter")))

        fun structureWeight(feel: TypographyFeel): Int {
            val intent =
                BasisIntent(
                    identity = IdentityIntent(typography = pin),
                    design = DesignIntent(typography = feel),
                )

            val structure = resolve(intent).light?.typography?.structure

            return structure?.level1?.weight?.weight ?: 0
        }

        val restrained = structureWeight(TypographyFeel.Restrained)
        val balanced = structureWeight(TypographyFeel.Balanced)
        val editorial = structureWeight(TypographyFeel.Editorial)

        assertTrue(restrained < balanced, "restrained bias steps below balanced.")
        assertTrue(editorial > balanced, "editorial bias steps above balanced.")
        val unstyled = resolve(BasisIntent(identity = IdentityIntent(typography = pin)))
        val explicit =
            resolve(
                BasisIntent(
                    identity = IdentityIntent(typography = pin),
                    design = DesignIntent(typography = TypographyFeel.Balanced),
                ),
            )
        val unstyledStructure = unstyled.light?.typography?.structure
        val explicitStructure = explicit.light?.typography?.structure
        val unstyledWeight = unstyledStructure?.level1?.weight
        val explicitWeight = explicitStructure?.level1?.weight

        assertEquals(unstyledWeight, explicitWeight)
    }

    @Test
    fun pureNeutralToneIsAchromatic() {
        val pair = resolve(BasisIntent(identity = IdentityIntent(neutralTone = NeutralTone.Pure)))
        val surface = pair.light?.color?.surface
        val content = pair.light?.color?.content

        assertEquals(0f, surface?.default?.c)
        assertEquals(0f, content?.default?.c)
    }

    @Test
    fun warmAndCoolTonesShiftNeutralHue() {
        val warm = resolve(BasisIntent(identity = IdentityIntent(neutralTone = NeutralTone.Warm)))
        val cool = resolve(BasisIntent(identity = IdentityIntent(neutralTone = NeutralTone.Cool)))
        val plain = resolve(BasisIntent())

        fun surfaceHue(resolved: ResolvedThemePair): Float {
            val surface = resolved.light?.color?.surface

            return surface?.default?.h ?: 0f
        }

        val plainHue = surfaceHue(plain)
        val warmHue = surfaceHue(warm)
        val coolHue = surfaceHue(cool)

        assertTrue(warmHue > plainHue, "warm tone rotates hue toward the warm anchor.")
        assertTrue(coolHue < plainHue, "cool tone rotates hue away from the warm anchor.")
    }

    @Test
    fun brandTintPreservesSurfaceLightness() {
        val pair =
            resolve(
                BasisIntent(
                    identity =
                        IdentityIntent(
                            brandColor = ColorSpec.Hex("#6750A4"),
                            presence = BrandPresence.Strong,
                        ),
                ),
            )

        val surface = pair.light?.color?.surface
        val elevatedL = surface?.elevated?.l ?: 0f
        val defaultL = surface?.default?.l ?: 0f

        assertTrue(
            kotlin.math.abs(elevatedL - 0.990f) < 0.001f,
            "elevated lightness stays at the fixed target under brand tint.",
        )
        assertTrue(
            kotlin.math.abs(defaultL - 0.98f) < 0.001f,
            "default lightness stays at the fixed target under brand tint.",
        )
    }

    @Test
    fun motionFeelSelectsEasingDeterministically() {
        fun motionFor(feel: MotionFeel) =
            resolve(BasisIntent(design = DesignIntent(motion = feel))).light?.motion

        val calm = motionFor(MotionFeel.Calm)
        assertEquals(EasingKind.Emphasized, calm?.feedback?.easing)
        assertEquals(EasingKind.Emphasized, calm?.expansion?.easing)

        val snappy = motionFor(MotionFeel.Snappy)
        assertEquals(EasingKind.Decelerate, snappy?.feedback?.easing)
        assertEquals(EasingKind.Decelerate, snappy?.emphasis?.easing)

        val spring = motionFor(MotionFeel.Spring)
        assertEquals(EasingKind.Spring, spring?.transformation?.easing)
        assertEquals(EasingKind.Spring, spring?.expansion?.easing)
        assertEquals(EasingKind.Spring, spring?.reposition?.easing)
        assertEquals(EasingKind.Spring, spring?.emphasis?.easing)
        assertNotNull(spring?.expansion?.spring)
        assertEquals(EasingKind.Standard, spring?.feedback?.easing)
        assertEquals(EasingKind.Standard, spring?.stateTransition?.easing)
    }

    @Test
    fun reducedMotionOverridesFeelEasing() {
        val pair =
            resolve(
                BasisIntent(design = DesignIntent(motion = MotionFeel.Spring)),
                BasisEnvironment(reducedMotion = true),
            )

        val expansion = pair.light?.motion?.expansion

        assertEquals(EasingKind.Linear, expansion?.easing)
        assertEquals(0L, expansion?.duration?.milliseconds)
    }

    @Test
    fun typographyFeelCalibratesStructureLadderEndpoints() {
        fun structureSizes(feel: TypographyFeel): List<Float> {
            val typography =
                resolve(BasisIntent(design = DesignIntent(typography = feel))).light?.typography?.structure
            val levels =
                listOf(
                    typography?.level1?.size?.value,
                    typography?.level2?.size?.value,
                    typography?.level3?.size?.value,
                    typography?.level4?.size?.value,
                    typography?.level5?.size?.value,
                    typography?.level6?.size?.value,
                )

            return levels.map { it ?: 0f }
        }

        val restrained = structureSizes(TypographyFeel.Restrained)
        val editorial = structureSizes(TypographyFeel.Editorial)

        assertEquals(28f, restrained.first(), 0.001f)
        assertEquals(14f, restrained.last(), 0.001f)
        assertEquals(42f, editorial.first(), 0.001f)
        assertEquals(16f, editorial.last(), 0.001f)
    }

    @Test
    fun ladderSizesStayMonotonicallySeparated() {
        val typography = resolve(BasisIntent()).light?.typography
        val ladders =
            listOf(
                listOf(1, 2, 3, 4, 5, 6).map { typography?.structure?.role(it)?.size?.value ?: 0f },
                listOf(1, 2, 3, 4, 5).map { typography?.content?.role(it)?.size?.value ?: 0f },
                listOf(1, 2, 3).map { typography?.metadata?.role(it)?.size?.value ?: 0f },
            )

        for (ladder in ladders) {
            assertTrue(
                ladder.zipWithNext().all { (higher, lower) -> higher - lower >= 1f },
                "adjacent levels must stay at least 1.0sp apart: $ladder",
            )
            assertTrue(ladder.all { it >= 11f }, "every level must meet the 11sp floor: $ladder")
        }
    }

    private fun StructureType.role(level: Int) = when (level) {
        1 -> level1
        2 -> level2
        3 -> level3
        4 -> level4
        5 -> level5
        else -> level6
    }

    private fun ContentType.role(level: Int) = when (level) {
        1 -> level1
        2 -> level2
        3 -> level3
        4 -> level4
        else -> level5
    }

    private fun MetadataType.role(level: Int) = when (level) {
        1 -> level1
        2 -> level2
        else -> level3
    }

    private fun surfaceHierarchyViolations(
        id: String,
        intent: BasisIntent,
        pair: ResolvedThemePair,
    ): List<String> {
        if (surfacePaths.any { it in pinnedPaths(intent) }) {
            return emptyList()
        }

        val oledBlack =
            intent.control?.mode?.darkSurface == DarkSurfaceStyle.OledBlack

        return modes(pair).flatMap { theme ->
            val surface = theme.color.surface
            val label = "$id/${theme.mode.name.lowercase()}"
            buildList {
                if (oledBlack && theme.mode == ThemeMode.Dark) {
                    if (surface.default.l != 0f) {
                        add("$label: OLED surface.default.l (${surface.default.l}) must be true black.")
                    }
                    if (surface.elevated.l <= surface.recessed.l) {
                        add("$label: surface.elevated.l (${surface.elevated.l}) must exceed surface.recessed.l.")
                    }
                } else {
                    if (surface.elevated.l <= surface.default.l) {
                        add("$label: surface.elevated.l (${surface.elevated.l}) must exceed surface.default.l.")
                    }
                    if (surface.default.l <= surface.recessed.l) {
                        add("$label: surface.default.l (${surface.default.l}) must exceed surface.recessed.l.")
                    }
                }
            }
        }
    }

    private fun contrastViolations(
        id: String,
        intent: BasisIntent,
        pair: ResolvedThemePair,
    ): List<String> {
        val pinned = pinnedPaths(intent)
        val minContrast = intent.control?.constraints?.minContrast?.minRatio ?: DEFAULT_MIN_CONTRAST

        return modes(pair).flatMap { theme ->
            ownedContrastPairs().mapNotNull { contrastPair ->
                contrastViolation(id, theme, contrastPair, pinned, minContrast)
            }
        }
    }

    private fun contrastViolation(
        id: String,
        theme: ResolvedTheme,
        contrastPair: ContrastPair,
        pinned: Set<String>,
        minContrast: Float,
    ): String? {
        if (contrastPair.foregroundPath in pinned || contrastPair.backgroundPath in pinned) return null

        val foreground = theme.color.resolveColor(contrastPair.foregroundPath) ?: return null
        val background = theme.color.resolveColor(contrastPair.backgroundPath) ?: return null
        val floor =
            contrastPair.customMinRatio
                ?: if (contrastPair.foregroundPath == ColorTokenPath.FocusRing.path) FOCUS_MIN_CONTRAST else minContrast
        val achieved = contrastRatio(foreground, background)

        return if (achieved < floor) {
            "$id/${theme.mode.name.lowercase()}: ${contrastPair.foregroundPath} on " +
                "${contrastPair.backgroundPath} achieves $achieved < $floor."
        } else {
            null
        }
    }

    private fun textFloorViolations(
        id: String,
        intent: BasisIntent,
        pair: ResolvedThemePair,
    ): List<String> {
        val constraints = intent.control?.constraints
        val requestedFloor = constraints?.typography?.minReadableSize?.value
        val floor = maxOf(DEFAULT_MIN_TEXT_SIZE, requestedFloor ?: DEFAULT_MIN_TEXT_SIZE)

        return modes(pair).flatMap { theme ->
            val label = "$id/${theme.mode.name.lowercase()}"
            theme.roles().mapNotNull { (path, role) ->
                if (role.size.value < floor) "$label: $path size ${role.size.value}sp < ${floor}sp." else null
            }
        }
    }

    private fun modes(pair: ResolvedThemePair): List<ResolvedTheme> = listOfNotNull(pair.light, pair.dark)

    private fun pinnedPaths(intent: BasisIntent): Set<String> = intent.control?.tokens?.paths?.keys ?: emptySet()

    private fun ColorTokens.resolveColor(path: String): Oklch? =
        ColorTokenPath.entries.firstOrNull { it.path == path }?.resolveIn(this)

    private fun ResolvedTheme.roles(): List<Pair<String, TypeRole>> =
        listOf(
            "typography.structure.level1" to typography.structure.level1,
            "typography.structure.level2" to typography.structure.level2,
            "typography.structure.level3" to typography.structure.level3,
            "typography.structure.level4" to typography.structure.level4,
            "typography.structure.level5" to typography.structure.level5,
            "typography.structure.level6" to typography.structure.level6,
            "typography.content.level1" to typography.content.level1,
            "typography.content.level2" to typography.content.level2,
            "typography.content.level3" to typography.content.level3,
            "typography.content.level4" to typography.content.level4,
            "typography.content.level5" to typography.content.level5,
            "typography.metadata.level1" to typography.metadata.level1,
            "typography.metadata.level2" to typography.metadata.level2,
            "typography.metadata.level3" to typography.metadata.level3,
        )

    private companion object {
        private const val DEFAULT_MIN_CONTRAST: Float = 4.5f
        private const val DEFAULT_MIN_TEXT_SIZE: Float = 11f
        private const val FOCUS_MIN_CONTRAST: Float = 3f

        private val surfacePaths =
            listOf(
                ColorTokenPath.SurfaceDefault.path,
                ColorTokenPath.SurfaceElevated.path,
                ColorTokenPath.SurfaceRecessed.path,
            )
    }
}

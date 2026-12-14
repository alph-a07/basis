package io.github.alph_a07.basis.theme.resolution.constants

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.DurationValue
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.motion.EasingKind
import io.github.alph_a07.basis.theme.core.motion.MotionSpec
import io.github.alph_a07.basis.theme.tokens.motion.MotionTokens
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.scalars.ShadowLayer

/** Base tables specifying foundational token scales, metrics, and colors across versions. */
internal object BaseTables {
    /** Current locked version of the base tables. */
    const val CURRENT: Int = 1

    /**
     * Retrieves the base tables for a given [version].
     *
     * @param version Base table version; defaults to [CURRENT].
     * @return The versioned [BaseSchema].
     * @throws IllegalArgumentException if the version is unknown.
     */
    @Suppress("LongMethod", "MagicNumber")
    fun get(version: Int = CURRENT): BaseSchema {
        require(version == CURRENT) { "Unknown BaseTables version: $version" }

        return BaseSchema(
            version = version,
            spacing = floatArrayOf(4f, 8f, 12f, 16f, 24f, 32f, 40f, 48f),
            radiusLevels = floatArrayOf(2f, 4f, 6f, 8f, 12f, 16f, 24f, 32f),
            depth =
                listOf(
                    DepthSpec(
                        elevation = DpValue(1f),
                        layers =
                            listOf(
                                ShadowLayer(
                                    offsetX = DpValue(0f),
                                    offsetY = DpValue(1f),
                                    blur = DpValue(2f),
                                    spread = DpValue(0f),
                                    color = Oklch(0f, 0f, 0f),
                                    alpha = 0.15f,
                                ),
                            ),
                    ),
                    DepthSpec(
                        elevation = DpValue(2f),
                        layers =
                            listOf(
                                ShadowLayer(
                                    offsetX = DpValue(0f),
                                    offsetY = DpValue(2f),
                                    blur = DpValue(4f),
                                    spread = DpValue(0f),
                                    color = Oklch(0f, 0f, 0f),
                                    alpha = 0.18f,
                                ),
                            ),
                    ),
                    DepthSpec(
                        elevation = DpValue(4f),
                        layers =
                            listOf(
                                ShadowLayer(
                                    offsetX = DpValue(0f),
                                    offsetY = DpValue(3f),
                                    blur = DpValue(8f),
                                    spread = DpValue(0f),
                                    color = Oklch(0f, 0f, 0f),
                                    alpha = 0.22f,
                                ),
                            ),
                    ),
                    DepthSpec(
                        elevation = DpValue(8f),
                        layers =
                            listOf(
                                ShadowLayer(
                                    offsetX = DpValue(0f),
                                    offsetY = DpValue(4f),
                                    blur = DpValue(16f),
                                    spread = DpValue(0f),
                                    color = Oklch(0f, 0f, 0f),
                                    alpha = 0.28f,
                                ),
                            ),
                    ),
                ),
            iconSizes = floatArrayOf(12f, 16f, 20f, 24f, 32f),
            avatarSizes = floatArrayOf(24f, 32f, 40f, 56f, 72f),
            controlSizes = floatArrayOf(32f, 40f, 48f, 56f, 64f),
            dotSizes = floatArrayOf(6f, 8f, 10f),
            typeMetrics =
                BaseTypeMetrics(
                    contentSizeDp = 16f,
                    weight = 400,
                    lineHeight = 1.25f,
                    letterSpacingEm = -0.01f,
                ),
            motion =
                MotionTokens(
                    feedback = MotionSpec(DurationValue(100L), EasingKind.Standard),
                    stateTransition = MotionSpec(DurationValue(160L), EasingKind.Standard),
                    transformation = MotionSpec(DurationValue(240L), EasingKind.Standard),
                    expansion = MotionSpec(DurationValue(300L), EasingKind.Standard),
                    reposition = MotionSpec(DurationValue(200L), EasingKind.Standard),
                    emphasis = MotionSpec(DurationValue(260L), EasingKind.Standard),
                ),
            lightNeutrals =
                BaseNeutrals(
                    surfaceL = 0.98f,
                    surfaceC = 0.01f,
                    contentL = 0.20f,
                    contentC = 0.05f,
                ),
            darkNeutrals =
                BaseNeutrals(
                    surfaceL = 0.16f,
                    surfaceC = 0.01f,
                    contentL = 0.93f,
                    contentC = 0.05f,
                ),
            statusLight =
                BaseStatus(
                    positiveSurfaceL = 0.94f,
                    positiveContentL = 0.35f,
                    negativeSurfaceL = 0.94f,
                    negativeContentL = 0.35f,
                    cautionSurfaceL = 0.94f,
                    cautionContentL = 0.35f,
                    infoSurfaceL = 0.94f,
                    infoContentL = 0.35f,
                ),
            statusDark =
                BaseStatus(
                    positiveSurfaceL = 0.28f,
                    positiveContentL = 0.85f,
                    negativeSurfaceL = 0.28f,
                    negativeContentL = 0.85f,
                    cautionSurfaceL = 0.28f,
                    cautionContentL = 0.85f,
                    infoSurfaceL = 0.28f,
                    infoContentL = 0.85f,
                ),
        )
    }
}

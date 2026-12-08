package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * Token overrides for a [ResolvedTheme] tree. Only non-null or non-empty fields are applied.
 *
 * @property color Color role overrides, with mode-scoped OKLCH values.
 * @property typography Typography role overrides, applied to both modes.
 * @property spacing Spacing ladder overrides, applied to both modes.
 * @property radius Radius ladder overrides, applied to both modes.
 * @property depth Depth ladder overrides, with mode-scoped shadow alpha.
 * @property size Icon, avatar, control, and dot size overrides, applied to both modes.
 * @property motion Motion purpose overrides, applied to both modes.
 * @property paths Secondary path to override tokens keyed by dotted string, e.g.
 * `"color.surface.default"` to [OverrideValue.Color].
 */
@Serializable
public data class TokenOverrides(
    public val color: ColorTokenOverrides? = null,
    public val typography: TypographyTokenOverrides? = null,
    public val spacing: LevelSpacingOverrides? = null,
    public val radius: RadiusOverrides? = null,
    public val depth: DepthOverrides? = null,
    public val size: SizeOverrides? = null,
    public val motion: MotionOverrides? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    public val paths: Map<String, OverrideValue> =
        computeFlattenedPaths(
            FlattenInput(
                color = color,
                typography = typography,
                spacing = spacing,
                radius = radius,
                depth = depth,
                size = size,
                motion = motion,
            ),
        ),
) {
    init {
        val flattened =
            computeFlattenedPaths(
                FlattenInput(
                    color = color,
                    typography = typography,
                    spacing = spacing,
                    radius = radius,
                    depth = depth,
                    size = size,
                    motion = motion,
                ),
            )

        for ((path, value) in flattened) {
            val explicit = paths[path]

            require(explicit == null || explicit == value) {
                "TokenOverrides conflict: typed property for '$path' has value $value but explicit path has $explicit"
            }
        }
    }

    public companion object {

        /**
         * Creates a [TokenOverrides] instance from a vararg of dotted-path to [OverrideValue] pairs.
         *
         * Example usage:
         * ```
         * val overrides = TokenOverrides.fromPaths(
         *     "color.surface.default" to OverrideValue.Color(OverrideMode.Both(Oklch(0.5, 0.1, 0.2))),
         *     "typography.structure.level1" to OverrideValue.TypographyPatch(TypeRolePatch(...)),
         *     "spacing.level3" to OverrideValue.Dp(DpValue(16f)),
         *     "depth.level2" to OverrideValue.DepthPatch(DepthSpecPatch(...)),
         *     "motion.feedback" to OverrideValue.MotionPatch(MotionSpecPatch(...))
         * )
         * ```
         *
         * @param entries Vararg of pairs of dotted-path strings and their corresponding [OverrideValue]s.
         * @return A [TokenOverrides] instance with the provided path-value pairs in the [paths] map.
         */
        public fun fromPaths(vararg entries: Pair<String, OverrideValue>): TokenOverrides =
            TokenOverrides(paths = entries.toMap())
    }
}

/**
 * Input parameters for computing flattened token override paths.
 */
internal data class FlattenInput(
    val color: ColorTokenOverrides?,
    val typography: TypographyTokenOverrides?,
    val spacing: LevelSpacingOverrides?,
    val radius: RadiusOverrides?,
    val depth: DepthOverrides?,
    val size: SizeOverrides?,
    val motion: MotionOverrides?,
)

/**
 * Computes the flattened paths map from the typed override fields without creating a
 * [TokenOverrides] instance (to avoid infinite recursion in default value computation).
 */
internal fun computeFlattenedPaths(input: FlattenInput): Map<String, OverrideValue> {
    val map = LinkedHashMap<String, OverrideValue>()

    if (input.color != null) {
        flattenColorOverrides(input.color, map)
    }

    if (input.typography != null) {
        flattenTypographyOverrides(input.typography, map)
    }

    if (input.spacing != null) {
        flattenSpacingOverrides(input.spacing, map)
    }

    if (input.radius != null) {
        flattenRadiusOverrides(input.radius, map)
    }

    if (input.depth != null) {
        flattenDepthOverrides(input.depth, map)
    }

    if (input.size != null) {
        flattenSizeOverrides(input.size, map)
    }

    if (input.motion != null) {
        flattenMotionOverrides(input.motion, map)
    }

    return map
}

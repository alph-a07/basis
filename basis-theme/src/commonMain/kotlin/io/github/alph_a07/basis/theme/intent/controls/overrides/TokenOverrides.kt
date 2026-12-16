package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import kotlinx.serialization.Serializable

/**
 * Token overrides for a [ResolvedTheme] tree, held as one canonical flat dotted-path map.
 *
 * Every entry addresses exactly one token by its stable dotted path, for example
 * `"color.surface.default"` to [OverrideValue.Color], `"spacing.level4"` to [OverrideValue.Dp],
 * or `"motion.feedback"` to [OverrideValue.MotionPatch]. There is no parallel typed schema:
 * the [paths] map is the single source of truth, so a serialized override round-trips losslessly
 * across every token family.
 *
 * Prefer [build] for typed construction or [fromPaths] for raw path pairs.
 *
 * @property paths Dotted token path to override value pairs; unlisted tokens keep derived values.
 */
@Serializable
public data class TokenOverrides(
    public val paths: Map<String, OverrideValue> = emptyMap(),
) {
    /** Factory and raw-map constructors for [TokenOverrides]. */
    public companion object {

        /**
         * Builds a [TokenOverrides] through the typed [TokenOverridesScope] DSL, writing entries
         * directly into the canonical [paths] map.
         *
         * ```
         * val overrides = TokenOverrides.build {
         *     color(ColorTokenPath.SurfaceDefault, OverrideMode.Both(Oklch(0.5f, 0.1f, 200f)))
         *     spacing(SpacingTokenPath.Level4, DpValue(24f))
         *     motionPatch(MotionTokenPath.Feedback, MotionSpecPatch(duration = DurationValue(300L)))
         * }
         * ```
         *
         * @param block Receiver scope collecting typed path entries.
         * @return A [TokenOverrides] holding every entry the scope recorded.
         */
        public fun build(block: TokenOverridesScope.() -> Unit): TokenOverrides {
            val scope = TokenOverridesScope()
            scope.block()

            return TokenOverrides(paths = scope.entries())
        }

        /**
         * Creates a [TokenOverrides] instance from a vararg of dotted-path to [OverrideValue] pairs.
         *
         * ```
         * val overrides = TokenOverrides.fromPaths(
         *     "color.surface.default" to OverrideValue.Color(ColorSpec.Hex("#6750A4")),
         *     "typography.structure.level1" to OverrideValue.TypographyPatch(TypeRolePatch()),
         *     "spacing.level3" to OverrideValue.Dp(DpValue(16f)),
         *     "depth.level2" to OverrideValue.DepthPatch(DepthSpecPatch()),
         *     "motion.feedback" to OverrideValue.MotionPatch(MotionSpecPatch()),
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

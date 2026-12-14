package io.github.alph_a07.basis.theme.resolution.derive

import io.github.alph_a07.basis.theme.core.DurationValue
import io.github.alph_a07.basis.theme.core.motion.EasingKind
import io.github.alph_a07.basis.theme.core.motion.MotionSpec
import io.github.alph_a07.basis.theme.core.motion.SpringParams
import io.github.alph_a07.basis.theme.intent.MotionFeel
import io.github.alph_a07.basis.theme.tokens.motion.MotionTokens
import kotlin.math.roundToInt

internal fun deriveMotionTokens(
    motion: MotionTokens,
    weights: DerivationWeights,
    feel: MotionFeel,
): MotionTokens = deriveMotionTokens(motion, weights.durationScale, feel)

/**
 * Scales durations and applies the [MotionFeel] easing mapping to every purpose.
 *
 * Mapping is deterministic per feel: `Calm` takes emphasized easing everywhere, `Snappy`
 * takes decelerate easing everywhere, and `Spring` takes spring physics on spatial purposes
 * (transformation, expansion, reposition, emphasis) while feedback and state crossfades
 * keep the platform standard easing. Duration scaling comes from the feel's duration curve.
 *
 * @param motion Base motion tokens.
 * @param durationScale Multiplier on every motion duration.
 * @param feel Motion feel governing easing selection.
 * @return The scaled motion tokens with feel easings applied.
 */
internal fun deriveMotionTokens(
    motion: MotionTokens,
    durationScale: Float,
    feel: MotionFeel,
): MotionTokens {
    fun spec(value: MotionSpec, spatial: Boolean): MotionSpec {
        val scaled =
            value.copy(
                duration = DurationValue(scaleMilliseconds(value.duration.milliseconds, durationScale)),
            )

        return scaled.withFeelEasing(feel, spatial)
    }

    return MotionTokens(
        feedback = spec(motion.feedback, spatial = false),
        stateTransition = spec(motion.stateTransition, spatial = false),
        transformation = spec(motion.transformation, spatial = true),
        expansion = spec(motion.expansion, spatial = true),
        reposition = spec(motion.reposition, spatial = true),
        emphasis = spec(motion.emphasis, spatial = true),
    )
}

/** Applies the easing family [feel] selects for one purpose. */
private fun MotionSpec.withFeelEasing(feel: MotionFeel, spatial: Boolean): MotionSpec = when (feel) {
    MotionFeel.Calm -> copy(easing = EasingKind.Emphasized)

    MotionFeel.Snappy -> copy(easing = EasingKind.Decelerate)

    MotionFeel.Spring ->
        if (spatial) {
            copy(easing = EasingKind.Spring, spring = SpringParams(SPRING_STIFFNESS, SPRING_DAMPING))
        } else {
            copy(easing = EasingKind.Standard)
        }
}

/** Spring stiffness used for spatial purposes under the spring feel. */
private const val SPRING_STIFFNESS: Float = 380f

/** Spring damping ratio used for spatial purposes under the spring feel. */
private const val SPRING_DAMPING: Float = 0.82f

/** Rounds a scaled millisecond magnitude onto whole milliseconds. */
internal fun scaleMilliseconds(milliseconds: Long, scale: Float): Long =
    (milliseconds.toDouble() * scale.toDouble()).roundToInt().toLong().coerceAtLeast(0L)

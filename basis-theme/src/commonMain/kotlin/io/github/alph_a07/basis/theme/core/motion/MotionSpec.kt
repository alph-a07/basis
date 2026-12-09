package io.github.alph_a07.basis.theme.core.motion

import io.github.alph_a07.basis.theme.core.DurationValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.MotionSpecPatch
import kotlinx.serialization.Serializable

/**
 * Timing specification for one semantic motion purpose.
 *
 * Uses [DurationValue] so durations stay validated token values; the components module maps this
 * to animation specs at the Compose boundary.
 *
 * @property duration Elapsed time of the motion.
 * @property easing Easing family applied over [duration].
 * @property delay Start delay before the motion begins.
 * @property spring Spring parameters honored only when [easing] is [EasingKind.Spring].
 */
@Serializable
public data class MotionSpec(
    public val duration: DurationValue,
    public val easing: EasingKind,
    public val delay: DurationValue = DurationValue(0L),
    public val spring: SpringParams? = null,
)

/**
 * Applies a partial [MotionSpecPatch] to this [MotionSpec], returning a new [MotionSpec] with
 * non-null patch fields replacing the corresponding fields.
 */
public fun MotionSpec.copyWithPatch(patch: MotionSpecPatch): MotionSpec =
    MotionSpec(
        duration = patch.duration ?: this.duration,
        easing = patch.easing ?: this.easing,
        delay = patch.delay ?: this.delay,
        spring = patch.spring ?: this.spring,
    )

/**
 * Spring parameters for [EasingKind.Spring] motion.
 *
 * @property stiffness Spring stiffness.
 * @property dampingRatio Damping ratio; `1` is critically damped.
 */
@Serializable
public data class SpringParams(
    public val stiffness: Float,
    public val dampingRatio: Float,
)

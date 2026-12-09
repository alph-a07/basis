package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.core.DurationValue
import io.github.alph_a07.basis.theme.core.motion.EasingKind
import io.github.alph_a07.basis.theme.core.motion.MotionSpec
import io.github.alph_a07.basis.theme.core.motion.SpringParams
import kotlinx.serialization.Serializable

/**
 * Overrides for a single [MotionSpec]; only non-null fields are applied.
 *
 * @property duration Replacement elapsed time of the motion.
 * @property easing Replacement easing family; [spring] is honored only for [EasingKind.Spring].
 * @property delay Replacement start delay.
 * @property spring Replacement spring parameters.
 */
@Serializable
public data class MotionSpecPatch(
    public val duration: DurationValue? = null,
    public val easing: EasingKind? = null,
    public val delay: DurationValue? = null,
    public val spring: SpringParams? = null,
)

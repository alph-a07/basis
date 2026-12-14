package io.github.alph_a07.basis.theme.core

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

/**
 * Wrapper for a font weight value in the variable range `1..1000`.
 *
 * Static families only expose hundred-step weights, so resolution rounds offsets to the
 * nearest hundred for them; variable families preserve exact units within `1..1000`.
 *
 * @property weight Weight in `1..1000`.
 */
@Serializable
@JvmInline
public value class FontWeightValue(public val weight: Int) {
    init {
        require(weight in MIN_WEIGHT..MAX_WEIGHT) {
            "FontWeightValue must be in 1..1000, was $weight."
        }
    }

    private companion object {
        private const val MIN_WEIGHT: Int = 1
        private const val MAX_WEIGHT: Int = 1000
    }
}

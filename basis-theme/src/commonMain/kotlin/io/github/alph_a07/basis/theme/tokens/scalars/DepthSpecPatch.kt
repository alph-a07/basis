package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.intent.controls.overrides.DepthSpecPatch

/**
 * Applies a partial [DepthSpecPatch] to this [DepthSpec], returning a new [DepthSpec] with non-null
 * patch fields replacing the corresponding fields (excluding mode-scoped shadowAlpha).
 */
public fun DepthSpec.copyWithPatch(patch: DepthSpecPatch): DepthSpec {
    val elevation = patch.elevation ?: this.elevation
    val shadowBlur = patch.shadowBlur ?: this.shadowBlur
    val shadowYOffset = patch.shadowYOffset ?: this.shadowYOffset

    return DepthSpec(elevation, this.shadowAlpha, shadowBlur, shadowYOffset)
}

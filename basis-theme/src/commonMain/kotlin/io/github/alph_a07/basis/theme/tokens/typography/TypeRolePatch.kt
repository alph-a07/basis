package io.github.alph_a07.basis.theme.tokens.typography

import io.github.alph_a07.basis.theme.intent.controls.overrides.TypeRolePatch

/**
 * Applies a partial [TypeRolePatch] to this [TypeRole], returning a new [TypeRole] with non-null
 * patch fields replacing the corresponding fields.
 */
public fun TypeRole.copyWithPatch(patch: TypeRolePatch): TypeRole =
    TypeRole(
        family = patch.family ?: this.family,
        size = patch.size ?: this.size,
        weight = patch.weight ?: this.weight,
        lineHeight = patch.lineHeight ?: this.lineHeight,
        letterSpacing = patch.letterSpacing ?: this.letterSpacing,
        color = patch.color ?: this.color,
    )

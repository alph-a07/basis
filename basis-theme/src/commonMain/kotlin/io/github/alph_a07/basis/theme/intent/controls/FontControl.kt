package io.github.alph_a07.basis.theme.intent.controls

import io.github.alph_a07.basis.theme.core.FontWeightValue
import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath
import kotlinx.serialization.Serializable

/**
 * Type ladder controls for a [ResolvedTheme] tree, overriding role-level typography assignments.
 *
 * Per-level font families are set through typography token patches (`TypeRolePatch.family`),
 * not here.
 *
 * @property weightClamps Weight bounds per [TypographyTokenPath]
 * @property features OpenType feature sets per [TypographyTokenPath].
 */
@Serializable
public data class FontControl(
    public val weightClamps: Map<TypographyTokenPath, WeightClamp> = emptyMap(),
    public val features: Map<TypographyTokenPath, FontFeatureSpec> = emptyMap(),
)

/**
 * Inclusive weight bounds enforced on one typography level; either bound may be omitted.
 * Inverted bounds are swapped during normalization.
 *
 * @property min Lowest allowed weight, or null for no floor.
 * @property max Highest allowed weight, or null for no ceiling.
 */
@Serializable
public data class WeightClamp(
    public val min: FontWeightValue? = null,
    public val max: FontWeightValue? = null,
)

/**
 * OpenType feature tags applied to one typography level.
 *
 * @property features Feature tags such as `"tnum"` or `"ss01"`, matched case-insensitively.
 * Blank tags are filtered out during normalization.
 */
@Serializable
public data class FontFeatureSpec(public val features: Set<String>)

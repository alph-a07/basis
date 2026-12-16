package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily
import kotlinx.serialization.Serializable

/**
 * Corner radius ladder.
 *
 * @property none Always zero.
 * @property level1 Corner radius at level 1, in dp.
 * @property level2 Corner radius at level 2, in dp.
 * @property level3 Corner radius at level 3, in dp.
 * @property level4 Corner radius at level 4, in dp.
 * @property level5 Corner radius at level 5, in dp.
 * @property level6 Corner radius at level 6, in dp.
 * @property level7 Corner radius at level 7, in dp.
 * @property level8 Corner radius at level 8, in dp.
 * @property full Sentinel pill/circle value (e.g. 9999dp).
 */
@BasisTokenPathFamily(prefix = "radius", kind = "radius level")
@Serializable
public data class RadiusTokens(
    public val none: DpValue,
    public val level1: DpValue,
    public val level2: DpValue,
    public val level3: DpValue,
    public val level4: DpValue,
    public val level5: DpValue,
    public val level6: DpValue,
    public val level7: DpValue,
    public val level8: DpValue,
    public val full: DpValue,
)

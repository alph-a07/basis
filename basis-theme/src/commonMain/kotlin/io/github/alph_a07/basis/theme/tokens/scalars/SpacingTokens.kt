package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily
import kotlinx.serialization.Serializable

/**
 * Spacing ladder, tightest to loosest as level increases.
 *
 * @property level1 Spacing at level 1, in dp.
 * @property level2 Spacing at level 2, in dp.
 * @property level3 Spacing at level 3, in dp.
 * @property level4 Spacing at level 4, in dp.
 * @property level5 Spacing at level 5, in dp.
 * @property level6 Spacing at level 6, in dp.
 * @property level7 Spacing at level 7, in dp.
 * @property level8 Spacing at level 8, in dp.
 */
@BasisTokenPathFamily(prefix = "spacing", kind = "spacing level")
@Serializable
public data class SpacingTokens(
    public val level1: DpValue,
    public val level2: DpValue,
    public val level3: DpValue,
    public val level4: DpValue,
    public val level5: DpValue,
    public val level6: DpValue,
    public val level7: DpValue,
    public val level8: DpValue,
)

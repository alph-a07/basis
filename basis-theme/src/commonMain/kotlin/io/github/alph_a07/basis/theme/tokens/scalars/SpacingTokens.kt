package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily
import kotlinx.serialization.Serializable

/** Spacing ladder, tightest to loosest as level increases. */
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

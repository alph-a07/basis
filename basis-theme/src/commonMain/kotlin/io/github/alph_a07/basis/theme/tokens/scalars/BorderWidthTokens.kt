package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily
import kotlinx.serialization.Serializable

/**
 * Border stroke width ladder.
 *
 * @property hairline Hairline stroke, for dividers and faint edges.
 * @property default Standard border stroke.
 * @property bold Emphasized border stroke.
 */
@BasisTokenPathFamily(prefix = "borderWidth", kind = "border width")
@Serializable
public data class BorderWidthTokens(
    public val hairline: DpValue,
    public val default: DpValue,
    public val bold: DpValue,
)

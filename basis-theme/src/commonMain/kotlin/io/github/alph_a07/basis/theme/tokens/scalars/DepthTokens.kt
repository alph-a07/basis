package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily
import io.github.alph_a07.basis.theme.core.color.Oklch
import kotlinx.serialization.Serializable

/**
 * Depth ladders.
 *
 * @property level1 Depth specification at level 1.
 * @property level2 Depth specification at level 2.
 * @property level3 Depth specification at level 3.
 * @property level4 Depth specification at level 4.
 */
@BasisTokenPathFamily(prefix = "depth", kind = "depth level")
@Serializable
public data class DepthTokens(
    public val level1: DepthSpec,
    public val level2: DepthSpec,
    public val level3: DepthSpec,
    public val level4: DepthSpec,
)

/**
 * Depth specification for a depth level: an elevation plus ordered shadow layers.
 *
 * @property elevation Elevation in dp.
 * @property layers Shadow layers drawn in order, lowest first; empty renders no shadow.
 */
@Serializable
public data class DepthSpec(
    public val elevation: DpValue,
    public val layers: List<ShadowLayer>,
)

/**
 * One shadow layer of a [DepthSpec].
 *
 * @property offsetX Horizontal shadow offset in dp.
 * @property offsetY Vertical shadow offset in dp.
 * @property blur Shadow blur radius in dp; zero draws a hard offset shadow.
 * @property spread Shadow spread in dp.
 * @property color Shadow color before alpha modulation.
 * @property alpha Shadow alpha in `0..1`; out-of-range values clamp on application.
 */
@Serializable
public data class ShadowLayer(
    public val offsetX: DpValue,
    public val offsetY: DpValue,
    public val blur: DpValue,
    public val spread: DpValue,
    public val color: Oklch,
    public val alpha: Float,
)

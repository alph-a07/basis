package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily
import kotlinx.serialization.Serializable

/**
 * Size ladders: Icons, Avatars, Controls and Dots.
 *
 * @property icon Icon size ladder.
 * @property avatar Avatar size ladder.
 * @property control Control size ladder.
 * @property dot Dot size ladder.
 */
@Serializable
public data class SizeTokens(
    @BasisTokenPathFamily(prefix = "size.icon", kind = "icon size level")
    public val icon: IconSizes,
    @BasisTokenPathFamily(prefix = "size.avatar", kind = "avatar size level")
    public val avatar: AvatarSizes,
    @BasisTokenPathFamily(prefix = "size.control", kind = "control size level")
    public val control: ControlSizes,
    @BasisTokenPathFamily(prefix = "size.dot", kind = "dot size level")
    public val dot: DotSizes,
)

/**
 * Icon sizes, level 1 smallest through level 5 largest.
 *
 * @property level1 Smallest icon size, in dp.
 * @property level2 Icon size at level 2, in dp.
 * @property level3 Icon size at level 3, in dp.
 * @property level4 Icon size at level 4, in dp.
 * @property level5 Largest icon size, in dp.
 */
@Serializable
public data class IconSizes(
    public val level1: DpValue,
    public val level2: DpValue,
    public val level3: DpValue,
    public val level4: DpValue,
    public val level5: DpValue,
)

/**
 * Avatar sizes, level 1 smallest through level 5 largest.
 *
 * @property level1 Smallest avatar size, in dp.
 * @property level2 Avatar size at level 2, in dp.
 * @property level3 Avatar size at level 3, in dp.
 * @property level4 Avatar size at level 4, in dp.
 * @property level5 Largest avatar size, in dp.
 */
@Serializable
public data class AvatarSizes(
    public val level1: DpValue,
    public val level2: DpValue,
    public val level3: DpValue,
    public val level4: DpValue,
    public val level5: DpValue,
)

/**
 * Control sizes, level 1 smallest through level 5 largest.
 *
 * Enforce raises these to the minimum touch target floor.
 *
 * @property level1 Smallest control size, in dp; enforcement raises it to the minimum touch target floor.
 * @property level2 Control size at level 2, in dp.
 * @property level3 Control size at level 3, in dp.
 * @property level4 Control size at level 4, in dp.
 * @property level5 Largest control size, in dp.
 */
@Serializable
public data class ControlSizes(
    public val level1: DpValue,
    public val level2: DpValue,
    public val level3: DpValue,
    public val level4: DpValue,
    public val level5: DpValue,
)

/**
 * Dot sizes, level 1 smallest through level 3 largest.
 *
 * @property level1 Smallest dot size, in dp.
 * @property level2 Dot size at level 2, in dp.
 * @property level3 Largest dot size, in dp.
 */
@Serializable
public data class DotSizes(
    public val level1: DpValue,
    public val level2: DpValue,
    public val level3: DpValue,
)

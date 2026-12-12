package io.github.alph_a07.basis.theme.tokens.scalars

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily
import kotlinx.serialization.Serializable

/** Size ladders: Icons, Avatars, Controls and Dots. */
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

/** Icon sizes, level 1 smallest through level 5 largest. */
@Serializable
public data class IconSizes(
    public val level1: DpValue,
    public val level2: DpValue,
    public val level3: DpValue,
    public val level4: DpValue,
    public val level5: DpValue,
)

/** Avatar sizes, level 1 smallest through level 5 largest. */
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
 */
@Serializable
public data class ControlSizes(
    public val level1: DpValue,
    public val level2: DpValue,
    public val level3: DpValue,
    public val level4: DpValue,
    public val level5: DpValue,
)

/** Dot sizes, level 1 smallest through level 3 largest. */
@Serializable
public data class DotSizes(
    public val level1: DpValue,
    public val level2: DpValue,
    public val level3: DpValue,
)

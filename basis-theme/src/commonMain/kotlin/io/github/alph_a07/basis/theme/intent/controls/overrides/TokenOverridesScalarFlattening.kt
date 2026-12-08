package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.tokens.core.AvatarSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ControlSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DotSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.IconSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.MotionTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath

internal fun flattenSpacingOverrides(
    spacing: LevelSpacingOverrides,
    map: MutableMap<String, OverrideValue>,
) {
    spacing.level1?.let { map[SpacingTokenPath.Level1.path] = OverrideValue.Dp(it) }
    spacing.level2?.let { map[SpacingTokenPath.Level2.path] = OverrideValue.Dp(it) }
    spacing.level3?.let { map[SpacingTokenPath.Level3.path] = OverrideValue.Dp(it) }
    spacing.level4?.let { map[SpacingTokenPath.Level4.path] = OverrideValue.Dp(it) }
    spacing.level5?.let { map[SpacingTokenPath.Level5.path] = OverrideValue.Dp(it) }
    spacing.level6?.let { map[SpacingTokenPath.Level6.path] = OverrideValue.Dp(it) }
    spacing.level7?.let { map[SpacingTokenPath.Level7.path] = OverrideValue.Dp(it) }

    spacing.level8?.let { map[SpacingTokenPath.Level8.path] = OverrideValue.Dp(it) }
}

internal fun flattenRadiusOverrides(
    radius: RadiusOverrides,
    map: MutableMap<String, OverrideValue>,
) {
    radius.level1?.let { map[RadiusTokenPath.Level1.path] = OverrideValue.Dp(it) }
    radius.level2?.let { map[RadiusTokenPath.Level2.path] = OverrideValue.Dp(it) }
    radius.level3?.let { map[RadiusTokenPath.Level3.path] = OverrideValue.Dp(it) }
    radius.level4?.let { map[RadiusTokenPath.Level4.path] = OverrideValue.Dp(it) }
    radius.level5?.let { map[RadiusTokenPath.Level5.path] = OverrideValue.Dp(it) }
    radius.level6?.let { map[RadiusTokenPath.Level6.path] = OverrideValue.Dp(it) }
    radius.level7?.let { map[RadiusTokenPath.Level7.path] = OverrideValue.Dp(it) }

    radius.level8?.let { map[RadiusTokenPath.Level8.path] = OverrideValue.Dp(it) }
}

internal fun flattenDepthOverrides(
    depth: DepthOverrides,
    map: MutableMap<String, OverrideValue>,
) {
    depth.level1?.let { map[DepthTokenPath.Level1.path] = OverrideValue.DepthPatch(it) }
    depth.level2?.let { map[DepthTokenPath.Level2.path] = OverrideValue.DepthPatch(it) }
    depth.level3?.let { map[DepthTokenPath.Level3.path] = OverrideValue.DepthPatch(it) }

    depth.level4?.let { map[DepthTokenPath.Level4.path] = OverrideValue.DepthPatch(it) }
}

private fun flattenIconOverrides(
    icon: IconSizeOverrides?,
    map: MutableMap<String, OverrideValue>,
) {
    icon?.let { i ->
        i.level1?.let { map[IconSizeTokenPath.Level1.path] = OverrideValue.Dp(it) }
        i.level2?.let { map[IconSizeTokenPath.Level2.path] = OverrideValue.Dp(it) }
        i.level3?.let { map[IconSizeTokenPath.Level3.path] = OverrideValue.Dp(it) }
        i.level4?.let { map[IconSizeTokenPath.Level4.path] = OverrideValue.Dp(it) }

        i.level5?.let { map[IconSizeTokenPath.Level5.path] = OverrideValue.Dp(it) }
    }
}

private fun flattenAvatarOverrides(
    avatar: AvatarSizeOverrides?,
    map: MutableMap<String, OverrideValue>,
) {
    avatar?.let { a ->
        a.level1?.let { map[AvatarSizeTokenPath.Level1.path] = OverrideValue.Dp(it) }
        a.level2?.let { map[AvatarSizeTokenPath.Level2.path] = OverrideValue.Dp(it) }
        a.level3?.let { map[AvatarSizeTokenPath.Level3.path] = OverrideValue.Dp(it) }
        a.level4?.let { map[AvatarSizeTokenPath.Level4.path] = OverrideValue.Dp(it) }

        a.level5?.let { map[AvatarSizeTokenPath.Level5.path] = OverrideValue.Dp(it) }
    }
}

private fun flattenControlOverrides(
    control: ControlSizeOverrides?,
    map: MutableMap<String, OverrideValue>,
) {
    control?.let { c ->
        c.level1?.let { map[ControlSizeTokenPath.Level1.path] = OverrideValue.Dp(it) }
        c.level2?.let { map[ControlSizeTokenPath.Level2.path] = OverrideValue.Dp(it) }
        c.level3?.let { map[ControlSizeTokenPath.Level3.path] = OverrideValue.Dp(it) }
        c.level4?.let { map[ControlSizeTokenPath.Level4.path] = OverrideValue.Dp(it) }

        c.level5?.let { map[ControlSizeTokenPath.Level5.path] = OverrideValue.Dp(it) }
    }
}

private fun flattenDotOverrides(
    dot: DotSizeOverrides?,
    map: MutableMap<String, OverrideValue>,
) {
    dot?.let { d ->
        d.level1?.let { map[DotSizeTokenPath.Level1.path] = OverrideValue.Dp(it) }
        d.level2?.let { map[DotSizeTokenPath.Level2.path] = OverrideValue.Dp(it) }

        d.level3?.let { map[DotSizeTokenPath.Level3.path] = OverrideValue.Dp(it) }
    }
}

internal fun flattenSizeOverrides(
    size: SizeOverrides,
    map: MutableMap<String, OverrideValue>,
) {
    flattenIconOverrides(size.icon, map)
    flattenAvatarOverrides(size.avatar, map)
    flattenControlOverrides(size.control, map)

    flattenDotOverrides(size.dot, map)
}

internal fun flattenMotionOverrides(
    motion: MotionOverrides,
    map: MutableMap<String, OverrideValue>,
) {
    motion.feedback?.let { map[MotionTokenPath.Feedback.path] = OverrideValue.MotionPatch(it) }
    motion.stateTransition?.let { map[MotionTokenPath.StateTransition.path] = OverrideValue.MotionPatch(it) }
    motion.transformation?.let { map[MotionTokenPath.Transformation.path] = OverrideValue.MotionPatch(it) }
    motion.expansion?.let { map[MotionTokenPath.Expansion.path] = OverrideValue.MotionPatch(it) }

    motion.reposition?.let { map[MotionTokenPath.Reposition.path] = OverrideValue.MotionPatch(it) }

    motion.emphasis?.let { map[MotionTokenPath.Emphasis.path] = OverrideValue.MotionPatch(it) }
}

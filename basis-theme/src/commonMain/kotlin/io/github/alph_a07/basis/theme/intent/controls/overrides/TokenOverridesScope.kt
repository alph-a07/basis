package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.OklchGradient
import io.github.alph_a07.basis.theme.core.motion.MotionSpec
import io.github.alph_a07.basis.theme.tokens.core.AvatarSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.BorderWidthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ControlSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DotSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.GradientTokenPath
import io.github.alph_a07.basis.theme.tokens.core.IconSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.MotionTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath
import io.github.alph_a07.basis.theme.tokens.core.StateTokenPath
import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole

/**
 * Typed builder scope for [TokenOverrides.build].
 *
 * Every function records one entry in the canonical flat path map; recording the same path twice
 * keeps the last value. Gradient tokens are addressed through [gradientBrand] and
 * [gradientSurface] because they carry [OklchGradient] values rather than single colors.
 */
public class TokenOverridesScope internal constructor() {
    private val paths: MutableMap<String, OverrideValue> = linkedMapOf()

    /** Records every entry collected by this scope. */
    internal fun entries(): Map<String, OverrideValue> = paths.toMap()

    /**
     * Overrides one color token with a mode-scoped [value].
     *
     * @param token Color token to replace.
     * @param value Mode-scoped replacement color.
     */
    public fun color(
        token: ColorTokenPath,
        value: OverrideMode<Oklch>,
    ) {
        paths[token.path] = OverrideValue.Color(value.asColorSpecMode())
    }

    /**
     * Overrides one color token with a mode-scoped intake [value] in any color space.
     *
     * @param token Color token to replace.
     * @param value Mode-scoped replacement color.
     */
    public fun colorSpec(
        token: ColorTokenPath,
        value: OverrideMode<ColorSpec>,
    ) {
        paths[token.path] = OverrideValue.Color(value)
    }

    /**
     * Overrides one color token in every generated mode with an intake [value].
     *
     * @param token Color token to replace.
     * @param value Replacement color shared by both modes.
     */
    public fun colorSpec(
        token: ColorTokenPath,
        value: ColorSpec,
    ) {
        colorSpec(token, OverrideMode.Both(value))
    }

    /**
     * Overrides one color token in every generated mode.
     *
     * @param token Color token to replace.
     * @param value Replacement color shared by both modes.
     */
    public fun color(
        token: ColorTokenPath,
        value: Oklch,
    ) {
        color(token, OverrideMode.Both(value))
    }

    /**
     * Overrides the modal scrim with a mode-scoped intake [value].
     *
     * @param value Mode-scoped replacement scrim color.
     */
    public fun scrim(value: OverrideMode<ColorSpec>) {
        colorSpec(ColorTokenPath.Scrim, value)
    }

    /**
     * Overrides the modal scrim in every generated mode.
     *
     * @param value Replacement scrim color shared by both modes.
     */
    public fun scrim(value: ColorSpec) {
        colorSpec(ColorTokenPath.Scrim, value)
    }

    /**
     * Overrides one interaction state alpha.
     *
     * @param token State alpha to replace.
     * @param value Replacement alpha in `0..1`; out-of-range values clamp on application.
     */
    public fun stateAlpha(
        token: StateTokenPath,
        value: Float,
    ) {
        paths[token.path] = OverrideValue.Float(value)
    }

    /**
     * Overrides one interaction state alpha with a mode-scoped [value].
     *
     * @param token State alpha to replace.
     * @param value Mode-scoped replacement alpha in `0..1`.
     */
    public fun stateAlpha(
        token: StateTokenPath,
        value: OverrideMode<Float>,
    ) {
        paths[token.path] = OverrideValue.Float(value)
    }

    /**
     * Overrides one border width level.
     *
     * @param token Border width level to replace.
     * @param value Replacement magnitude in dp.
     */
    public fun borderWidth(
        token: BorderWidthTokenPath,
        value: DpValue,
    ) {
        paths[token.path] = OverrideValue.Dp(value)
    }

    /**
     * Overrides the brand gradient with a mode-scoped [value].
     *
     * @param value Mode-scoped replacement gradient.
     */
    public fun gradientBrand(value: OverrideMode<OklchGradient>) {
        paths[GradientTokenPath.Brand.path] = OverrideValue.Gradient(value)
    }

    /**
     * Overrides the brand gradient in every generated mode.
     *
     * @param value Replacement gradient shared by both modes.
     */
    public fun gradientBrand(value: OklchGradient) {
        gradientBrand(OverrideMode.Both(value))
    }

    /**
     * Overrides the surface gradient with a mode-scoped [value].
     *
     * @param value Mode-scoped replacement gradient.
     */
    public fun gradientSurface(value: OverrideMode<OklchGradient>) {
        paths[GradientTokenPath.Surface.path] = OverrideValue.Gradient(value)
    }

    /**
     * Overrides the surface gradient in every generated mode.
     *
     * @param value Replacement gradient shared by both modes.
     */
    public fun gradientSurface(value: OklchGradient) {
        gradientSurface(OverrideMode.Both(value))
    }

    /**
     * Overrides one spacing level.
     *
     * @param token Spacing level to replace.
     * @param value Replacement magnitude in dp.
     */
    public fun spacing(
        token: SpacingTokenPath,
        value: DpValue,
    ) {
        paths[token.path] = OverrideValue.Dp(value)
    }

    /**
     * Overrides one radius level.
     *
     * @param token Radius level to replace.
     * @param value Replacement magnitude in dp.
     */
    public fun radius(
        token: RadiusTokenPath,
        value: DpValue,
    ) {
        paths[token.path] = OverrideValue.Dp(value)
    }

    /**
     * Overrides one icon size level.
     *
     * @param token Icon size level to replace.
     * @param value Replacement magnitude in dp.
     */
    public fun iconSize(
        token: IconSizeTokenPath,
        value: DpValue,
    ) {
        paths[token.path] = OverrideValue.Dp(value)
    }

    /**
     * Overrides one avatar size level.
     *
     * @param token Avatar size level to replace.
     * @param value Replacement magnitude in dp.
     */
    public fun avatarSize(
        token: AvatarSizeTokenPath,
        value: DpValue,
    ) {
        paths[token.path] = OverrideValue.Dp(value)
    }

    /**
     * Overrides one control size level.
     *
     * @param token Control size level to replace.
     * @param value Replacement magnitude in dp.
     */
    public fun controlSize(
        token: ControlSizeTokenPath,
        value: DpValue,
    ) {
        paths[token.path] = OverrideValue.Dp(value)
    }

    /**
     * Overrides one dot size level.
     *
     * @param token Dot size level to replace.
     * @param value Replacement magnitude in dp.
     */
    public fun dotSize(
        token: DotSizeTokenPath,
        value: DpValue,
    ) {
        paths[token.path] = OverrideValue.Dp(value)
    }

    /**
     * Replaces one depth level wholesale.
     *
     * @param token Depth level to replace.
     * @param value Replacement elevation spec.
     */
    public fun depth(
        token: DepthTokenPath,
        value: DepthSpec,
    ) {
        paths[token.path] = OverrideValue.Depth(value)
    }

    /**
     * Replaces one depth level wholesale with a mode-scoped [value].
     *
     * @param token Depth level to replace.
     * @param value Mode-scoped replacement elevation spec.
     */
    public fun depth(
        token: DepthTokenPath,
        value: OverrideMode<DepthSpec>,
    ) {
        paths[token.path] = OverrideValue.Depth(value)
    }

    /**
     * Patches one depth level; only non-null patch fields are applied.
     *
     * @param token Depth level to patch.
     * @param patch Partial replacement fields.
     */
    public fun depthPatch(
        token: DepthTokenPath,
        patch: DepthSpecPatch,
    ) {
        paths[token.path] = OverrideValue.DepthPatch(patch)
    }

    /**
     * Replaces one motion purpose wholesale.
     *
     * @param token Motion purpose to replace.
     * @param value Replacement timing spec.
     */
    public fun motion(
        token: MotionTokenPath,
        value: MotionSpec,
    ) {
        paths[token.path] = OverrideValue.Motion(value)
    }

    /**
     * Patches one motion purpose; only non-null patch fields are applied.
     *
     * @param token Motion purpose to patch.
     * @param patch Partial replacement fields.
     */
    public fun motionPatch(
        token: MotionTokenPath,
        patch: MotionSpecPatch,
    ) {
        paths[token.path] = OverrideValue.MotionPatch(patch)
    }

    /**
     * Replaces one typography role wholesale.
     *
     * @param token Typography role to replace.
     * @param value Replacement composite.
     */
    public fun typography(
        token: TypographyTokenPath,
        value: TypeRole,
    ) {
        paths[token.path] = OverrideValue.Typography(value)
    }

    /**
     * Patches one typography role; only non-null patch fields are applied.
     *
     * @param token Typography role to patch.
     * @param patch Partial replacement fields.
     */
    public fun typographyPatch(
        token: TypographyTokenPath,
        patch: TypeRolePatch,
    ) {
        paths[token.path] = OverrideValue.TypographyPatch(patch)
    }

    /**
     * Records one raw dotted-path entry, for tokens without a typed builder function.
     *
     * @param path Stable dotted token path, for example `"color.surface.default"`.
     * @param value Override value recorded at [path].
     */
    public fun path(
        path: String,
        value: OverrideValue,
    ) {
        paths[path] = value
    }
}

/** Widens every scoped OKLCH replacement to the [ColorSpec] intake type. */
private fun OverrideMode<Oklch>.asColorSpecMode(): OverrideMode<ColorSpec> = when (this) {
    is OverrideMode.Both -> OverrideMode.Both(value)
    is OverrideMode.LightOnly -> OverrideMode.LightOnly(value)
    is OverrideMode.DarkOnly -> OverrideMode.DarkOnly(value)
    is OverrideMode.Split -> OverrideMode.Split(light, dark)
}

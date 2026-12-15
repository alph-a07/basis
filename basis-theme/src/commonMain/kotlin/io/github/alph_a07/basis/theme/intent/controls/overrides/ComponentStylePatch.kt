package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.tokens.core.BorderWidthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath
import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish
import kotlinx.serialization.Serializable

/**
 * Style patch for one component family; every field references a token path so patches stay
 * theme-agnostic and are resolved against the mode being generated.
 *
 * Irrelevant fields are ignored per component; unspecified fields keep the component's own
 * treatment defaults after cascade merging.
 *
 * @property surface Surface color path, e.g. [ColorTokenPath.SurfaceDefault].
 * @property content Content color path.
 * @property border Border color path.
 * @property radius Radius level path.
 * @property typography Typography role path.
 * @property padding Outer content padding spacing path.
 * @property gap Inner slot spacing path.
 * @property depth Depth level path defining elevation and shadow.
 * @property borderWidth Border width level path defining stroke thickness.
 * @property finish Rendering finish for the surface fill, or null for the language default.
 * @property language Design language override for matching entries, or null to inherit the global language.
 */
@Serializable
public data class ComponentStylePatch(
    public val surface: ColorTokenPath? = null,
    public val content: ColorTokenPath? = null,
    public val border: ColorTokenPath? = null,
    public val radius: RadiusTokenPath? = null,
    public val typography: TypographyTokenPath? = null,
    public val padding: SpacingTokenPath? = null,
    public val gap: SpacingTokenPath? = null,
    public val depth: DepthTokenPath? = null,
    public val borderWidth: BorderWidthTokenPath? = null,
    public val finish: SurfaceFinish? = null,
    public val language: DesignLanguage? = null,
)

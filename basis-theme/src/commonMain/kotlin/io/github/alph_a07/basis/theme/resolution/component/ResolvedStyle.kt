package io.github.alph_a07.basis.theme.resolution.component

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole
import kotlinx.serialization.Serializable

/**
 * Fully resolved styling attributes for a component instance.
 *
 * Properties resolve to concrete theme units ([Oklch], [DpValue], [TypeRole], [DepthSpec])
 * rather than symbolic token paths. Irrelevant or unspecified properties remain null, indicating
 * that the component should defer to its own default treatment.
 *
 * @property surface Surface fill color.
 * @property content Primary foreground content color.
 * @property border Stroke color for outlined or bordered surfaces.
 * @property radius Corner radius dimension.
 * @property typography Typography role.
 * @property padding Outer content padding dimension.
 * @property gap Inner slot spacing dimension.
 * @property depth Elevation and shadow spec.
 * @property borderWidth Border stroke width dimension.
 * @property finish Rendering finish for the surface fill, or null for the language default.
 * @property language Resolved design language for this entry.
 */
@Serializable
public data class ResolvedStyle(
    public val surface: Oklch? = null,
    public val content: Oklch? = null,
    public val border: Oklch? = null,
    public val radius: DpValue? = null,
    public val typography: TypeRole? = null,
    public val padding: DpValue? = null,
    public val gap: DpValue? = null,
    public val depth: DepthSpec? = null,
    public val borderWidth: DpValue? = null,
    public val finish: SurfaceFinish? = null,
    public val language: DesignLanguage = DesignLanguage.Tonal,
)

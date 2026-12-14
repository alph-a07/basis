package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.tokens.scalars.ShadowLayer
import kotlinx.serialization.Serializable

/**
 * Partial replacement of one depth level; only non-null fields are applied.
 *
 * [shadowAlpha] is mode-scoped because shadow strength differs per theme mode; when present
 * it sets every layer's alpha for the targeted mode. The remaining fields apply to every mode.
 *
 * @property elevation Replacement elevation in dp.
 * @property layers Replacement shadow layers, replacing the whole list when present.
 * @property shadowAlpha Mode-scoped shadow alpha applied to every layer in `0..1`.
 */
@Serializable
public data class DepthSpecPatch(
    public val elevation: DpValue? = null,
    public val layers: List<ShadowLayer>? = null,
    public val shadowAlpha: OverrideMode<Float>? = null,
)

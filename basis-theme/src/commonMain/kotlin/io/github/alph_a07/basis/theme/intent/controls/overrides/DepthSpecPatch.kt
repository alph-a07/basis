package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.core.DpValue
import kotlinx.serialization.Serializable

/**
 * Partial replacement of one depth level; only non-null fields are applied.
 *
 * [shadowAlpha] is mode-scoped because shadow strength differs per theme mode; the remaining fields
 * apply to every mode.
 *
 * @property elevation Replacement elevation in dp.
 * @property shadowAlpha Mode-scoped replacement shadow alpha in `0..1`.
 * @property shadowBlur Replacement shadow blur in dp.
 * @property shadowYOffset Replacement shadow vertical offset in dp.
 */
@Serializable
public data class DepthSpecPatch(
    public val elevation: DpValue? = null,
    public val shadowAlpha: OverrideMode<Float>? = null,
    public val shadowBlur: DpValue? = null,
    public val shadowYOffset: DpValue? = null,
)

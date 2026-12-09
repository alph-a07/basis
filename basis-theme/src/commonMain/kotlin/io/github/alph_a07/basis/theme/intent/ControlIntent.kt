package io.github.alph_a07.basis.theme.intent

import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.intent.controls.FontControl
import io.github.alph_a07.basis.theme.intent.controls.ModeControl
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.TokenOverrides
import kotlinx.serialization.Serializable

/**
 * Intent to drive fine-grained control over a resolved theme.
 *
 * @property tokens Canonical flat dotted-path token overrides; see [TokenOverrides].
 * @property components Ordered per-component style rules; see [ComponentOverrides].
 * @property mode Color modes generated for the resolved theme.
 * @property fonts Deep type locks such as per-level families and weight clamps; brand-level
 * typography identity belongs to [TypographyIdentity].
 * @property constraints Non-negotiable floors applied after all overrides.
 */
@Serializable
public data class ControlIntent(
    public val tokens: TokenOverrides? = null,
    public val components: ComponentOverrides? = null,
    public val mode: ModeControl? = null,
    public val fonts: FontControl? = null,
    public val constraints: ConstraintsControl? = null,
)

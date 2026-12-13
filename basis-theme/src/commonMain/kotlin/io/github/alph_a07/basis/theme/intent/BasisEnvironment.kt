package io.github.alph_a07.basis.theme.intent

import kotlinx.serialization.Serializable

/**
 * Host environment supplied to resolution alongside [BasisIntent], never serialized inside it.
 *
 * Environment inputs describe the device and host rendering context rather than authored design
 * choices, so they stay outside the intent schema: stored intent JSON contains no environment
 * fields. Hosts read the values from the platform (for example system dark theme, accessibility
 * contrast, and font scale) and pass them explicitly to `resolve`.
 *
 * @property darkTheme Whether the host currently prefers dark rendering. Mode generation is
 * governed by `ModeControl.targets`; this flag records host selection for reporting and golden
 * keying, and does not change generated tokens.
 * @property highContrast Whether the host requests high contrast; raises the effective minimum
 * content contrast ratio to `7.0` during enforcement.
 * @property fontScale Host font scale factor (`1.0` is unscaled). Carried for reporting and
 * host-side CSS emission parity; resolution does not bake it into `sp` tokens, because hosts
 * apply font scale again through render density.
 * @property reducedMotion Whether the host requests reduced motion; combined with
 * `MotionConstraint.preferReducedMotion` by logical OR during enforcement.
 * @property dynamicColor Whether dynamic (wallpaper-derived) color is available on the host.
 * Carried for reporting; no palette input accompanies it, so it changes no generated tokens.
 */
@Serializable
public data class BasisEnvironment(
    public val darkTheme: Boolean = false,
    public val highContrast: Boolean = false,
    public val fontScale: Float = 1f,
    public val reducedMotion: Boolean = false,
    public val dynamicColor: Boolean = false,
) {
    /** Default environment values: light, standard contrast, unscaled, full motion. */
    public companion object {
        /** The default environment used when resolution is called without one. */
        public val DEFAULT: BasisEnvironment = BasisEnvironment()
    }
}

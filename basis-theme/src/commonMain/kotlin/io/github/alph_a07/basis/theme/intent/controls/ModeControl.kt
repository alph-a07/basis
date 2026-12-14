package io.github.alph_a07.basis.theme.intent.controls

import io.github.alph_a07.basis.theme.core.ThemeMode
import kotlinx.serialization.Serializable

/**
 * Color-mode policy for the resolved theme.
 *
 * @property targets Set of theme modes to deliver in the resolved theme.
 * @property darkSurface Dark-mode surface style; authored, unlike host environment inputs.
 */
@Serializable
public data class ModeControl(
    public val targets: Set<ThemeMode> = setOf(ThemeMode.Light, ThemeMode.Dark),
    public val darkSurface: DarkSurfaceStyle = DarkSurfaceStyle.Tonal,
)

/** Dark-mode surface treatment for the default surface. */
@Serializable
public enum class DarkSurfaceStyle {
    /** Standard tonal dark surfaces. */
    Tonal,

    /** True-black default surface for OLED displays. */
    OledBlack,
}

package io.github.alph_a07.basis.components.surface

import io.github.alph_a07.basis.theme.intent.controls.overrides.BaseVariant
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentVariant

/**
 * Semantic presentation variants for [BasisSurface].
 *
 * Surfaces support foundational variants ([Default], [Elevated], [Outlined], [Inverse])
 * alongside surface-specific expansions such as [Recessed].
 */
public sealed interface SurfaceVariant : ComponentVariant {

    /** Primary surface background without elevation. */
    public data object Default : SurfaceVariant, ComponentVariant by BaseVariant.Default

    /** Raised surface with elevation depth and shadow. */
    public data object Elevated : SurfaceVariant, ComponentVariant by BaseVariant.Elevated

    /** Recessed or sunken surface background. */
    public data object Recessed : SurfaceVariant {
        override val name: String = "Recessed"
    }

    /** Outlined surface with a visible boundary stroke. */
    public data object Outlined : SurfaceVariant, ComponentVariant by BaseVariant.Outlined

    /** High-contrast inverse surface pairing with inverse content colors. */
    public data object Inverse : SurfaceVariant, ComponentVariant by BaseVariant.Inverse

    public companion object {

        /** All standard [SurfaceVariant] options. */
        public val entries: List<SurfaceVariant> =
            listOf(
                Default,
                Elevated,
                Recessed,
                Outlined,
                Inverse,
            )
    }
}

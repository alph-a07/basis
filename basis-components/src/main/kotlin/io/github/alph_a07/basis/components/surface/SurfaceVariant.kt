package io.github.alph_a07.basis.components.surface

/**
 * Semantic presentation variants for [BasisSurface].
 *
 * Surfaces support foundational variants ([Default], [Elevated], [Outlined], [Inverse])
 * alongside surface-specific expansions such as [Recessed].
 */
public enum class SurfaceVariant {
    /** Primary surface background without elevation. */
    Default,

    /** Raised surface with elevation depth and shadow. */
    Elevated,

    /** Recessed or sunken surface background. */
    Recessed,

    /** Outlined surface with a visible boundary stroke. */
    Outlined,

    /** High-contrast inverse surface pairing with inverse content colors. */
    Inverse,
}

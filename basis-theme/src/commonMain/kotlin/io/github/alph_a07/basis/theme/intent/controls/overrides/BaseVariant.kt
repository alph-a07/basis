package io.github.alph_a07.basis.theme.intent.controls.overrides

import kotlinx.serialization.Serializable

/**
 * Foundational collection of variants applicable across component families.
 *
 * Components can use these variants directly or define component-specific variant
 * hierarchies that compose with or extend [BaseVariant].
 */
@Serializable
public enum class BaseVariant : ComponentVariant {

    /** Default standard appearance. */
    Default,

    /** Primary emphasized appearance. */
    Primary,

    /** Secondary supporting appearance. */
    Secondary,

    /** Tertiary subtle appearance. */
    Tertiary,

    /** Solid filled appearance. */
    Filled,

    /** Outlined appearance with border stroke. */
    Outlined,

    /** Soft-tinted subtle appearance. */
    Soft,

    /** Borderless and background-free ghost appearance. */
    Ghost,

    /** Elevated appearance with depth and shadow. */
    Elevated,

    /** Tonal appearance. */
    Tonal,

    /** Inverted appearance for contrasting contexts. */
    Inverse,
}

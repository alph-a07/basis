package io.github.alph_a07.basis.theme.intent.controls.overrides

import kotlinx.serialization.Serializable

/**
 * Stable identifier of one foundational component family.
 *
 * Entries are added in lockstep with the implemented component they name; the documentation
 * catalog enforces a 1:1 match between this enum and the published components.
 */
@Serializable
public enum class ComponentId {
    /** Structural surface container. */
    Surface,
}

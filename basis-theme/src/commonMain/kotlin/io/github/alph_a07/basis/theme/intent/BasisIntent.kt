package io.github.alph_a07.basis.theme.intent

import kotlinx.serialization.Serializable

/**
 * A very flexible intent for a design-system handoff, with every axis optional and independently resolvable.
 *
 * Each axis answers one orthogonal question: [identity] who the brand is, [design] how the system
 * should feel, and [control] what is locked.
 *
 * Unspecified axes fall back to base defaults during resolution, so the empty intent is valid and
 * a fully locked design-system handoff expresses itself through [control] alone.
 *
 * @property identity Brand color, presence, and brand typography.
 * @property design Design-language feels: density, radius, typography, motion, tactile.
 * @property control Locked overrides, mode generation, and hard constraints.
 * @property schemaVersion Serialized intent schema version; migrated to
 * [CURRENT_SCHEMA_VERSION] during resolution.
 * @property engineVersion Reserved engine version, currently unused and ignored.
 */
@Serializable
public data class BasisIntent(
    public val identity: IdentityIntent? = null,
    public val design: DesignIntent? = null,
    public val control: ControlIntent? = null,
    public val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    public val engineVersion: Int? = null,
)

/** Current serialized [BasisIntent] schema version supported by resolution. */
public const val CURRENT_SCHEMA_VERSION: Int = 1

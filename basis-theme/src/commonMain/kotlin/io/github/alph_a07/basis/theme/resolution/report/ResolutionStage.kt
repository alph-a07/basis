package io.github.alph_a07.basis.theme.resolution.report

import kotlinx.serialization.Serializable

/** Pipeline stage that produced a [ReportEntry]. */
@Serializable
public enum class ResolutionStage {
    /** Input normalization and validation. */
    Normalize,

    /** Domain and interaction influence blending. */
    Domain,

    /** Mood preset and knob resolution. */
    Mood,

    /** Brand anchor application. */
    Identity,

    /** Font family assignment. */
    Fonts,

    /** Base token table population. */
    Base,

    /** Token family derivation. */
    Derive,

    /** Control override application. */
    Control,

    /** Hard-constraint enforcement. */
    Enforce,

    /** Component rule compilation into the resolved component table. */
    Component,

    /** Component foreground/background contrast enforcement. */
    ComponentContrast,

    /** Final emit. */
    Emit,
}

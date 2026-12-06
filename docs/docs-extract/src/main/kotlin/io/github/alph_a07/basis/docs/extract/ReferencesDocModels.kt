package io.github.alph_a07.basis.docs.extract

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Top-level symbol reference index document matching `references.schema.json`.
 *
 * Maps every cross-symbol KDoc reference, API parameter/field type, and symbol default expression
 * appearing in generated docs to either an internal Basis documentation route or an official
 * external web documentation URL.
 *
 * @property schemaVersion Semantic schema version.
 * @property provenance Origin of the document (`"generated"`).
 * @property source Source repository commit metadata.
 * @property references Sorted catalog of resolved documentation reference targets.
 */
@Serializable
public data class ReferencesDocument(
    val schemaVersion: String = "0.2.0",
    val provenance: String = "generated",
    val source: SourceCommit,
    val references: List<ReferenceEntryDoc>,
)

/** Destination classification for a documented symbol reference. */
@Serializable
public enum class ReferenceKind {
    /** Points to a documentation route inside Basis's own docs site. */
    @SerialName("internal")
    Internal,

    /** Points to an external web documentation page or repository source definition. */
    @SerialName("external")
    External,
}

/**
 * Resolved link target for a single documented symbol reference.
 *
 * @property symbol Canonical symbol or qualified member key (for example `Modifier` or `BasisSurface`).
 * @property kind Whether [href] resolves within Basis docs (`internal`) or on the web (`external`).
 * @property href Target internal path (leading `/docs/...`) or absolute HTTPS URL (`https://...`).
 * @property title Qualified symbol display label or hover title.
 */
@Serializable
public data class ReferenceEntryDoc(
    val symbol: String,
    val kind: ReferenceKind,
    val href: String,
    val title: String,
)

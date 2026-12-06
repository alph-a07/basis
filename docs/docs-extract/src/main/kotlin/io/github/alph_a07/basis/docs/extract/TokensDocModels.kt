package io.github.alph_a07.basis.docs.extract

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Top-level token catalog document model matching tokens.schema.json.
 *
 * @property schemaVersion Semantic schema version.
 * @property provenance Origin of the document.
 * @property source Source repository commit metadata.
 * @property tokens Resolved token catalog, one entry per dotted token path.
 */
@Serializable
public data class TokensDocument(
    val schemaVersion: String = "0.2.0",
    val provenance: String = "generated",
    val source: SourceCommit,
    val tokens: List<TokenDocEntry>,
)

/**
 * Documentation entity for a single resolved token path.
 *
 * @property path Stable dotted token path, e.g. `color.surface.default`.
 * @property family Token family prefix, e.g. `color`.
 * @property valueType Kotlin value type name the path resolves to.
 * @property summary KDoc summary of the owning token property, empty when undocumented.
 * @property defaultLight Resolved value in the light tree.
 * @property defaultDark Resolved value in the dark tree.
 * @property since Lifecycle version the token was added in, empty when undocumented.
 * @property deprecated Lifecycle version the token was deprecated in, empty when not deprecated.
 */
@Serializable
public data class TokenDocEntry(
    val path: String,
    val family: String,
    val valueType: String,
    val summary: String = "",
    val defaultLight: JsonElement,
    val defaultDark: JsonElement,
    val since: String = "",
    val deprecated: String = "",
)

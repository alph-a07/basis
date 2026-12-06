package io.github.alph_a07.basis.docs.extract

import kotlinx.serialization.Serializable

/**
 * Top-level sample index document model matching samples.schema.json.
 *
 * @property schemaVersion Semantic schema version.
 * @property provenance Origin of the document.
 * @property source Source repository commit metadata.
 * @property samples Indexed documentation samples, from source regions and annotation snippets.
 */
@Serializable
public data class SamplesDocument(
    val schemaVersion: String = "0.2.0",
    val provenance: String = "generated",
    val source: SourceCommit,
    val samples: List<SampleEntry>,
)

/**
 * One indexed documentation sample.
 *
 * @property id Stable sample identifier, unique across the index.
 * @property source Sample Kotlin source.
 * @property imports Import lines the sample requires.
 * @property owningComponent Component or modifier id the sample documents, empty when unowned.
 * @property sourceFile File the sample was extracted from.
 * @property since Lifecycle version the sample was added in, empty when undocumented.
 * @property deprecated Lifecycle version the sample was deprecated in, empty when not deprecated.
 */
@Serializable
public data class SampleEntry(
    val id: String,
    val source: String,
    val imports: List<String> = emptyList(),
    val owningComponent: String = "",
    val sourceFile: String = "",
    val since: String = "",
    val deprecated: String = "",
)

package io.github.alph_a07.basis.docs.extract

/**
 * Metadata-backed lookups over the KSP docs metadata for the intent vocabulary.
 *
 * @property metadata Machine-readable intent metadata emitted by `basis-theme-ksp`.
 */
internal class IntentMetadata(
    private val metadata: DocsMetadata,
) {

    fun choices(name: String): List<ChoiceDoc> {
        val vocabulary = metadata.enum(name) ?: error("Docs metadata is missing the '$name' enum.")
        require(vocabulary.entries.isNotEmpty()) { "Docs metadata declares no entries for '$name'." }

        return vocabulary.entries.map { entry ->
            ChoiceDoc(
                id = entry.id,
                label = KDocParser.formatLabel(entry.id),
                summary = entry.summary,
                since = entry.since,
                deprecated = entry.deprecated,
            )
        }
    }

    fun fields(
        className: String,
        propTags: Map<String, String>,
        defaults: Map<String, String> = emptyMap(),
        ranges: Map<String, RangeDoc> = emptyMap(),
    ): List<FieldDoc> {
        val classDoc = metadata.classDoc(className) ?: error("Docs metadata is missing the '$className' class.")

        return classDoc.properties.map { property ->
            val summary = propTags[property.name]?.let { KDocParser.extractFirstSentence(it) } ?: property.summary
            val typeLabel = if (property.nullable) "${property.type}?" else property.type
            val defaultExpr = defaults[property.name] ?: if (property.hasDefault) "default" else null

            FieldDoc(
                id = property.name,
                label = KDocParser.formatLabel(property.name),
                summary = summary,
                type = typeLabel,
                defaultValue = defaultExpr,
                range = ranges[property.name],
                since = property.since.ifEmpty { classDoc.since },
                deprecated = property.deprecated.ifEmpty { classDoc.deprecated },
            )
        }
    }

    fun knobs(propTags: Map<String, String>): List<KnobDoc> =
        metadata.knobs.map { knob ->
            val rawDoc = propTags[knob.id] ?: knob.summary
            val (neg, pos) = KDocParser.parseTowardLabels(rawDoc)

            KnobDoc(
                id = knob.id,
                label = KDocParser.formatLabel(knob.id),
                summary = KDocParser.extractFirstSentence(rawDoc),
                negativeLabel = knob.negativeLabel.ifBlank { neg },
                positiveLabel = knob.positiveLabel.ifBlank { pos },
                min = KNOB_MIN,
                max = KNOB_MAX,
                since = knob.since,
                deprecated = knob.deprecated,
            )
        }

    fun supportingColorsMax(): Int =
        metadata
            .classDoc("IdentityIntent")
            ?.properties
            ?.firstOrNull { it.name == "supportingColors" }
            ?.summary
            ?.let { KDocParser.extractFirstSentence(it) }
            ?.let { summary -> AT_MOST_REGEX.find(summary)?.groupValues?.get(1)?.toIntOrNull() }
            ?: DEFAULT_SUPPORTING_COLORS_MAX
}

private val AT_MOST_REGEX = Regex("""at most (\d+)""")

private const val KNOB_MIN = -1.0
private const val KNOB_MAX = 1.0
private const val DEFAULT_SUPPORTING_COLORS_MAX = 3

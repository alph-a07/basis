package io.github.alph_a07.basis.docs.extract

import java.io.File

/**
 * Extracts patch vocabulary and token ladders from basis-theme sources and the KSP docs metadata.
 *
 * @property overridesSourceDir Directory containing component override and patch Kotlin sources.
 * @property metadata Machine-readable patch and token path metadata emitted by `basis-theme-ksp`.
 */
public class PatchVocabularyExtractor(
    private val overridesSourceDir: File,
    private val metadata: DocsMetadata = DocsMetadata.loadFor(overridesSourceDir),
) {

    /**
     * Extracts the complete [PatchVocabularyDocument].
     *
     * @param commit Current git commit SHA.
     * @return Fully populated [PatchVocabularyDocument].
     */
    public fun extract(commit: String): PatchVocabularyDocument {
        val universalFile = File(overridesSourceDir, "UniversalStylePatch.kt")
        val extraFile = File(overridesSourceDir, "ComponentExtraPatch.kt")

        require(universalFile.exists()) { "Missing UniversalStylePatch.kt in $overridesSourceDir" }
        require(extraFile.exists()) { "Missing ComponentExtraPatch.kt in $overridesSourceDir" }

        return PatchVocabularyDocument(
            schemaVersion = "0.2.0",
            provenance = "generated",
            source = SourceCommit(commit = commit),
            universalFields = extractUniversalFields(universalFile.readText()),
            extraFamilies = extractExtraFamilies(),
            pathTypes = extractPathTypes(),
        )
    }

    private fun extractUniversalFields(source: String): List<UniversalFieldDoc> {
        val classKdoc = source.substringBefore("public data class UniversalStylePatch").substringAfterLast("/**")
        val propTags = KDocParser.parsePropertyTags(classKdoc)

        val fields = metadata.patches.universalFields.map { field -> universalField(field, propTags) }

        require(fields.isNotEmpty()) { "Docs metadata declares no universal patch fields." }

        return fields
    }

    private fun universalField(
        field: PatchFieldMetadata,
        propTags: Map<String, String>,
    ): UniversalFieldDoc {
        val summary =
            field.summary.ifBlank {
                propTags[field.name]?.let { KDocParser.extractFirstSentence(it) }.orEmpty()
            }

        if (field.kind == "enum") {
            return UniversalFieldDoc(
                name = field.name,
                type = "enum",
                typeName = field.typeName,
                summary = summary,
                values = enumValues(field.typeName),
                since = field.since,
                deprecated = field.deprecated,
            )
        }

        val pathType =
            metadata.tokenPathsByEnum(field.typeName)?.enumName
                ?: error("Docs metadata is missing token path family '${field.typeName}' for '${field.name}'.")

        return UniversalFieldDoc(
            name = field.name,
            type = "tokenPath",
            pathType = pathType,
            summary = summary,
            since = field.since,
            deprecated = field.deprecated,
        )
    }

    private fun enumValues(typeName: String): List<String> {
        val vocabulary =
            metadata.enum(typeName)
                ?: error("Docs metadata is missing the '$typeName' enum.")

        return vocabulary.entries.map { it.id }
    }

    private fun extractExtraFamilies(): List<ExtraFamilyDoc> {
        val families = metadata.patches.extraFamilies.map { family -> extraFamily(family) }

        require(families.isNotEmpty()) { "Docs metadata declares no component extra patch families." }

        return families
    }

    private fun extraFamily(family: ExtraFamilyMetadata): ExtraFamilyDoc =
        ExtraFamilyDoc(
            family = family.family,
            summary = family.summary,
            fields =
                family.fields.map { field ->
                    val resolvedPathType =
                        metadata.tokenPathsByEnum(field.typeName)?.enumName ?: field.typeName

                    ExtraFieldDoc(
                        name = field.name,
                        type = field.kind,
                        pathType = resolvedPathType,
                        summary = field.summary,
                        since = field.since.ifEmpty { family.since },
                        deprecated = field.deprecated.ifEmpty { family.deprecated },
                    )
                },
            since = family.since,
            deprecated = family.deprecated,
        )

    private fun extractPathTypes(): List<PathTypeDoc> =
        metadata.tokenPaths.map { tokenPath ->
            PathTypeDoc(
                pathType = tokenPath.enumName,
                prefix = tokenPath.prefix,
                ladder = tokenPath.paths,
                since = tokenPath.since,
                deprecated = tokenPath.deprecated,
            )
        }
}

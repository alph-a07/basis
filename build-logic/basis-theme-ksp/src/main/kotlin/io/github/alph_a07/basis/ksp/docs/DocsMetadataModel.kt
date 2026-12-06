package io.github.alph_a07.basis.ksp.docs

/** One property of a documented class. */
internal data class PropertyDoc(
    val name: String,
    val type: String,
    val qualifiedType: String,
    val nullable: Boolean,
    val hasDefault: Boolean,
    val summary: String,
    val since: String,
    val deprecated: String,
)

/** One documented class and its properties. */
internal data class ClassDoc(
    val name: String,
    val summary: String,
    val since: String,
    val deprecated: String,
    val properties: List<PropertyDoc>,
)

/** One enum entry with its KDoc summary and lifecycle tags. */
internal data class EntryDoc(
    val id: String,
    val summary: String,
    val since: String,
    val deprecated: String,
)

/** One enum vocabulary. */
internal data class EnumDoc(
    val name: String,
    val summary: String,
    val since: String,
    val deprecated: String,
    val entries: List<EntryDoc>,
)

/** One mood knob axis. */
internal data class KnobDoc(
    val id: String,
    val summary: String,
    val negativeLabel: String,
    val positiveLabel: String,
    val since: String,
    val deprecated: String,
)

/** One patch field on `UniversalStylePatch` or a `ComponentExtraPatch` family. */
internal data class PatchFieldDoc(
    val name: String,
    val kind: String,
    val typeName: String,
    val summary: String,
    val since: String,
    val deprecated: String,
)

/** One component extra patch family extending universal styling. */
internal data class ExtraFamilyDoc(
    val family: String,
    val summary: String,
    val since: String,
    val deprecated: String,
    val fields: List<PatchFieldDoc>,
)

/** Patch fields and extra families. */
internal data class PatchDoc(
    val universalFields: List<PatchFieldDoc>,
    val extraFamilies: List<ExtraFamilyDoc>,
)

/** Metadata for one token path leaf. */
internal data class TokenLeafDoc(
    val path: String,
    val summary: String,
    val since: String,
    val deprecated: String,
)

/** One generated token path enum and its dotted paths. */
internal data class TokenPathDoc(
    val enumName: String,
    val prefix: String,
    val since: String,
    val deprecated: String,
    val paths: List<String>,
    val tokens: List<TokenLeafDoc>,
)

/** Everything the docs metadata file carries. */
internal data class DocsMetadataModel(
    val classes: List<ClassDoc>,
    val enums: List<EnumDoc>,
    val knobs: List<KnobDoc>,
    val patches: PatchDoc,
    val tokenPaths: List<TokenPathDoc>,
)

/** Renders [DocsMetadataModel] as the docs metadata JSON document. */
internal object DocsMetadataEmitter {

    fun emit(model: DocsMetadataModel): String {
        val classes = model.classes.joinToString(",\n", transform = ::emitClass)
        val enums = model.enums.joinToString(",\n", transform = ::emitEnum)
        val knobs = model.knobs.joinToString(",\n", transform = ::emitKnob)
        val universal = model.patches.universalFields.joinToString(", ", transform = ::emitPatchField)
        val extraFamilies = model.patches.extraFamilies.joinToString(",\n", transform = ::emitExtraFamily)
        val tokenPaths = model.tokenPaths.joinToString(",\n", transform = ::emitTokenPath)

        return """
            |{
            |  "classes": [$classes],
            |  "enums": [$enums],
            |  "knobs": [$knobs],
            |  "patches": {"universalFields": [$universal], "extraFamilies": [$extraFamilies]},
            |  "tokenPaths": [$tokenPaths]
            |}
        """.trimMargin()
    }

    private fun emitClass(classDoc: ClassDoc): String {
        val properties = classDoc.properties.joinToString(", ", transform = ::emitProperty)

        return """{"name": ${classDoc.name.q()}, "summary": ${classDoc.summary.q()}, """ +
            """"since": ${classDoc.since.q()}, "deprecated": ${classDoc.deprecated.q()}, """ +
            """"properties": [$properties]}"""
    }

    private fun emitProperty(property: PropertyDoc): String =
        """{"name": ${property.name.q()}, "type": ${property.type.q()}, """ +
            """"qualifiedType": ${property.qualifiedType.q()}, "nullable": ${property.nullable}, """ +
            """"hasDefault": ${property.hasDefault}, "summary": ${property.summary.q()}, """ +
            """"since": ${property.since.q()}, "deprecated": ${property.deprecated.q()}}"""

    private fun emitEnum(enumDoc: EnumDoc): String {
        val entries =
            enumDoc.entries.joinToString(", ") { entry ->
                """{"id": ${entry.id.q()}, "summary": ${entry.summary.q()}, """ +
                    """"since": ${entry.since.q()}, "deprecated": ${entry.deprecated.q()}}"""
            }

        return """{"name": ${enumDoc.name.q()}, "summary": ${enumDoc.summary.q()}, """ +
            """"since": ${enumDoc.since.q()}, "deprecated": ${enumDoc.deprecated.q()}, """ +
            """"entries": [$entries]}"""
    }

    private fun emitKnob(knob: KnobDoc): String =
        """{"id": ${knob.id.q()}, "summary": ${knob.summary.q()}, """ +
            """"negativeLabel": ${knob.negativeLabel.q()}, "positiveLabel": ${knob.positiveLabel.q()}, """ +
            """"since": ${knob.since.q()}, "deprecated": ${knob.deprecated.q()}}"""

    private fun emitPatchField(field: PatchFieldDoc): String =
        """{"name": ${field.name.q()}, "kind": ${field.kind.q()}, "typeName": ${field.typeName.q()}, """ +
            """"summary": ${field.summary.q()}, "since": ${field.since.q()}, """ +
            """"deprecated": ${field.deprecated.q()}}"""

    private fun emitExtraFamily(family: ExtraFamilyDoc): String {
        val fields = family.fields.joinToString(", ", transform = ::emitPatchField)

        return """{"family": ${family.family.q()}, "summary": ${family.summary.q()}, """ +
            """"since": ${family.since.q()}, "deprecated": ${family.deprecated.q()}, "fields": [$fields]}"""
    }

    private fun emitTokenPath(tokenPath: TokenPathDoc): String {
        val paths = tokenPath.paths.joinToString(", ") { it.q() }
        val tokens =
            tokenPath.tokens.joinToString(", ") { leaf ->
                """{"path": ${leaf.path.q()}, "summary": ${leaf.summary.q()}, """ +
                    """"since": ${leaf.since.q()}, "deprecated": ${leaf.deprecated.q()}}"""
            }

        return """{"enumName": ${tokenPath.enumName.q()}, "prefix": ${tokenPath.prefix.q()}, """ +
            """"since": ${tokenPath.since.q()}, "deprecated": ${tokenPath.deprecated.q()}, """ +
            """"paths": [$paths], "tokens": [$tokens]}"""
    }
}

private fun String.q(): String = buildString {
    append('"')
    for (ch in this@q) {
        when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(ch)
        }
    }
    append('"')
}

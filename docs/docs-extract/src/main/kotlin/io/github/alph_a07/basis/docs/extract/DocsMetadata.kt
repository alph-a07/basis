package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One property of a documented intent class. */
@Serializable
public data class PropertyMetadata(
    val name: String,
    val type: String,
    val qualifiedType: String = "",
    val nullable: Boolean,
    val hasDefault: Boolean = false,
    val summary: String,
    val since: String = "",
    val deprecated: String = "",
)

/** One documented intent class. */
@Serializable
public data class ClassMetadata(
    val name: String,
    val summary: String = "",
    val since: String = "",
    val deprecated: String = "",
    val properties: List<PropertyMetadata>,
)

/** One enum entry of the KSP docs metadata. */
@Serializable
public data class EntryMetadata(
    val id: String,
    val summary: String,
    val since: String = "",
    val deprecated: String = "",
)

/** One enum vocabulary of the KSP docs metadata. */
@Serializable
public data class EnumMetadata(
    val name: String,
    val summary: String = "",
    val since: String = "",
    val deprecated: String = "",
    val entries: List<EntryMetadata>,
)

/** One mood knob of the KSP docs metadata. */
@Serializable
public data class KnobMetadata(
    val id: String,
    val summary: String,
    val negativeLabel: String,
    val positiveLabel: String,
    val since: String = "",
    val deprecated: String = "",
)

/** One patch field on `UniversalStylePatch` or a `ComponentExtraPatch` family. */
@Serializable
public data class PatchFieldMetadata(
    val name: String,
    val kind: String,
    val typeName: String,
    val summary: String,
    val since: String = "",
    val deprecated: String = "",
)

/** One component extra patch family extending universal styling. */
@Serializable
public data class ExtraFamilyMetadata(
    val family: String,
    val summary: String,
    val since: String = "",
    val deprecated: String = "",
    val fields: List<PatchFieldMetadata>,
)

/** Patch vocabulary of the KSP docs metadata. */
@Serializable
public data class PatchMetadata(
    val universalFields: List<PatchFieldMetadata>,
    val extraFamilies: List<ExtraFamilyMetadata>,
)

/** Metadata for one token path leaf. */
@Serializable
public data class TokenLeafMetadata(
    val path: String,
    val summary: String = "",
    val since: String = "",
    val deprecated: String = "",
)

/** One token path ladder of the KSP docs metadata. */
@Serializable
public data class TokenPathMetadata(
    val enumName: String,
    val prefix: String,
    val since: String = "",
    val deprecated: String = "",
    val paths: List<String>,
    val tokens: List<TokenLeafMetadata> = emptyList(),
)

/** Machine-readable docs metadata emitted by `basis-theme-ksp`. */
@Serializable
public data class DocsMetadata(
    val classes: List<ClassMetadata>,
    val enums: List<EnumMetadata>,
    val knobs: List<KnobMetadata>,
    val patches: PatchMetadata,
    val tokenPaths: List<TokenPathMetadata>,
) {
    /** Documented class with [name], or null when the module does not declare it. */
    public fun classDoc(name: String): ClassMetadata? = classes.firstOrNull { it.name == name }

    /** Enum vocabulary with [name], or null when the module does not declare it. */
    public fun enum(name: String): EnumMetadata? = enums.firstOrNull { it.name == name }

    /** Token path ladder with [prefix], or null when the module does not declare it. */
    public fun tokenPaths(prefix: String): TokenPathMetadata? = tokenPaths.firstOrNull { it.prefix == prefix }

    /** Token path ladder with [enumName], or null when the module does not declare it. */
    public fun tokenPathsByEnum(
        enumName: String,
    ): TokenPathMetadata? = tokenPaths.firstOrNull { it.enumName == enumName }

    public companion object {
        /** Reads the metadata emitted into the `basis-theme` KSP output directory. */
        public fun load(file: File): DocsMetadata {
            require(file.exists()) {
                "Missing docs metadata at ${file.absolutePath}. Run ./gradlew :basis-theme:kspCommonMainKotlinMetadata."
            }

            return Json { ignoreUnknownKeys = false }.decodeFromString(serializer(), file.readText())
        }

        /** Loads the metadata for the module that contains [start]. */
        public fun loadFor(start: File): DocsMetadata = load(defaultFile(resolveProjectRoot(start)))

        /** Location of the metadata file inside a `basis-theme` build directory. */
        public fun defaultFile(rootDir: File): File = File(rootDir, DEFAULT_RELATIVE_PATH)

        private const val DEFAULT_RELATIVE_PATH =
            "basis-theme/build/generated/ksp/metadata/commonMain/resources/io/github/alph_a07/basis/theme/docs/" +
                "generated/basis-theme-docs-metadata.json"
    }
}

package io.github.alph_a07.basis.docs.extract

import java.io.File

/**
 * Extracts intent vocabulary from basis-theme Kotlin sources, KDoc, and the KSP docs metadata.
 *
 * @property intentSourceDir Directory containing intent Kotlin source files.
 * @property metadata Machine-readable intent metadata emitted by `basis-theme-ksp`.
 */
public class IntentExtractor(
    private val intentSourceDir: File,
    metadata: DocsMetadata = DocsMetadata.loadFor(intentSourceDir),
) {

    private val metadata = IntentMetadata(metadata)

    /**
     * Extracts the complete [IntentDocument].
     *
     * @param commit Current git commit SHA.
     * @return Fully populated [IntentDocument].
     */
    public fun extract(commit: String): IntentDocument {
        val identityFile = File(intentSourceDir, "IdentityIntent.kt")
        val designFile = File(intentSourceDir, "DesignIntent.kt")
        val controlFile = File(intentSourceDir, "ControlIntent.kt")

        require(identityFile.exists()) { "Missing IdentityIntent.kt in $intentSourceDir" }
        require(designFile.exists()) { "Missing DesignIntent.kt in $intentSourceDir" }
        require(controlFile.exists()) { "Missing ControlIntent.kt in $intentSourceDir" }

        return IntentDocument(
            schemaVersion = "0.2.0",
            provenance = "generated",
            source = SourceCommit(commit = commit),
            identity = extractIdentity(identityFile.readText()),
            design = extractDesign(designFile.readText()),
            control = extractControl(controlFile.readText()),
        )
    }

    private fun extractIdentity(source: String): IdentityDoc {
        val propTags = KDocParser.parsePropertyTags(source.substringBefore("public data class IdentityIntent"))
        val defaults = KDocParser.extractPrimaryConstructorDefaults(source, "IdentityIntent")

        return IdentityDoc(
            presence = metadata.choices("BrandPresence"),
            neutralTone = metadata.choices("NeutralTone"),
            supportingColors = SupportingColorsDoc(max = metadata.supportingColorsMax()),
            fields = metadata.fields("IdentityIntent", propTags, defaults = defaults),
        )
    }

    private fun extractDesign(source: String): DesignDoc {
        val propTags = KDocParser.parsePropertyTags(source.substringBefore("public data class DesignIntent"))
        val defaults = KDocParser.extractPrimaryConstructorDefaults(source, "DesignIntent")

        return DesignDoc(
            fields = metadata.fields("DesignIntent", propTags, defaults = defaults),
            density = metadata.choices("DensityFeel"),
            radius = metadata.choices("RadiusFeel"),
            typography = metadata.choices("TypographyFeel"),
            motion = metadata.choices("MotionFeel"),
            tactile = metadata.choices("TactileFeel"),
            language = metadata.choices("DesignLanguage"),
        )
    }

    private fun extractControl(source: String): ControlDoc {
        val controlKdoc = source.substringBefore("public data class ControlIntent").substringAfterLast("/**")
        val propTags = KDocParser.parsePropertyTags(controlKdoc)
        val controlDefaults = KDocParser.extractPrimaryConstructorDefaults(source, "ControlIntent")

        return ControlDoc(
            fields = metadata.fields("ControlIntent", propTags, defaults = controlDefaults),
            mode =
                ModeControlDoc(
                    targets = metadata.choices("ThemeMode"),
                    fields = fieldsFor("ModeControl", File(intentSourceDir, "controls/ModeControl.kt")),
                ),
            fonts = FontControlDoc(fields = fieldsFor("FontControl", File(intentSourceDir, "controls/FontControl.kt"))),
            constraints =
                ConstraintsControlDoc(
                    fields = fieldsFor("ConstraintsControl", File(intentSourceDir, "controls/ConstraintsControl.kt")),
                ),
            tokens =
                TokenControlDoc(
                    fields =
                        fieldsFor(
                            "TokenOverrides",
                            File(intentSourceDir, "controls/overrides/TokenOverrides.kt"),
                        ).filter { it.id == "paths" },
                ),
            components =
                ComponentControlDoc(
                    fields =
                        fieldsFor(
                            "ComponentOverrides",
                            File(intentSourceDir, "controls/overrides/ComponentOverrides.kt"),
                        ),
                    components = metadata.choices("ComponentId"),
                    states = metadata.choices("StateId"),
                ),
        )
    }

    private fun fieldsFor(
        className: String,
        file: File,
    ): List<FieldDoc> {
        val defaults =
            if (file.exists()) {
                KDocParser.extractPrimaryConstructorDefaults(file.readText(), className)
            } else {
                emptyMap()
            }

        return metadata.fields(className, emptyMap(), defaults = defaults)
    }
}

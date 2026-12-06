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
        val moodFile = File(intentSourceDir, "MoodIntent.kt")
        val domainFile = File(intentSourceDir, "DomainIntent.kt")
        val controlFile = File(intentSourceDir, "ControlIntent.kt")

        require(identityFile.exists()) { "Missing IdentityIntent.kt in $intentSourceDir" }
        require(moodFile.exists()) { "Missing MoodIntent.kt in $intentSourceDir" }
        require(domainFile.exists()) { "Missing DomainIntent.kt in $intentSourceDir" }
        require(controlFile.exists()) { "Missing ControlIntent.kt in $intentSourceDir" }

        return IntentDocument(
            schemaVersion = "0.2.0",
            provenance = "generated",
            source = SourceCommit(commit = commit),
            identity = extractIdentity(identityFile.readText()),
            mood = extractMood(moodFile.readText()),
            domain = extractDomain(),
            control = extractControl(controlFile.readText()),
        )
    }

    private fun extractIdentity(source: String): IdentityDoc {
        val propTags = KDocParser.parsePropertyTags(source.substringBefore("public data class IdentityIntent"))
        val defaults = KDocParser.extractPrimaryConstructorDefaults(source, "IdentityIntent")

        return IdentityDoc(
            presence = metadata.choices("BrandPresence"),
            supportingColors = SupportingColorsDoc(max = metadata.supportingColorsMax()),
            fields = metadata.fields("IdentityIntent", propTags, defaults = defaults),
        )
    }

    private fun extractMood(source: String): MoodDoc {
        val knobsKdoc = source.substringBefore("public data class MoodKnobs").substringAfterLast("/**")
        val propTags = KDocParser.parsePropertyTags(knobsKdoc)

        return MoodDoc(
            presets = metadata.choices("MoodPreset"),
            knobs = metadata.knobs(propTags),
        )
    }

    private fun extractDomain(): DomainDoc =
        DomainDoc(
            domains = metadata.choices("ProductDomain"),
            interactions = metadata.choices("InteractionPattern"),
        )

    private fun extractControl(source: String): ControlDoc {
        val controlKdoc = source.substringBefore("public data class ControlIntent").substringAfterLast("/**")
        val propTags = KDocParser.parsePropertyTags(controlKdoc)
        val controlDefaults = KDocParser.extractPrimaryConstructorDefaults(source, "ControlIntent")

        return ControlDoc(
            fields = metadata.fields("ControlIntent", propTags, defaults = controlDefaults),
            mode =
                ModeControlDoc(
                    preferred = metadata.choices("ThemeMode"),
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

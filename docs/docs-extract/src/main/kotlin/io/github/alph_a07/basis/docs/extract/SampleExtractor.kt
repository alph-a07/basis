package io.github.alph_a07.basis.docs.extract

import java.io.File

/**
 * Extracts the documentation sample index from source regions and annotation snippets.
 *
 * @property snippetsFile Demo-app file holding `// region <id>` blocks.
 * @property componentsSourceDir Directory holding component and modifier Kotlin sources.
 */
public class SampleExtractor(
    private val snippetsFile: File,
    private val componentsSourceDir: File,
) {

    /**
     * Extracts the complete [SamplesDocument].
     *
     * @param commit Current git commit SHA.
     * @return Fully populated [SamplesDocument].
     * @throws IllegalArgumentException When two samples share an id.
     */
    public fun extract(commit: String): SamplesDocument {
        val samples = regionSamples() + annotationSamples()

        val duplicates = samples.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(duplicates.isEmpty()) { "Duplicate sample ids: ${duplicates.sorted()}" }

        return SamplesDocument(
            schemaVersion = "0.2.0",
            provenance = "generated",
            source = SourceCommit(commit = commit),
            samples = samples.sortedBy { it.id },
        )
    }

    private fun regionSamples(): List<SampleEntry> {
        if (!snippetsFile.exists()) return emptyList()

        val source = snippetsFile.readText()
        val imports = source.lines().filter { it.startsWith("import ") }
        val relativePath =
            snippetsFile
                .toRelativeString(resolveProjectRoot(snippetsFile))
                .replace('\\', '/')
        val samples = mutableListOf<SampleEntry>()

        var currentId: String? = null
        val body = StringBuilder()

        for (line in source.lines()) {
            val region = REGION_REGEX.find(line)
            val end = ENDREGION_REGEX.find(line)

            if (region != null) {
                currentId = region.groupValues[1]

                body.clear()
            } else if (end != null) {
                val id = currentId
                if (id != null) {
                    val rawBody = body.toString().trim()

                    samples +=
                        SampleEntry(
                            id = id,
                            source = rawBody,
                            imports = imports,
                            owningComponent = tagValue(rawBody, COMPONENT_TAG_REGEX) ?: owningComponentOf(id),
                            sourceFile = relativePath,
                            since = tagValue(rawBody, SINCE_TAG_REGEX).orEmpty(),
                            deprecated = tagValue(rawBody, DEPRECATED_TAG_REGEX).orEmpty(),
                        )
                }

                currentId = null
            } else if (currentId != null) {
                body.appendLine(line)
            }
        }

        return samples
    }

    private fun annotationSamples(): List<SampleEntry> {
        val files =
            componentsSourceDir
                .walkTopDown()
                .filter { it.isFile && it.name.endsWith(".kt") }
                .sortedBy { it.name }
                .toList()

        val samples = mutableListOf<SampleEntry>()

        for (file in files) {
            val source = file.readText()
            val relativePath =
                file
                    .toRelativeString(resolveProjectRoot(file))
                    .replace('\\', '/')

            ANNOTATION_REGEX.findAll(source).forEach { annotation ->
                val annotationBody = annotation.groupValues[1]
                val body = sampleCodeOf(annotationBody)

                if (body.isNotEmpty()) {
                    val id =
                        ID_REGEX
                            .find(annotationBody)
                            ?.groupValues
                            ?.get(1)
                            ?.trim()
                            .orEmpty()
                    val before = source.substring(0, annotation.range.first)
                    val kdoc = ModifierParsing.extractRawKdocBefore(before)
                    val sampleStem =
                        id
                            .ifEmpty { file.nameWithoutExtension.lowercase() }
                            .replace('-', '_')

                    samples +=
                        SampleEntry(
                            id = "annotation_$sampleStem",
                            source = body,
                            imports = SAMPLE_IMPORTS,
                            owningComponent = id,
                            sourceFile = relativePath,
                            since = KDocParser.parseSinceTag(kdoc).orEmpty(),
                            deprecated = KDocParser.parseDeprecated(kdoc).orEmpty(),
                        )
                }
            }
        }

        return samples
    }

    private fun sampleCodeOf(annotationBody: String): String {
        val sampleKey = SAMPLE_KEY_REGEX.find(annotationBody)?.groupValues?.get(1) ?: return ""
        val marker = "$sampleKey ="
        val index = annotationBody.indexOf(marker)
        if (index == -1) return ""

        return ModifierParsing
            .parseConcatenatedStrings(annotationBody.substring(index + marker.length))
            .trim()
    }

    private fun owningComponentOf(sampleId: String): String =
        COMPONENT_MARKER_REGEX
            .find(sampleId)
            ?.groupValues
            ?.get(1)
            ?.lowercase()
            .orEmpty()

    private fun tagValue(
        source: String,
        regex: Regex,
    ): String? =
        regex
            .find(source)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.ifEmpty { null }
}

private val REGION_REGEX = Regex("""//\s*region\s+(\S+)""")
private val ENDREGION_REGEX = Regex("""//\s*endregion\s+(\S+)""")
private val ANNOTATION_REGEX = Regex("""@Basis(?:Component|Modifier)Doc\(([\s\S]*?)\n\s*\)""")
private val ID_REGEX = Regex("""id\s*=\s*"([^"]+)"""")
private val SAMPLE_KEY_REGEX = Regex("""(quickStartSample|sampleCode)\s*=""")
private val COMPONENT_MARKER_REGEX = Regex("""quickstart_(\w+)""")
private val COMPONENT_TAG_REGEX = Regex("""//\s*@component:\s*(\S+)""")
private val SINCE_TAG_REGEX = Regex("""//\s*@since:\s*(.+)""")
private val DEPRECATED_TAG_REGEX = Regex("""//\s*@deprecated:\s*(.+)""")

/** Import prelude every annotation sample is compiled with, so snippets stay copy-paste complete. */
private val SAMPLE_IMPORTS =
    listOf(
        "import androidx.compose.foundation.BorderStroke",
        "import androidx.compose.foundation.focusable",
        "import androidx.compose.foundation.interaction.MutableInteractionSource",
        "import androidx.compose.foundation.layout.Box",
        "import androidx.compose.foundation.layout.Column",
        "import androidx.compose.foundation.layout.Row",
        "import androidx.compose.foundation.layout.fillMaxSize",
        "import androidx.compose.foundation.layout.padding",
        "import androidx.compose.foundation.layout.size",
        "import androidx.compose.foundation.shape.CircleShape",
        "import androidx.compose.foundation.shape.RoundedCornerShape",
        "import androidx.compose.foundation.text.BasicText",
        "import androidx.compose.runtime.Composable",
        "import androidx.compose.runtime.CompositionLocalProvider",
        "import androidx.compose.runtime.getValue",
        "import androidx.compose.runtime.mutableStateOf",
        "import androidx.compose.runtime.remember",
        "import androidx.compose.runtime.setValue",
        "import androidx.compose.ui.Modifier",
        "import androidx.compose.ui.semantics.Role",
        "import androidx.compose.ui.semantics.contentDescription",
        "import androidx.compose.ui.semantics.role",
        "import androidx.compose.ui.semantics.stateDescription",
        "import androidx.compose.ui.unit.dp",
        "import io.github.alph_a07.basis.components.modifiers.LocalBasisBackdrop",
        "import io.github.alph_a07.basis.components.modifiers.basisBackdrop",
        "import io.github.alph_a07.basis.components.modifiers.basisBorder",
        "import io.github.alph_a07.basis.components.modifiers.basisClearAndSetSemantics",
        "import io.github.alph_a07.basis.components.modifiers.basisClickable",
        "import io.github.alph_a07.basis.components.modifiers.basisClip",
        "import io.github.alph_a07.basis.components.modifiers.basisFocusable",
        "import io.github.alph_a07.basis.components.modifiers.basisFocusRing",
        "import io.github.alph_a07.basis.components.modifiers.basisIndication",
        "import io.github.alph_a07.basis.components.modifiers.basisMinTouchTarget",
        "import io.github.alph_a07.basis.components.modifiers.basisPadding",
        "import io.github.alph_a07.basis.components.modifiers.basisSelectable",
        "import io.github.alph_a07.basis.components.modifiers.basisSemantics",
        "import io.github.alph_a07.basis.components.modifiers.basisToggleable",
        "import io.github.alph_a07.basis.components.modifiers.rememberBasisBackdropState",
        "import io.github.alph_a07.basis.components.surface.BasisSurface",
        "import io.github.alph_a07.basis.components.surface.SurfaceVariant",
        "import io.github.alph_a07.basis.components.theme.BasisTheme",
        "import io.github.alph_a07.basis.components.theme.conversion.toDp",
        "import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage",
    )

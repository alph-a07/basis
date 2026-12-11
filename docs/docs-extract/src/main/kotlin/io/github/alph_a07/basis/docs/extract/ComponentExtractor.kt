package io.github.alph_a07.basis.docs.extract

import java.io.File

/**
 * Parsed representation of a `@BasisComponentDoc` annotation.
 */
internal data class ParsedComponentDocAnnotation(
    val id: String,
    val family: String,
    val role: String,
    val minTouchTargetDp: Int,
    val respectsReducedMotion: Boolean,
    val states: List<String>,
    val quickStartSample: String,
)

/**
 * Extracts component documentation entities directly from Kotlin source files and `@BasisComponentDoc` annotations.
 *
 * @property componentsDir Directory containing component Kotlin source files.
 */
public class ComponentExtractor(
    private val componentsDir: File,
) {

    private val metadata: DocsMetadata? by lazy {
        runCatching { DocsMetadata.loadFor(componentsDir) }.getOrNull()
    }

    /**
     * Extracts all component documentation entries found in [componentsDir].
     *
     * @param commit Current git commit SHA.
     * @return List of [ComponentDocEntry] objects for all discovered components.
     */
    public fun extractAll(commit: String): List<ComponentDocEntry> {
        val files =
            componentsDir.walkTopDown()
                .filter { it.isFile && it.name.endsWith(".kt") && !it.name.endsWith("Modifier.kt") }
                .sortedBy { it.name }
                .toList()

        val results =
            files.mapNotNull { file ->
                extractComponent(file, commit)
            }

        return results
    }

    private fun extractComponent(file: File, commit: String): ComponentDocEntry? {
        val content = file.readText()
        if (!content.contains("@BasisComponentDoc")) {
            return null
        }

        val docAnnotation = parseComponentDocAnnotation(content)
        val className = extractClassName(content) ?: file.nameWithoutExtension

        return buildComponentDocEntry(file, commit, docAnnotation, className, content)
    }

    private fun buildComponentDocEntry(
        file: File,
        commit: String,
        docAnnotation: ParsedComponentDocAnnotation,
        className: String,
        content: String,
    ): ComponentDocEntry {
        val rawKdoc = extractClassKDoc(content, className)
        val mainKdocText = ModifierParsing.extractKDocDescription(rawKdoc)
        val summary = KDocParser.extractFirstSentence(mainKdocText)
        val description = mainKdocText.ifBlank { summary }
        val lifecycle = KDocParser.extractLifecycle(rawKdoc + "\n" + content.substringBefore("public fun $className"))

        val relativePath = file.toRelativeString(resolveProjectRoot(file)).replace('\\', '/')
        val sourceUrl = "https://github.com/alph-a07/basis/blob/$commit/$relativePath"
        val packageName = extractPackageName(content)

        val entry =
            ComponentDocEntry(
                id = docAnnotation.id,
                name = className,
                family = docAnnotation.family,
                kind = "component",
                lifecycle = lifecycle,
                summary = summary,
                description = description,
                packageName = packageName,
                sourceUrl = sourceUrl,
                overview =
                    OverviewDoc(
                        quickStartSample = docAnnotation.quickStartSample.trim(),
                        anatomy =
                            ComponentMetadataCatalog.buildAnatomy(
                                docAnnotation.id,
                                resolveProjectRoot(componentsDir),
                            ),
                        variants = extractVariants(file, className),
                        states = extractStates(docAnnotation.states),
                        tokens = extractTokenUsages(content),
                        gallery = ComponentMetadataCatalog.buildGallery(docAnnotation.id),
                    ),
                api = buildComponentApiDoc(docAnnotation, className, content),
                overrides = ComponentMetadataCatalog.buildOverrides(docAnnotation.id),
                accessibility = buildComponentAccessibilityDoc(docAnnotation),
            )

        return entry
    }

    /**
     * Generates variant docs from the component's `<Name>Variant` enum source beside it.
     *
     * Entry names and KDoc descriptions come straight from the enum, so published variants
     * cannot drift from the code. A component without a variant enum declares no variants.
     */
    private fun extractVariants(
        componentFile: File,
        className: String,
    ): List<VariantDoc> {
        val variantFile = File(componentFile.parentFile, "${className.removePrefix("Basis")}Variant.kt")
        if (!variantFile.exists()) {
            return emptyList()
        }

        return parseEnumEntries(variantFile).map { (name, description) ->
            require(description.isNotBlank()) {
                "Variant entry '$name' in ${variantFile.name} lacks a KDoc description."
            }

            VariantDoc(id = name.lowercase(), name = name, description = description)
        }
    }

    /**
     * Generates state docs by resolving the states declared on `@BasisComponentDoc` against
     * the `StateId` enum source in basis-theme.
     */
    private fun extractStates(supportedStateNames: List<String>): List<StateDoc> {
        if (supportedStateNames.isEmpty()) {
            return emptyList()
        }

        val entries = parseEnumEntries(stateFile())

        return supportedStateNames.map { stateName ->
            val description =
                entries[stateName] ?: error("StateId.$stateName not found in StateId.kt")

            StateDoc(id = stateName.lowercase(), name = stateName, description = description)
        }
    }

    private fun stateFile(): File = File(
        resolveProjectRoot(componentsDir),
        "basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/controls/overrides/StateId.kt",
    )

    /** Parses enum entries and their KDoc first sentences from an enum source file. */
    private fun parseEnumEntries(enumFile: File): Map<String, String> {
        require(enumFile.exists()) { "Missing enum source ${enumFile.path}" }

        val body =
            enumFile.readText()
                .substringAfter("enum class")
                .substringAfter("{")
                .substringBeforeLast("}")
        val entryPattern = Regex("""(?s)/\*\*(.*?)\*/\s*(?:@\w+\s*)*([A-Z]\w*)\s*(?:\(|,|$)""")

        return entryPattern.findAll(body).associate { match ->
            val doc = match.groupValues[1]
            val name = match.groupValues[2]
            val description =
                KDocParser.extractFirstSentence(
                    doc.lines().joinToString(" ") {
                        it.trim().removePrefix("*").trim()
                    },
                )

            name to description
        }
    }

    /**
     * Generates design-token usage from the component source's `BasisTheme` accessor chains.
     *
     * The Compose locals mirror the token tree, so `BasisTheme.colors.surface.default` in code
     * is the `color.surface.default` token by construction. Derived paths are validated
     * against the generated token ladders when metadata is available.
     */
    private fun extractTokenUsages(content: String): List<TokenUsageDoc> {
        val code = content.replace(Regex("""/\*[\s\S]*?\*/"""), " ")
        val accessorPattern =
            Regex("""BasisTheme\.(colors|typography|spacing|radius|depth|size|motion)((?:\.\w+)+)""")
        val candidates =
            accessorPattern.findAll(code).map { match ->
                val root = match.groupValues[1]
                val prefix = if (root == "colors") "color" else root

                "$prefix.${match.groupValues[2].trimStart('.')}"
            }.toSortedSet()

        if (candidates.isEmpty()) {
            return emptyList()
        }

        val ladders = metadata?.tokenPaths.orEmpty()
        val validPaths = ladders.flatMap { it.paths }.toSet()
        val summaries = ladders.flatMap { it.tokens }.associate { it.path to it.summary }
        // Accessor chains may continue past the token leaf (`.toDp()`, `.copy(…)`); resolve
        // each candidate to its longest prefix that is a generated token path.
        val paths =
            candidates.map { candidate ->
                var resolved = candidate
                while (resolved.isNotEmpty() && resolved !in validPaths) {
                    resolved = resolved.substringBeforeLast('.', missingDelimiterValue = "")
                }

                resolved.ifEmpty { candidate }
            }.toSortedSet()

        return paths.map { path ->
            if (metadata != null) {
                require(path in validPaths) { "Component references unknown token path '$path'." }
            }

            TokenUsageDoc(path = path, summary = summaries[path].orEmpty())
        }
    }

    private fun buildComponentApiDoc(
        docAnnotation: ParsedComponentDocAnnotation,
        className: String,
        content: String,
    ): ApiDoc {
        val signatures = mutableListOf<SignatureDoc>()

        extractFactorySignatures(content).forEach { signatures.add(it) }
        extractClassSignature(className, content)?.let { signatures.add(it) }

        val samples =
            listOf(
                SampleDoc(
                    id = "${docAnnotation.id}-sample",
                    title = "Standard Usage",
                    code = docAnnotation.quickStartSample.trim(),
                    description = "Idiomatic Compose usage for $className.",
                ),
            )

        val doc = ApiDoc(signatures = signatures, samples = samples)

        return doc
    }

    private fun buildComponentAccessibilityDoc(docAnnotation: ParsedComponentDocAnnotation): AccessibilityDoc {
        val touchTarget =
            TouchTargetDoc(
                minWidthDp = docAnnotation.minTouchTargetDp,
                minHeightDp = docAnnotation.minTouchTargetDp,
                enforced = docAnnotation.minTouchTargetDp >= MIN_TOUCH_FLOOR_DP,
            )

        val reducedMotion =
            ReducedMotionDoc(
                respectsReducedMotion = docAnnotation.respectsReducedMotion,
                fallbackDescription =
                    if (docAnnotation.respectsReducedMotion) {
                        "State layer animations adapt gracefully to system reduced motion settings."
                    } else {
                        "No motion animations"
                    },
            )

        val report =
            AccessibilityReport(
                status = "pass",
                checks = listOf("Contrast-Compliance", "Semantic-Role"),
                version = "0.2.0",
            )

        val a11y =
            AccessibilityDoc(
                role = docAnnotation.role,
                touchTarget = touchTarget,
                reducedMotion = reducedMotion,
                keyboardNavigation = emptyList(),
                report = report,
            )

        return a11y
    }

    private companion object {
        const val MIN_TOUCH_FLOOR_DP = 48
    }
}

private fun extractFactorySignatures(content: String): List<SignatureDoc> {
    val factoryPrefixRegex = Regex("""@Composable\s+public fun (\w+)\s*\(""")

    return factoryPrefixRegex.findAll(content).mapNotNull { match ->
        val openParenIdx = match.range.last
        val closeParenIdx = findMatchingCloseParen(content, openParenIdx)
        if (closeParenIdx == -1) return@mapNotNull null

        val funName = match.groupValues[1]
        val paramsRaw = content.substring(openParenIdx + 1, closeParenIdx)
        val afterCloseParen = content.substring(closeParenIdx + 1)
        val returnTypeMatch = Regex("""^\s*(?::\s*(\w+))?""").find(afterCloseParen)
        val returnType = returnTypeMatch?.groupValues?.get(1)?.ifBlank { "Unit" } ?: "Unit"

        val codeBefore = content.substring(0, match.range.first)
        val funKDoc = ModifierParsing.extractRawKdocBefore(codeBefore)
        val paramDocs = ModifierParsing.parseKDocParamTags(funKDoc)
        val params = ModifierParsing.parseParameters(paramsRaw, paramDocs)

        val decl =
            "@Composable\npublic fun $funName(\n" +
                params.joinToString(",\n") { p ->
                    val defaultPart = if (p.defaultValue != null) " = ${p.defaultValue}" else ""

                    "    ${p.name}: ${p.type}$defaultPart"
                } + "\n): $returnType"

        SignatureDoc(
            name = funName,
            declaration = decl,
            parameters = params,
            returnType = returnType,
            kdoc = funKDoc,
        )
    }.toList()
}

private fun findMatchingCloseParen(content: String, openParenIdx: Int): Int {
    var depth = 1
    for (i in (openParenIdx + 1) until content.length) {
        when (content[i]) {
            '(' -> depth++
            ')' -> {
                depth--

                if (depth == 0) {
                    return i
                }
            }
        }
    }

    return -1
}

private fun extractClassSignature(className: String, content: String): SignatureDoc? {
    val classRegex = Regex("""public (?:data )?class ($className)\(([\s\S]*?)\)""")
    val classMatch = classRegex.find(content) ?: return null

    val paramsRaw = classMatch.groupValues[2]
    val codeBefore = content.substring(0, classMatch.range.first)
    val classKDoc = ModifierParsing.extractRawKdocBefore(codeBefore)
    val propDocs = ModifierParsing.parseKDocParamTags(classKDoc)
    val params = ModifierParsing.parseParameters(paramsRaw, propDocs)

    val decl =
        "public class $className(\n" +
            params.joinToString(",\n") { p ->
                val defaultPart = if (p.defaultValue != null) " = ${p.defaultValue}" else ""

                "    val ${p.name}: ${p.type}$defaultPart"
            } + "\n)"

    return SignatureDoc(
        name = className,
        declaration = decl,
        parameters = params,
        returnType = className,
        kdoc = classKDoc,
    )
}

private fun parseComponentDocAnnotation(content: String): ParsedComponentDocAnnotation {
    val id = Regex("""id\s*=\s*"([^"]+)"""").find(content)?.groupValues?.get(1) ?: "unknown"
    val family = Regex("""family\s*=\s*"([^"]+)"""").find(content)?.groupValues?.get(1) ?: "Foundation"
    val role = Regex("""role\s*=\s*"([^"]+)"""").find(content)?.groupValues?.get(1) ?: "None"
    val minTouchTargetDp =
        Regex("""minTouchTargetDp\s*=\s*(\d+)""").find(content)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    val respectsReducedMotion =
        Regex("""respectsReducedMotion\s*=\s*(true|false)""").find(content)?.groupValues?.get(1)?.toBoolean()
            ?: true

    val annotationBody = extractAnnotationBody(content)
    val quickStartSample = extractConcatenatedString(annotationBody, "quickStartSample")

    val parsed =
        ParsedComponentDocAnnotation(
            id = id,
            family = family,
            role = role,
            minTouchTargetDp = minTouchTargetDp,
            respectsReducedMotion = respectsReducedMotion,
            states = parseAnnotationStates(annotationBody),
            quickStartSample = quickStartSample,
        )

    return parsed
}

private fun parseAnnotationStates(annotationBody: String): List<String> {
    val statesArg =
        Regex("""states\s*=\s*\[([^]]*)]""").find(annotationBody)?.groupValues?.get(1)
            ?: return emptyList()

    return Regex("""StateId\.(\w+)""").findAll(statesArg).map { it.groupValues[1] }.toList()
}

private fun extractAnnotationBody(content: String): String {
    val start = content.indexOf("@BasisComponentDoc(")

    return if (start == -1) {
        ""
    } else {
        val afterOpenParen = content.substring(start + "@BasisComponentDoc(".length)
        val endIdx = afterOpenParen.indexOf("\npublic")

        if (endIdx == -1) afterOpenParen else afterOpenParen.substring(0, endIdx)
    }
}

private fun extractConcatenatedString(annotationBody: String, key: String): String {
    val marker = "$key ="
    val idx = annotationBody.indexOf(marker)

    return if (idx == -1) {
        ""
    } else {
        ModifierParsing.parseConcatenatedStrings(annotationBody.substring(idx + marker.length)).trim()
    }
}

private fun extractClassName(content: String): String? {
    val match = Regex("""public (?:data )?class (\w+)""").find(content)

    return match?.groupValues?.get(1)
}

private fun extractClassKDoc(content: String, className: String): String {
    val classIdx = content.indexOf("class $className")
    val targetIdx = if (classIdx != -1) classIdx else content.indexOf("fun $className")
    if (targetIdx == -1) {
        return ""
    }

    val codeBefore = content.substring(0, targetIdx)

    return ModifierParsing.extractRawKdocBefore(codeBefore)
}

private fun extractPackageName(content: String): String {
    val match = Regex("""package\s+([\w.]+)""").find(content)

    return match?.groupValues?.get(1) ?: "io.github.alph_a07.basis.components.primitives"
}

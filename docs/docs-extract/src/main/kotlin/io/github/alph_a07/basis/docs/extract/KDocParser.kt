package io.github.alph_a07.basis.docs.extract

/**
 * Parser for Kotlin KDoc comments, lifecycle tags, and constructor defaults.
 */
public object KDocParser {

    private val knobTowardRegex = Regex("""(\w[\w-]*)\s+toward\s+(\w[\w-]*)(?:[;.]|$)""")
    private val propertyTagRegex =
        Regex("""@property\s+(\w+)\s+([\s\S]*?)(?=@(?:property|param|return|throws|since|deprecated)|\*/|$)""")
    private val sinceTagRegex =
        Regex("""@since\s+([\s\S]*?)(?=@(?:property|param|return|throws|since|deprecated)|\*/|$)""")
    private val deprecatedTagRegex =
        Regex("""@deprecated\s+([\s\S]*?)(?=@(?:property|param|return|throws|since|deprecated)|\*/|$)""")
    private val deprecatedAnnotationRegex =
        Regex("""@Deprecated\s*\(\s*(?:message\s*=\s*)?"([^"]+)"""")

    /**
     * Extracts the first sentence from a documentation block.
     *
     * @param text Documentation string.
     * @return First sentence ending with a period, or entire string trimmed.
     */
    public fun extractFirstSentence(text: String): String {
        val clean = text.trim()
        val parts = clean.split(". ")
        var accumulated = ""

        for (part in parts) {
            accumulated = if (accumulated.isEmpty()) part else "$accumulated. $part"

            if (!part.endsWith("e.g") && !part.endsWith("i.e")) {
                return if (accumulated.endsWith('.')) accumulated else "$accumulated."
            }
        }

        return if (clean.endsWith('.')) clean else "$clean."
    }

    /**
     * Parses negative and positive labels from a knob toward clause.
     *
     * @param propertyDoc Documentation text following `@property <knob>`.
     * @return Pair of negative and positive label strings.
     * @throws IllegalArgumentException If no toward clause is present.
     */
    public fun parseTowardLabels(propertyDoc: String): Pair<String, String> {
        val match =
            knobTowardRegex.find(propertyDoc)
                ?: throw IllegalArgumentException("No 'A toward B' clause found in: $propertyDoc")

        return Pair(match.groupValues[1], match.groupValues[2])
    }

    /**
     * Extracts all `@property` tags from a KDoc block.
     *
     * @param kdoc Raw KDoc block content.
     * @return Map of property name to raw documentation text.
     */
    public fun parsePropertyTags(kdoc: String): Map<String, String> = buildMap {
        propertyTagRegex.findAll(kdoc).forEach { match ->
            val name = match.groupValues[1]
            val desc =
                match.groupValues[2].lines()
                    .joinToString(" ") { it.trim().removePrefix("*").trim() }
                    .trim()

            put(name, desc)
        }
    }

    /**
     * Extracts the `@since` version string from [kdoc], or `null` when absent.
     */
    public fun parseSinceTag(kdoc: String): String? =
        sinceTagRegex
            .find(kdoc)
            ?.groupValues
            ?.getOrNull(1)
            ?.let(::cleanTagBody)
            ?.ifBlank { null }

    /**
     * Extracts the `@deprecated` tag text or `@Deprecated` annotation message from [kdocAndAnnotations].
     */
    public fun parseDeprecated(kdocAndAnnotations: String): String? =
        deprecatedAnnotationRegex
            .find(kdocAndAnnotations)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.ifBlank { null }
            ?: deprecatedTagRegex
                .find(kdocAndAnnotations)
                ?.groupValues
                ?.getOrNull(1)
                ?.let(::cleanTagBody)
                ?.ifBlank { null }

    /**
     * Extracts primary constructor default value expressions for [className] in [source].
     */
    public fun extractPrimaryConstructorDefaults(
        source: String,
        className: String,
    ): Map<String, String> = buildMap {
        val match = Regex("""(?:data\s+)?class\s+$className\s*\(""").find(source)
        val openIdx = match?.range?.last ?: -1
        val closeIdx = if (openIdx != -1) findMatchingParen(source, openIdx) else -1

        if (closeIdx != -1) {
            val rawParams = source.substring(openIdx + 1, closeIdx)

            ModifierParsing.splitParameters(rawParams).forEach { param ->
                val parsed = parseParamDefault(param)

                if (parsed != null) {
                    put(parsed.first, parsed.second)
                }
            }
        }
    }

    /**
     * Extracts enum entries and their leading KDoc summaries from source text.
     *
     * @param enumSource Source text containing an enum class definition.
     * @return Map of enum entry identifier to its documentation summary.
     */
    public fun parseEnumEntries(enumSource: String): Map<String, String> {
        val enumBody = enumSource.substringAfter('{').substringBefore('}')
        val entryRegex = Regex("""(?:/\*\*([\s\S]*?)\*/\s*)?([A-Za-z0-9_]+)\s*(?:\([^)]*\))?\s*,""")

        return buildMap {
            entryRegex.findAll(enumBody).forEach { match ->
                val rawDoc = match.groupValues[1]
                val entryId = match.groupValues[2]
                val docClean =
                    rawDoc.lines()
                        .joinToString(" ") { it.trim().removePrefix("*").trim() }
                        .trim()

                put(entryId, extractFirstSentence(docClean))
            }
        }
    }

    /**
     * Formats an identifier (camelCase or PascalCase) into human-readable Title Case.
     *
     * @param identifier Identifier string to format.
     * @return Space-separated Title Case label.
     */
    public fun formatLabel(identifier: String): String = buildString {
        identifier.forEachIndexed { index, char ->
            if (index > 0 && char.isUpperCase() && !identifier[index - 1].isUpperCase()) {
                append(' ')
            }

            if (index == 0) {
                append(char.uppercaseChar())
            } else {
                append(char)
            }
        }
    }

    /**
     * Builds a [LifecycleDoc] from `@since` and `@deprecated` / `@Deprecated` declarations.
     */
    public fun extractLifecycle(
        kdocAndAnnotations: String,
        defaultAddedIn: String = "0.1.0",
    ): LifecycleDoc {
        val addedIn = parseSinceTag(kdocAndAnnotations) ?: defaultAddedIn
        val deprecatedMsg = parseDeprecated(kdocAndAnnotations)

        return if (deprecatedMsg != null) {
            val versionToken =
                Regex("""\b\d+\.\d+\.\d+\b""").find(deprecatedMsg)?.value ?: addedIn

            LifecycleDoc(
                status = "deprecated",
                addedIn = addedIn,
                deprecatedIn = versionToken,
                deprecationReason = deprecatedMsg,
            )
        } else {
            LifecycleDoc(status = "stable", addedIn = addedIn)
        }
    }
}

private fun cleanTagBody(raw: String): String =
    raw.lines().joinToString(" ") { it.trim().removePrefix("*").trim() }.trim()

private fun parseParamDefault(param: String): Pair<String, String>? {
    val colonIdx = param.indexOf(':')
    var result: Pair<String, String>? = null

    if (colonIdx != -1) {
        val name = param.substring(0, colonIdx).trim().substringAfterLast(' ')
        val rest = param.substring(colonIdx + 1).trim()
        val eqIdx = findTopLevelEquals(rest)

        if (eqIdx != -1) {
            val defaultExpr = rest.substring(eqIdx + 1).trim().removeSuffix(",").trim()

            if (defaultExpr.isNotEmpty()) {
                result = name to defaultExpr
            }
        }
    }

    return result
}

private fun findMatchingParen(
    source: String,
    openIdx: Int,
): Int {
    var depth = 1
    for (i in (openIdx + 1) until source.length) {
        when (source[i]) {
            '(' -> depth++
            ')' -> {
                depth--

                if (depth == 0) return i
            }
        }
    }

    return -1
}

private fun findTopLevelEquals(text: String): Int {
    var depthAngle = 0
    var depthParen = 0
    var depthBrace = 0

    for (i in text.indices) {
        when (text[i]) {
            '<' -> depthAngle++
            '>' -> depthAngle--
            '(' -> depthParen++
            ')' -> depthParen--
            '{' -> depthBrace++
            '}' -> depthBrace--
            '=' -> if (depthAngle == 0 && depthParen == 0 && depthBrace == 0) return i
        }
    }

    return -1
}

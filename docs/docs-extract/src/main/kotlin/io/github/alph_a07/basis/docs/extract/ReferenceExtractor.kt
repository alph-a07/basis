package io.github.alph_a07.basis.docs.extract

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * Builds and verifies the SSoT reference index (`references.json`) across all generated docs JSONs.
 *
 * Ensures every cross-symbol KDoc reference (`[Symbol]`, `[Label][Target]`), API parameter or field
 * type, and symbol default expression resolves to either a Basis documentation route or an official
 * external web documentation URL.
 */
public object ReferenceExtractor {

    /**
     * Generates a validated [ReferencesDocument] from the docs JSON files present in [docsDir].
     *
     * @param docsDir Directory containing generated `components.json`, `modifiers.json`,
     *   `intent.json`, `patch-vocabulary.json`, `tokens.json`, and `samples.json`.
     * @param commit Source repository commit SHA stamped on the output document.
     * @throws IllegalStateException When any required document is missing or any cross-symbol
     *   reference lacks a valid link target.
     */
    public fun extractFromDirectory(
        docsDir: File,
        commit: String,
    ): ReferencesDocument {
        val loaded =
            REQUIRED_DOCUMENTS.associateWith { fileName ->
                val file = File(docsDir, fileName)
                check(file.exists()) { "Cannot build references.json: missing ${file.absolutePath}" }

                jsonCodec.parseToJsonElement(file.readText()).jsonObject
            }

        val componentsDoc =
            jsonCodec.decodeFromJsonElement(
                ComponentsDocument.serializer(),
                loaded.getValue("components.json"),
            )
        val modifiersDoc =
            jsonCodec.decodeFromJsonElement(
                ModifiersDocument.serializer(),
                loaded.getValue("modifiers.json"),
            )

        return extract(
            components = componentsDoc.components,
            modifiers = modifiersDoc.modifiers,
            documents = loaded,
            commit = commit,
        )
    }

    /**
     * Builds a [ReferencesDocument] from extracted component/modifier entries and raw JSON documents,
     * validating full reference coverage across [documents].
     *
     * @throws IllegalStateException When any cross-symbol reference in [documents] has no valid `href`.
     */
    public fun extract(
        components: List<ComponentDocEntry>,
        modifiers: List<ComponentDocEntry>,
        documents: Map<String, JsonObject>,
        commit: String,
    ): ReferencesDocument {
        val catalog = LinkedHashMap<String, ReferenceEntryDoc>()
        ReferenceCatalog.externalEntries.forEach { catalog[it.symbol] = it }
        ReferenceCatalog.internalEntries.forEach { catalog[it.symbol] = it }
        registerDynamicEntries(components, modifiers, catalog)

        val unmapped = findMissingReferences(documents, catalog)
        check(unmapped.isEmpty()) {
            "Unlinked symbol references found in generated docs:\n" +
                unmapped.joinToString("\n") { "  - $it" }
        }

        val entries = catalog.values.sortedBy { it.symbol }

        return ReferencesDocument(
            source = SourceCommit(commit = commit),
            references = entries,
        )
    }

    /**
     * Scans [documents] for cross-symbol KDoc links, API parameter/field types, and symbol defaults
     * missing from [catalog].
     */
    public fun findMissingReferences(
        documents: Map<String, JsonObject>,
        catalog: Map<String, ReferenceEntryDoc>,
    ): List<String> {
        val missing = LinkedHashSet<String>()

        documents.forEach { (docName, root) -> scanElement(docName, root, catalog, missing) }

        return missing.toList()
    }

    private fun registerDynamicEntries(
        components: List<ComponentDocEntry>,
        modifiers: List<ComponentDocEntry>,
        catalog: MutableMap<String, ReferenceEntryDoc>,
    ) {
        components.forEach { component ->
            val overviewHref = "/docs/components/${component.id}"
            catalog[component.name] =
                ReferenceEntryDoc(
                    symbol = component.name,
                    kind = ReferenceKind.Internal,
                    href = overviewHref,
                    title = "${component.name} component",
                )

            registerComponentDefaults(component, "$overviewHref/api", catalog)
        }

        modifiers.forEach { modifier ->
            val href = "/docs/modifiers/${modifier.id}"
            catalog[modifier.name] =
                ReferenceEntryDoc(
                    symbol = modifier.name,
                    kind = ReferenceKind.Internal,
                    href = href,
                    title = "${modifier.name} modifier",
                )

            catalog["Modifier.${modifier.name}"] =
                ReferenceEntryDoc(
                    symbol = "Modifier.${modifier.name}",
                    kind = ReferenceKind.Internal,
                    href = href,
                    title = "Modifier.${modifier.name}",
                )
        }
    }

    private fun registerComponentDefaults(
        component: ComponentDocEntry,
        apiHref: String,
        catalog: MutableMap<String, ReferenceEntryDoc>,
    ) {
        val defaultsPrefix = "${component.name}Defaults"
        // Registered unconditionally: prefix resolution covers qualified member references
        // (e.g. BasisSurfaceDefaults.shape) even when no parameter default uses them.
        catalog[defaultsPrefix] =
            ReferenceEntryDoc(defaultsPrefix, ReferenceKind.Internal, apiHref, defaultsPrefix)

        val defaultExpressions =
            component.api.signatures.flatMap { signature ->
                signature.parameters.mapNotNull { it.defaultValue }
            }

        defaultExpressions.forEach { defaultExpr ->
            val callMatch = DEFAULT_MEMBER_REGEX.find(defaultExpr)

            if (callMatch != null && callMatch.groupValues[1] == defaultsPrefix) {
                val qualifiedMember = "$defaultsPrefix.${callMatch.groupValues[2]}"

                catalog[qualifiedMember] =
                    ReferenceEntryDoc(qualifiedMember, ReferenceKind.Internal, apiHref, qualifiedMember)
            }
        }
    }

    private fun scanElement(
        path: String,
        element: JsonElement,
        catalog: Map<String, ReferenceEntryDoc>,
        missing: MutableSet<String>,
    ) {
        when (element) {
            is JsonObject ->
                element.forEach { (key, value) ->
                    when (key) {
                        DIAGRAM_KEY -> Unit
                        in PROSE_KEYS if value is JsonPrimitive && value.isString ->
                            checkKdocText("$path.$key", value.content, catalog, missing)

                        in PARAMETERS_AND_FIELDS_KEYS if value is JsonArray ->
                            value.forEachIndexed { index, item ->
                                if (item is JsonObject) {
                                    val itemName = (item["name"] as? JsonPrimitive)?.content ?: index.toString()

                                    checkApiMember("$path.$key.$itemName", item, catalog, missing)
                                }
                            }

                        else -> scanElement("$path.$key", value, catalog, missing)
                    }
                }

            is JsonArray ->
                element.forEachIndexed { index, item ->
                    scanElement("$path[$index]", item, catalog, missing)
                }

            else -> Unit
        }
    }

    private fun checkApiMember(
        path: String,
        member: JsonObject,
        catalog: Map<String, ReferenceEntryDoc>,
        missing: MutableSet<String>,
    ) {
        val typeText = (member["type"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (typeText != null) {
            checkTokens("$path.type", "type token", typeText, catalog, missing)
        }

        val defaultText = (member["defaultValue"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (defaultText != null) {
            checkTokens("$path.defaultValue", "default symbol", defaultText, catalog, missing)
        }

        val remaining = JsonObject(member.filterKeys { it !in API_SCANNED_KEYS })

        scanElement(path, remaining, catalog, missing)
    }

    private fun checkKdocText(
        location: String,
        text: String,
        catalog: Map<String, ReferenceEntryDoc>,
        missing: MutableSet<String>,
    ) {
        val withoutMarkdownLinks = MARKDOWN_LINK_REGEX.replace(text, " ")

        KDOC_BRACKET_REF_REGEX.findAll(withoutMarkdownLinks).forEach { match ->
            val rawTarget = match.groupValues[2].ifBlank { match.groupValues[1] }.trim()
            val normalized = rawTarget.removeSuffix("?").removeSuffix("()")
            val isCrossSymbol =
                normalized.isNotEmpty() &&
                    (normalized[0].isUpperCase() || '.' in normalized || normalized.startsWith("basis"))

            if (isCrossSymbol && !resolves(rawTarget, catalog)) {
                missing += "$location: KDoc ref [$rawTarget]"
            }
        }
    }

    private fun checkTokens(
        location: String,
        label: String,
        expression: String,
        catalog: Map<String, ReferenceEntryDoc>,
        missing: MutableSet<String>,
    ) {
        TYPE_OR_SYMBOL_TOKEN_REGEX.findAll(expression).forEach { match ->
            val token = match.value

            if (!resolves(token, catalog)) {
                missing += "$location: $label '$token' in '$expression'"
            }
        }
    }

    private fun resolves(
        symbol: String,
        catalog: Map<String, ReferenceEntryDoc>,
    ): Boolean {
        val clean = symbol.removeSuffix("?").removeSuffix("()")
        val direct = catalog[symbol] ?: catalog[clean]
        val directValid =
            direct != null &&
                when (direct.kind) {
                    ReferenceKind.Internal -> direct.href.startsWith("/docs/")
                    ReferenceKind.External -> direct.href.startsWith("https://")
                }
        val dotIndex = clean.indexOf('.')
        val prefix = if (dotIndex > 0) clean.substring(0, dotIndex) else ""
        val prefixEntry = if (prefix.isNotEmpty() && prefix != "Modifier") catalog[prefix] else null
        val prefixValid =
            prefixEntry != null &&
                when (prefixEntry.kind) {
                    ReferenceKind.Internal -> prefixEntry.href.startsWith("/docs/")
                    ReferenceKind.External -> prefixEntry.href.startsWith("https://")
                }

        return directValid || prefixValid
    }

    private const val DIAGRAM_KEY = "diagram"

    private val REQUIRED_DOCUMENTS =
        listOf(
            "components.json",
            "modifiers.json",
            "intent.json",
            "patch-vocabulary.json",
            "tokens.json",
            "samples.json",
        )

    private val PROSE_KEYS = setOf("description", "summary", "rationale", "note", "deprecationMessage")
    private val PARAMETERS_AND_FIELDS_KEYS = setOf("parameters", "fields")
    private val API_SCANNED_KEYS = setOf("type", "defaultValue")

    private val MARKDOWN_LINK_REGEX = Regex("""\[[^\[\]]+]\([^)]+\)""")
    private val KDOC_BRACKET_REF_REGEX = Regex("""\[([A-Za-z0-9_.]+\??)](?:\[([A-Za-z0-9_.]+\??)])?""")
    private val TYPE_OR_SYMBOL_TOKEN_REGEX = Regex("""\b[A-Z][A-Za-z0-9_]*(?:\.[A-Za-z0-9_]+)*\b""")
    private val DEFAULT_MEMBER_REGEX = Regex("""([A-Z][A-Za-z0-9_]*Defaults)\.([A-Za-z0-9_]+)""")

    private val jsonCodec = Json { ignoreUnknownKeys = true }
}

package io.github.alph_a07.basis.ksp.docs

import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import com.google.devtools.ksp.symbol.KSType
import io.github.alph_a07.basis.ksp.family.FamilyConfig
import io.github.alph_a07.basis.ksp.family.TokenValueTypes
import io.github.alph_a07.basis.ksp.family.pathFor

/**
 * KSP symbol and KDoc walkers supporting [DocsMetadataProcessor].
 */
internal object DocsMetadataWalker {

    fun collectReachableTypes(
        roots: List<KSClassDeclaration>,
    ): Pair<List<KSClassDeclaration>, List<KSClassDeclaration>> {
        val visited = linkedSetOf<String>()
        val classes = mutableListOf<KSClassDeclaration>()
        val enums = mutableListOf<KSClassDeclaration>()
        val queue = ArrayDeque(roots)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val fqn = current.qualifiedName?.asString()
            if (fqn != null && fqn.startsWith(THEME_PACKAGE) && visited.add(fqn)) {
                when (current.classKind) {
                    ClassKind.ENUM_CLASS -> enums += current
                    ClassKind.CLASS, ClassKind.INTERFACE -> {
                        classes += current
                        enqueueReferencedTypes(current, queue)
                    }
                    else -> Unit
                }
            }
        }

        return classes to enums
    }

    fun collectTokenLeaves(
        receiver: KSClassDeclaration,
        config: FamilyConfig,
    ): List<TokenLeafDoc> {
        val leaves = mutableListOf<TokenLeafDoc>()

        fun descend(
            type: KSClassDeclaration,
            segments: List<String>,
        ) {
            val propDocs = type.docString.propertyTags()
            val classSince = type.sinceTag()
            val classDeprecated = type.deprecatedTag()
            val constructor = type.primaryConstructor ?: return

            for (parameter in constructor.parameters) {
                val name = parameter.name?.asString()
                if (name != null && name !in config.excludes) {
                    val property =
                        type.declarations.filterIsInstance<KSPropertyDeclaration>().firstOrNull {
                            it.simpleName.asString() == name
                        }
                    val resolved = parameter.type.resolve()
                    val declaration = resolved.declaration as? KSClassDeclaration
                    val fqn = declaration?.qualifiedName?.asString()

                    if (fqn != null && fqn in TokenValueTypes.nouns) {
                        val rawSummary = property?.docString ?: propDocs[name].orEmpty()
                        val since = property?.sinceTag().orEmpty().ifEmpty { classSince }
                        val deprecated = property?.deprecatedTag().orEmpty().ifEmpty { classDeprecated }

                        leaves +=
                            TokenLeafDoc(
                                path = pathFor(config.prefix, segments + name),
                                summary = rawSummary.firstSentence(),
                                since = since,
                                deprecated = deprecated,
                            )
                    } else if (declaration != null && declaration.primaryConstructor != null) {
                        descend(declaration, segments + name)
                    }
                }
            }
        }

        descend(receiver, emptyList())

        return leaves
    }

    private fun enqueueReferencedTypes(
        declaration: KSClassDeclaration,
        queue: ArrayDeque<KSClassDeclaration>,
    ) {
        declaration.getSealedSubclasses().forEach(queue::add)

        declaration.primaryConstructor?.parameters?.forEach { param ->
            enqueueType(param.type.resolve(), queue)
        }
        declaration.declarations.filterIsInstance<KSPropertyDeclaration>().forEach { prop ->
            enqueueType(prop.type.resolve(), queue)
        }
    }

    private fun enqueueType(
        type: KSType,
        queue: ArrayDeque<KSClassDeclaration>,
    ) {
        val decl = type.declaration as? KSClassDeclaration
        if (decl != null) queue.add(decl)

        for (arg in type.arguments) {
            arg.type?.resolve()?.let { enqueueType(it, queue) }
        }
    }
}

internal fun String?.firstSentence(): String {
    val clean =
        this
            ?.lines()
            ?.map { it.trim().removePrefix("*").trim() }
            ?.takeWhile { !it.startsWith("@") }
            ?.filter { it.isNotEmpty() }
            ?.joinToString(" ")
            ?.trim()
            .orEmpty()

    if (clean.isEmpty()) return ""

    return extractFirstSentence(clean)
}

private fun extractFirstSentence(clean: String): String {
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

internal fun String?.propertyTags(): Map<String, String> {
    if (this.isNullOrBlank()) return emptyMap()

    return buildMap {
        PROPERTY_TAG_REGEX.findAll(this@propertyTags).forEach { match ->
            val name = match.groupValues[1]
            val text =
                match.groupValues[2]
                    .lines()
                    .joinToString(" ") { it.trim().removePrefix("*").trim() }
                    .trim()
            put(name, text)
        }
    }
}

internal fun KSDeclaration.sinceTag(): String =
    docString?.let { tagValue(it, SINCE_TAG_REGEX) }.orEmpty()

internal fun KSAnnotated.deprecatedTag(): String {
    val annotation =
        annotations.firstOrNull {
            it.annotationType.resolve().declaration.qualifiedName?.asString() == "kotlin.Deprecated"
        }
    val message = annotation?.arguments?.firstOrNull { it.name?.asString() == "message" }?.value as? String
    if (!message.isNullOrBlank()) return message

    val kdoc = (this as? KSDeclaration)?.docString
    return kdoc?.let { tagValue(it, DEPRECATED_TAG_REGEX) }.orEmpty()
}

internal fun String.towardLabel(prefix: String): String {
    val match = Regex("$prefix\\s+([^.\\n]+)").find(this) ?: return ""
    val raw = match.groupValues[1].trim()

    return raw.replaceFirstChar { it.uppercase() }
}

private fun tagValue(
    doc: String,
    regex: Regex,
): String =
    regex
        .find(doc)
        ?.groupValues
        ?.getOrNull(1)
        ?.lines()
        ?.joinToString(" ") { it.trim().removePrefix("*").trim() }
        ?.trim()
        .orEmpty()

private const val THEME_PACKAGE = "io.github.alph_a07.basis.theme."

private val PROPERTY_TAG_REGEX =
    Regex("""@property\s+(\w+)\s+([\s\S]*?)(?=@(?:property|param|return|throws|since|deprecated)|\*/|$)""")

private val SINCE_TAG_REGEX =
    Regex("""@since\s+([\s\S]*?)(?=@(?:property|param|return|throws|since|deprecated)|\*/|$)""")

private val DEPRECATED_TAG_REGEX =
    Regex("""@deprecated\s+([\s\S]*?)(?=@(?:property|param|return|throws|since|deprecated)|\*/|$)""")

package io.github.alph_a07.basis.ksp.docs

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import io.github.alph_a07.basis.ksp.family.FamilyConfig
import io.github.alph_a07.basis.ksp.family.TokenFamilyWalker
import io.github.alph_a07.basis.ksp.family.WalkFailure

/**
 * Emits the machine-readable docs metadata for `basis-theme`: intent classes, enum vocabularies,
 * patch fields, and token path ladders.
 *
 * `docs-extract` consumes this file instead of hardcoding counts and field lists, so a new intent
 * axis or enum entry reaches the docs without a second edit.
 */
internal class DocsMetadataProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) : SymbolProcessor {

    private val processed = mutableSetOf<String>()

    override fun process(resolver: Resolver): List<KSAnnotated> {
        if (!processed.add(OUTPUT_FILE)) return emptyList()

        val roots = ROOT_CLASSES.mapNotNull { resolver.classDeclaration(it) }
        val (classDecls, enumDecls) = DocsMetadataWalker.collectReachableTypes(roots)

        val sealedInterfaces =
            classDecls.filter { it.classKind == ClassKind.INTERFACE && it.getSealedSubclasses().any() }

        val model =
            DocsMetadataModel(
                classes = classDecls.map(::classDoc),
                enums = enumDecls.map(::enumDoc) + sealedInterfaces.map(::sealedEnumDoc),
                patches = patches(resolver),
                tokenPaths = tokenPaths(resolver),
            )

        codeGenerator
            .createNewFile(Dependencies(aggregating = false), OUTPUT_PACKAGE, OUTPUT_FILE, "json")
            .bufferedWriter()
            .use { it.write(DocsMetadataEmitter.emit(model)) }

        return emptyList()
    }

    private fun classDoc(declaration: KSClassDeclaration): ClassDoc {
        val propTags = declaration.docString.propertyTags()
        val ctorParams =
            declaration.primaryConstructor?.parameters?.associateBy { it.name?.asString().orEmpty() }.orEmpty()
        val properties =
            declaration.declarations.filterIsInstance<KSPropertyDeclaration>().map { property ->
                val name = property.simpleName.asString()
                val resolvedType = property.type.resolve()
                val decl = resolvedType.declaration
                val rawDoc = property.docString ?: propTags[name]

                PropertyDoc(
                    name = name,
                    type = cleanTypeName(resolvedType),
                    qualifiedType = decl.qualifiedName?.asString().orEmpty(),
                    nullable = resolvedType.isMarkedNullable,
                    hasDefault = ctorParams[name]?.hasDefault ?: false,
                    summary = rawDoc.firstSentence(),
                    since = property.sinceTag(),
                    deprecated = property.deprecatedTag(),
                )
            }.toList()

        return ClassDoc(
            name = declaration.simpleName.asString(),
            summary = declaration.docString.firstSentence(),
            since = declaration.sinceTag(),
            deprecated = declaration.deprecatedTag(),
            properties = properties,
        )
    }

    private fun enumDoc(declaration: KSClassDeclaration): EnumDoc {
        val entries =
            declaration.declarations
                .filterIsInstance<KSClassDeclaration>()
                .filter { it.classKind == ClassKind.ENUM_ENTRY }
                .map { entry ->
                    EntryDoc(
                        id = entry.simpleName.asString(),
                        summary = entry.docString.firstSentence(),
                        since = entry.sinceTag(),
                        deprecated = entry.deprecatedTag(),
                    )
                }
                .toList()

        return EnumDoc(
            name = declaration.simpleName.asString(),
            summary = declaration.docString.firstSentence(),
            since = declaration.sinceTag(),
            deprecated = declaration.deprecatedTag(),
            entries = entries,
        )
    }

    private fun sealedEnumDoc(declaration: KSClassDeclaration): EnumDoc {
        val entries =
            declaration
                .getSealedSubclasses()
                .map { entry ->
                    EntryDoc(
                        id = entry.simpleName.asString(),
                        summary = entry.docString.firstSentence(),
                        since = entry.sinceTag(),
                        deprecated = entry.deprecatedTag(),
                    )
                }
                .toList()

        return EnumDoc(
            name = declaration.simpleName.asString(),
            summary = declaration.docString.firstSentence(),
            since = declaration.sinceTag(),
            deprecated = declaration.deprecatedTag(),
            entries = entries,
        )
    }

    private fun patches(resolver: Resolver): PatchDoc =
        PatchDoc(
            fields = universalPatchFields(resolver.classDeclaration(COMPONENT_STYLE_PATCH)),
            extraFamilies = extraPatchFamilies(resolver.classDeclaration(EXTRA_PATCH)),
        )

    private fun universalPatchFields(universal: KSClassDeclaration?): List<PatchFieldDoc> {
        val universalTags = universal?.docString.propertyTags()

        return universal
            ?.declarations
            ?.filterIsInstance<KSPropertyDeclaration>()
            ?.map { prop ->
                val name = prop.simpleName.asString()
                val resolved = prop.type.resolve()
                val decl = resolved.declaration as? KSClassDeclaration
                val typeName = cleanTypeName(resolved)
                val sealedSubclasses: List<String> =
                    if (decl != null && decl.classKind == ClassKind.INTERFACE) {
                        decl.getSealedSubclasses().map { it.simpleName.asString() }.toList()
                    } else {
                        emptyList()
                    }
                val kind =
                    when {
                        decl?.classKind == ClassKind.ENUM_CLASS && !typeName.endsWith("TokenPath") -> "enum"
                        sealedSubclasses.isNotEmpty() -> "sealed"
                        else -> "tokenPath"
                    }
                val doc = prop.docString ?: universalTags[name]

                PatchFieldDoc(
                    name = name,
                    kind = kind,
                    typeName = typeName,
                    summary = doc.firstSentence(),
                    since = prop.sinceTag(),
                    deprecated = prop.deprecatedTag(),
                    values = sealedSubclasses,
                )
            }
            ?.toList()
            .orEmpty()
    }

    private fun extraPatchFamilies(extra: KSClassDeclaration?): List<ExtraFamilyDoc> =
        extra
            ?.getSealedSubclasses()
            ?.map { familyDecl ->
                val familyTags = familyDecl.docString.propertyTags()
                val fields =
                    familyDecl.declarations.filterIsInstance<KSPropertyDeclaration>().map { prop ->
                        val propName = prop.simpleName.asString()
                        val doc = prop.docString ?: familyTags[propName]

                        PatchFieldDoc(
                            name = propName,
                            kind = "tokenPath",
                            typeName = cleanTypeName(prop.type.resolve()),
                            summary = doc.firstSentence(),
                            since = prop.sinceTag(),
                            deprecated = prop.deprecatedTag(),
                        )
                    }.toList()

                ExtraFamilyDoc(
                    family = familyDecl.simpleName.asString(),
                    summary = familyDecl.docString.firstSentence(),
                    since = familyDecl.sinceTag(),
                    deprecated = familyDecl.deprecatedTag(),
                    fields = fields,
                )
            }
            ?.toList()
            .orEmpty()

    private fun tokenPaths(resolver: Resolver): List<TokenPathDoc> {
        val tokenPaths = mutableListOf<TokenPathDoc>()
        val seen = mutableSetOf<String>()

        for (symbol in resolver.getSymbolsWithAnnotation(FAMILY_ANNOTATION)) {
            collectTokenPath(symbol, seen)?.let(tokenPaths::add)
        }

        return tokenPaths
    }

    private fun collectTokenPath(
        symbol: KSAnnotated,
        seen: MutableSet<String>,
    ): TokenPathDoc? {
        val annotation = symbol.familyAnnotation() ?: return null
        val receiver =
            when (symbol) {
                is KSClassDeclaration -> symbol
                is KSPropertyDeclaration -> symbol.type.resolve().declaration as? KSClassDeclaration
                else -> null
            } ?: return null

        return try {
            val config = annotation.toConfig()
            val key = "${receiver.qualifiedName?.asString()}#${config.prefix}"
            if (!seen.add(key)) return null

            val result = TokenFamilyWalker.walk(receiver, config)
            val leaves = DocsMetadataWalker.collectTokenLeaves(receiver, config)

            TokenPathDoc(
                enumName = result.model.enumName,
                prefix = result.model.prefix,
                since = receiver.sinceTag(),
                deprecated = receiver.deprecatedTag(),
                paths = result.model.members.map { it.path },
                tokens = leaves,
            )
        } catch (failure: WalkFailure) {
            logger.error(
                "Skipping token path metadata for ${receiver.qualifiedName}: ${failure.reason}",
                symbol,
            )
            null
        }
    }

    private fun Resolver.classDeclaration(qualifiedName: String): KSClassDeclaration? =
        getClassDeclarationByName(getKSNameFromString(qualifiedName))

    private companion object {
        const val OUTPUT_PACKAGE = "io.github.alph_a07.basis.theme.docs.generated"
        const val OUTPUT_FILE = "basis-theme-docs-metadata"

        const val COMPONENT_STYLE_PATCH =
            "io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch"
        const val EXTRA_PATCH = "io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentExtraPatch"

        const val FAMILY_ANNOTATION = "io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily"
        val ROOT_CLASSES =
            listOf(
                "io.github.alph_a07.basis.theme.intent.BasisIntent",
                COMPONENT_STYLE_PATCH,
                EXTRA_PATCH,
                "io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId",
            )
    }
}

private fun cleanTypeName(type: com.google.devtools.ksp.symbol.KSType): String =
    if (type.isError) {
        type.toString().removePrefix("<ERROR TYPE: ").substringBefore(">").removeSuffix("?").trim()
    } else {
        type.declaration.simpleName.asString()
    }

private fun KSAnnotated.familyAnnotation(): KSAnnotation? =
    annotations.firstOrNull { entry ->
        entry.annotationType.resolve().declaration.qualifiedName?.asString() == FAMILY_ANNOTATION
    }

private fun KSAnnotation.toConfig(): FamilyConfig {
    fun arg(name: String): Any? = arguments.firstOrNull { it.name?.asString() == name }?.value
    val prefix =
        arg("prefix") as? String
            ?: throw WalkFailure("@BasisTokenPathFamily requires a non-null 'prefix'.")
    val kind =
        arg("kind") as? String
            ?: throw WalkFailure("@BasisTokenPathFamily requires a non-null 'kind'.")

    return FamilyConfig(
        prefix = prefix,
        kind = kind,
        excludes = (arg("excludes") as? List<*>).orEmpty().filterIsInstance<String>(),
        paramName = (arg("paramName") as? String).orEmpty(),
        enumDocNote = (arg("enumDocNote") as? String).orEmpty(),
        resolveDocNote = (arg("resolveDocNote") as? String).orEmpty(),
    )
}

private const val FAMILY_ANNOTATION = "io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily"

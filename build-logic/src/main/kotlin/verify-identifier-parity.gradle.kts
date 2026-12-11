import groovy.json.JsonSlurper
import java.io.File

// Fails when ComponentId, StateId, or per-component variant enums drift from
// @BasisComponentDoc ids or the generated docs JSON under docs/docs-data/.
//
// Paths are captured as plain strings inside the task registration so the task action
// stays serializable for the configuration cache (no script-object references).
tasks.register("verifyIdentifierParity") {
    group = "verification"
    description =
        "Fails when ComponentId, StateId, or per-component variant enums drift from " +
        "@BasisComponentDoc ids or generated docs JSON."

    val mainSourcesPath = layout.projectDirectory.dir("src/main/kotlin").asFile.absolutePath
    val rootPath = rootProject.projectDir.absolutePath
    val overridesDir = "basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/controls/overrides"
    val componentIdPath = "$rootPath/$overridesDir/ComponentId.kt"
    val stateIdPath = "$rootPath/$overridesDir/StateId.kt"
    val intentJsonPath = "$rootPath/docs/docs-data/intent.json"
    val componentsJsonPath = "$rootPath/docs/docs-data/components.json"
    val patchVocabularyPath = "$rootPath/docs/docs-data/patch-vocabulary.json"

    inputs.files(
        fileTree(layout.projectDirectory.dir("src/main/kotlin")) { include("**/*.kt") },
        file(componentIdPath),
        file(stateIdPath),
        file(intentJsonPath),
        file(componentsJsonPath),
        file(patchVocabularyPath),
    )

    doLast {
        val mainSources = File(mainSourcesPath)
        val componentIdFile = File(componentIdPath)
        val stateIdFile = File(stateIdPath)

        fun enumEntries(file: File): Set<String> =
            file.readText()
                .substringAfter("enum class")
                .substringAfter("{")
                .substringBeforeLast("}")
                .lines()
                .map { it.trim() }
                .filterNot { it.startsWith("*") || it.startsWith("/*") }
                .filter { it.firstOrNull()?.isUpperCase() == true }
                .map { it.trimEnd(',').substringBefore(' ').substringBefore('(') }
                .toSet()

        fun normalize(id: String): String = id.replace("-", "").replace("_", "").lowercase()

        fun fail(message: String): Nothing = throw GradleException(message)

        // ComponentId entries <-> @BasisComponentDoc ids.
        val docIdPattern = Regex("""@BasisComponentDoc\(\s*id\s*=\s*"([^"]+)"""")
        val docIds = linkedSetOf<String>()
        val componentFiles = mutableListOf<File>()

        mainSources.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val found = docIdPattern.findAll(file.readText()).map { it.groupValues[1] }.toList()
                if (found.isNotEmpty()) {
                    componentFiles += file
                    docIds += found
                }
            }

        val declared = enumEntries(componentIdFile).map(::normalize).toSet()
        val documented = docIds.map(::normalize).toSet()
        val missingDocs = declared - documented
        val phantomDocs = documented - declared

        if (missingDocs.isNotEmpty() || phantomDocs.isNotEmpty()) {
            fail(
                "ComponentId parity violated: ids without @BasisComponentDoc = $missingDocs, " +
                    "@BasisComponentDoc ids without ComponentId = $phantomDocs. " +
                    "Add the ComponentId entry and component in the same change.",
            )
        }

        val slurper = JsonSlurper()

        // StateId entries <-> intent.json state choices.
        val intentJson = slurper.parse(File(intentJsonPath)) as Map<*, *>
        val intentStates =
            (((intentJson["control"] as Map<*, *>)["components"] as Map<*, *>)["states"] as List<*>)
                .map { (it as Map<*, *>)["id"].toString() }
                .toSet()
        val stateEntries = enumEntries(stateIdFile)

        if (intentStates != stateEntries) {
            fail(
                "StateId parity violated: StateId.kt = $stateEntries, intent.json states = $intentStates. " +
                    "Regenerate docs JSON (./gradlew :docs:docs-extract:generateDocsJson).",
            )
        }

        // Published per-component variants, states, and tokens from components.json.
        val componentsJson = slurper.parse(File(componentsJsonPath)) as Map<*, *>
        val published =
            (componentsJson["components"] as List<*>)
                .map { it as Map<*, *> }
                .associate { entry ->
                    val overview = entry["overview"] as Map<*, *>
                    entry["id"].toString() to
                        Triple(
                            (overview["variants"] as List<*>)
                                .map { (it as Map<*, *>)["id"].toString() }
                                .toSet(),
                            (overview["states"] as List<*>)
                                .map { (it as Map<*, *>)["id"].toString() }
                                .toSet(),
                            (overview["tokens"] as List<*>)
                                .map { (it as Map<*, *>)["path"].toString() }
                                .toSet(),
                        )
                }

        // Generated token paths from patch-vocabulary.json; accessor chains may continue past
        // the token leaf (`.toDp()`, `.copy(…)`), so candidates resolve to their longest
        // prefix that is a generated token path, mirroring docs extraction.
        val patchVocabulary = slurper.parse(File(patchVocabularyPath)) as Map<*, *>
        val validTokenPaths =
            (patchVocabulary["pathTypes"] as List<*>)
                .flatMap { (it as Map<*, *>)["ladder"] as List<*> }
                .map { it.toString() }
                .toSet()

        // Per-component variant enums <-> components.json variant lists.
        mainSources.walkTopDown()
            .filter { it.isFile && it.name.endsWith("Variant.kt") }
            .forEach { variantFile ->
                val prefix = variantFile.name.removeSuffix("Variant.kt")
                val componentFile = File(variantFile.parentFile, "Basis$prefix.kt")
                if (!componentFile.exists()) {
                    fail("Variant enum ${variantFile.name} has no sibling Basis$prefix.kt component.")
                }
                val docId =
                    docIdPattern.find(componentFile.readText())?.groupValues?.get(1)
                        ?: fail("Basis$prefix.kt carries no @BasisComponentDoc id.")
                val expected = enumEntries(variantFile).map { it.lowercase() }.toSet()
                val actual = published[docId]?.first

                if (actual != expected) {
                    fail(
                        "Variant parity violated for '$docId': $prefix entries = $expected, " +
                            "components.json variants = $actual. " +
                            "Regenerate docs JSON (./gradlew :docs:docs-extract:generateDocsJson).",
                    )
                }
            }

        // Declared states (@BasisComponentDoc) <-> components.json states, and
        // BasisTheme accessor token usage <-> components.json tokens.
        val accessorPattern =
            Regex("""BasisTheme\.(colors|typography|spacing|radius|depth|size|motion)((?:\.\w+)+)""")
        val blockComment = Regex("""/\*[\s\S]*?\*/""")

        componentFiles.forEach { file ->
            val content = file.readText()
            val docId =
                docIdPattern.find(content)?.groupValues?.get(1)
                    ?: fail("${file.name} carries no @BasisComponentDoc id.")
            val entry =
                published[docId]
                    ?: fail(
                        "Component '$docId' (${file.name}) is missing from components.json. " +
                            "Regenerate docs JSON (./gradlew :docs:docs-extract:generateDocsJson).",
                    )

            val statesArg = Regex("""states\s*=\s*\[([^\]]*)]""").find(content)?.groupValues?.get(1)
            val declaredStates =
                if (statesArg == null) {
                    emptySet()
                } else {
                    Regex("""StateId\.(\w+)""").findAll(statesArg)
                        .map { it.groupValues[1].lowercase() }
                        .toSet()
                }

            if (entry.second != declaredStates) {
                fail(
                    "State declaration parity violated for '$docId': annotation states = $declaredStates, " +
                        "components.json states = ${entry.second}. " +
                        "Regenerate docs JSON (./gradlew :docs:docs-extract:generateDocsJson).",
                )
            }

            val code = content.replace(blockComment, " ")
            val expectedTokens =
                accessorPattern.findAll(code).map { match ->
                    val accessorRoot = match.groupValues[1]
                    val prefix = if (accessorRoot == "colors") "color" else accessorRoot
                    var candidate = "$prefix.${match.groupValues[2].trimStart('.')}"

                    while (candidate.isNotEmpty() && candidate !in validTokenPaths) {
                        candidate = candidate.substringBeforeLast('.', missingDelimiterValue = "")
                    }
                    candidate
                }.filter { it.isNotEmpty() }.toSortedSet()

            if (entry.third != expectedTokens) {
                fail(
                    "Token usage parity violated for '$docId': code references = $expectedTokens, " +
                        "components.json tokens = ${entry.third}. " +
                        "Regenerate docs JSON (./gradlew :docs:docs-extract:generateDocsJson).",
                )
            }
        }
    }
}

tasks.matching { it.name == "lint" || it.name == "check" }.configureEach {
    dependsOn("verifyIdentifierParity")
}

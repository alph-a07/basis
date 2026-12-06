plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    id("detekt-conventions")
    id("ktlint-conventions")
}

kotlin {
    explicitApi()
}

dependencies {
    implementation(project(":basis-theme"))
    implementation(libs.kotlinx.serialization.json)

    testImplementation(kotlin("test"))
}

val docsJsonOutputDir = layout.buildDirectory.dir("generated/docs")
val docsSchemasOutputDir = layout.buildDirectory.dir("generated/schemas")

// Every generator reads the KSP docs metadata emitted by basis-theme.
tasks.withType<JavaExec>().configureEach {
    dependsOn(":basis-theme:kspCommonMainKotlinMetadata")
}

tasks.named("test") {
    dependsOn(":basis-theme:kspCommonMainKotlinMetadata")
}

fun docsIntentArgs(outputDir: File): List<String> =
    listOf(
        rootProject.file("basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent").absolutePath,
        File(outputDir, "intent.json").absolutePath,
    )

fun docsPatchArgs(outputDir: File): List<String> =
    listOf(
        rootProject.file(
            "basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme/intent/controls/overrides",
        ).absolutePath,
        File(outputDir, "patch-vocabulary.json").absolutePath,
    )

fun docsComponentsArgs(outputDir: File): List<String> =
    listOf(
        rootProject.file(
            "basis-components/src/main/kotlin/io/github/alph_a07/basis/components",
        ).absolutePath,
        File(outputDir, "components.json").absolutePath,
    )

val generateIntentJsonTask =
    tasks.register<JavaExec>("generateIntentJson") {
        group = "documentation"
        description = "Generates intent.json from basis-theme Kotlin sources and KDoc."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateIntentJsonKt")
        args(docsIntentArgs(rootProject.file("docs/docs-data")))
    }

val generatePatchVocabularyTask =
    tasks.register<JavaExec>("generatePatchVocabulary") {
        group = "documentation"
        description = "Generates patch-vocabulary.json from UniversalStylePatch, ComponentExtraPatch and token ladders."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GeneratePatchVocabularyKt")
        args(docsPatchArgs(rootProject.file("docs/docs-data")))
    }

val generateComponentsJsonTask =
    tasks.register<JavaExec>("generateComponentsJson") {
        group = "documentation"
        description = "Generates components.json from basis-components Kotlin sources, KDoc, and annotations."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateComponentsJsonKt")
        args(docsComponentsArgs(rootProject.file("docs/docs-data")))
    }

val generateTokensJsonTask =
    tasks.register<JavaExec>("generateTokensJson") {
        group = "documentation"
        description = "Generates tokens.json from the KSP token paths and the default resolution."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateTokensJsonKt")
        args(File(rootProject.file("docs/docs-data"), "tokens.json").absolutePath)
    }

val generateSamplesJsonTask =
    tasks.register<JavaExec>("generateSamplesJson") {
        group = "documentation"
        description = "Generates samples.json from demo-app regions and annotation snippets."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateSamplesJsonKt")
        args(
            rootProject.file(
                "demo-app/src/main/kotlin/io/github/alph_a07/basis/demo/snippets/DocSnippets.kt",
            ).absolutePath,
            rootProject.file("basis-components/src/main/kotlin/io/github/alph_a07/basis/components").absolutePath,
            rootProject.file("docs/docs-data/samples.json").absolutePath,
        )
    }

val generateSamplesJsonForVerificationTask =
    tasks.register<JavaExec>("generateSamplesJsonForVerification") {
        group = "verification"
        description = "Generates samples.json into the build directory for verification."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateSamplesJsonKt")
        args(
            rootProject.file(
                "demo-app/src/main/kotlin/io/github/alph_a07/basis/demo/snippets/DocSnippets.kt",
            ).absolutePath,
            rootProject.file("basis-components/src/main/kotlin/io/github/alph_a07/basis/components").absolutePath,
            File(docsJsonOutputDir.get().asFile, "samples.json").absolutePath,
        )
    }

val generateReferencesJsonTask =
    tasks.register<JavaExec>("generateReferencesJson") {
        group = "documentation"
        description = "Generates and verifies references.json across all generated docs JSONs."
        dependsOn(
            generateIntentJsonTask,
            generatePatchVocabularyTask,
            generateComponentsJsonTask,
            generateTokensJsonTask,
            generateSamplesJsonTask,
        )
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateReferencesJsonKt")
        args(
            rootProject.file("docs/docs-data").absolutePath,
            rootProject.projectDir.absolutePath,
        )
    }

val generateSchemasTask =
    tasks.register<JavaExec>("generateSchemas") {
        group = "documentation"
        description = "Generates the JSON Schemas for every docs document into docs/docs-model/schemas."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateSchemasKt")
        args(rootProject.file("docs/docs-model/schemas").absolutePath)
    }

val generateSchemasForVerificationTask =
    tasks.register<JavaExec>("generateSchemasForVerification") {
        group = "verification"
        description = "Generates the JSON Schemas into the build directory for verification."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateSchemasKt")
        args(docsSchemasOutputDir.get().asFile.absolutePath)
    }

val generateDocsJsonTask =
    tasks.register("generateDocsJson") {
        group = "documentation"
        description = "Generates all docs-model JSON documents into docs/docs-data."
        dependsOn(
            generateIntentJsonTask,
            generatePatchVocabularyTask,
            generateComponentsJsonTask,
            generateTokensJsonTask,
            generateSamplesJsonTask,
            generateReferencesJsonTask,
            generateSchemasTask,
        )
    }

val generateIntentJsonForVerificationTask =
    tasks.register<JavaExec>("generateIntentJsonForVerification") {
        group = "verification"
        description = "Generates intent.json into the build directory for verification."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateIntentJsonKt")
        args(docsIntentArgs(docsJsonOutputDir.get().asFile))
    }

val generatePatchVocabularyForVerificationTask =
    tasks.register<JavaExec>("generatePatchVocabularyForVerification") {
        group = "verification"
        description = "Generates patch-vocabulary.json into the build directory for verification."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GeneratePatchVocabularyKt")
        args(docsPatchArgs(docsJsonOutputDir.get().asFile))
    }

val generateComponentsJsonForVerificationTask =
    tasks.register<JavaExec>("generateComponentsJsonForVerification") {
        group = "verification"
        description = "Generates components.json into the build directory for verification."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateComponentsJsonKt")
        args(docsComponentsArgs(docsJsonOutputDir.get().asFile))
    }

val generateTokensJsonForVerificationTask =
    tasks.register<JavaExec>("generateTokensJsonForVerification") {
        group = "verification"
        description = "Generates tokens.json into the build directory for verification."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateTokensJsonKt")
        args(File(docsJsonOutputDir.get().asFile, "tokens.json").absolutePath)
    }

val generateReferencesJsonForVerificationTask =
    tasks.register<JavaExec>("generateReferencesJsonForVerification") {
        group = "verification"
        description = "Generates and verifies references.json into the build directory for verification."
        dependsOn(
            generateIntentJsonForVerificationTask,
            generatePatchVocabularyForVerificationTask,
            generateComponentsJsonForVerificationTask,
            generateTokensJsonForVerificationTask,
            generateSamplesJsonForVerificationTask,
        )
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateReferencesJsonKt")
        args(
            docsJsonOutputDir.get().asFile.absolutePath,
            rootProject.projectDir.absolutePath,
        )
    }

val verifyDocsJsonTask =
    tasks.register<JavaExec>("verifyDocsJson") {
        group = "verification"
        description = "Verifies generated docs JSON against the tracked copies, ignoring source.commit."
        dependsOn(
            generateIntentJsonForVerificationTask,
            generatePatchVocabularyForVerificationTask,
            generateComponentsJsonForVerificationTask,
            generateTokensJsonForVerificationTask,
            generateSamplesJsonForVerificationTask,
            generateReferencesJsonForVerificationTask,
            generateSchemasForVerificationTask,
        )
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.VerifyDocsJsonKt")
        args(
            docsJsonOutputDir.get().asFile.absolutePath,
            rootProject.file("docs/docs-data").absolutePath,
            docsSchemasOutputDir.get().asFile.absolutePath,
            rootProject.file("docs/docs-model/schemas").absolutePath,
        )
    }

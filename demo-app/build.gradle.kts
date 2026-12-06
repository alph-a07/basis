import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    id("detekt-conventions")
    id("ktlint-conventions")
}

val docsExtractClasspath: Configuration by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

android {
    namespace = "io.github.alph_a07.basis.demo"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.alph_a07.basis.demo"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = project(":basis-components").version.toString()
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
}

abstract class GenerateSampleWrappersTask : JavaExec() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val snippetsFile: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val componentsSourceDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    override fun exec() {
        val outputFile = outputDir.file("io/github/alph_a07/basis/demo/samples/GeneratedSamples.kt").get().asFile
        args(
            snippetsFile.get().asFile.absolutePath,
            componentsSourceDir.get().asFile.absolutePath,
            // Pass a non-existent path so wrappers always come from live Kotlin sources without reading tracked JSON.
            outputDir.file("unused-samples.json").get().asFile.absolutePath,
            outputFile.absolutePath,
        )
        super.exec()
    }
}

val generateSampleWrappersTask =
    tasks.register<GenerateSampleWrappersTask>("generateSampleWrappers") {
        group = "documentation"
        description = "Generates compilable Kotlin wrappers for all documented samples."
        classpath = docsExtractClasspath
        mainClass.set("io.github.alph_a07.basis.docs.extract.GenerateSampleWrappersKt")
        snippetsFile.set(
            layout.projectDirectory.file("src/main/kotlin/io/github/alph_a07/basis/demo/snippets/DocSnippets.kt"),
        )
        componentsSourceDir.set(
            rootProject.layout.projectDirectory.dir(
                "basis-components/src/main/kotlin/io/github/alph_a07/basis/components",
            ),
        )
        outputDir.set(layout.buildDirectory.dir("generated/samples/kotlin"))
    }

extensions.configure<ApplicationAndroidComponentsExtension> {
    onVariants { variant ->
        variant.sources.kotlin?.addGeneratedSourceDirectory(
            generateSampleWrappersTask,
            GenerateSampleWrappersTask::outputDir,
        )
    }
}

dependencies {
    docsExtractClasspath(project(":docs:docs-extract"))
    lintChecks(project(":basis-lint"))
    implementation(project(":basis-components"))
    implementation(project(":basis-theme"))
    implementation(libs.androidx.appcompat)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui.text.google.fonts)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    // Note: build-logic holds common Gradle config (detekt/ktlint conventions); basis-lint holds lint rules
}

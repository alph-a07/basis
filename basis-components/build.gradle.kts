import java.util.Properties

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
    id("detekt-conventions")
    id("ktlint-conventions")
    alias(libs.plugins.binary.compatibility.validator)
    alias(libs.plugins.android.bcv.bridge)
}

val basisVersion: String =
    run {
        val props = Properties()
        rootProject.file("gradle/version.properties").inputStream().use { props.load(it) }
        props.getProperty("basis.version") ?: "0.1.0"
    }

android {
    namespace = "io.github.alph_a07.basis.components"
    group = "io.github.alph_a07"

    version = basisVersion

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 24

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    explicitApi()
}

androidBcvBridge {
    variant.set("release")
}

dependencies {

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.text.google.fonts)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)

    lintChecks(project(":basis-lint"))
    implementation(project(":basis-theme"))

    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit)

    androidTestImplementation(libs.kotlin.test)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

val syncComponentScreenshotsTask =
    tasks.register<Exec>("syncComponentScreenshots") {
        group = "documentation"
        description =
            "Pulls rendered component screenshots and anatomy metadata from the connected device into docs assets."
        val androidComponents =
            project.extensions.getByType(
                com.android.build.api.variant.LibraryAndroidComponentsExtension::class.java,
            )
        val adbProvider = androidComponents.sdkComponents.adb
        val targetDir = rootProject.layout.projectDirectory.dir("docs/docs-site/public/assets/components")
        val componentProvider = providers.gradleProperty("component")

        isIgnoreExitValue = true

        doFirst {
            val baseDir = targetDir.asFile
            baseDir.mkdirs()
            val adbExec = adbProvider.get().asFile.absolutePath
            executable = adbExec

            val envSerial = System.getenv("ANDROID_SERIAL")
            val targetSerial =
                if (!envSerial.isNullOrBlank()) {
                    envSerial
                } else {
                    try {
                        val proc = ProcessBuilder(adbExec, "devices").start()
                        val text = proc.inputStream.bufferedReader().readText()
                        proc.waitFor()
                        text.lines()
                            .drop(1)
                            .map { it.trim() }
                            .firstOrNull { it.endsWith("device") && !it.startsWith("List of") }
                            ?.split("\\s+".toRegex())
                            ?.firstOrNull()
                    } catch (_: Exception) {
                        null
                    }
                }

            val prefixArgs = if (targetSerial != null) listOf("-s", targetSerial) else emptyList()
            val component = componentProvider.orNull
            if (component != null) {
                val compDir = baseDir.resolve(component)
                compDir.mkdirs()
                setArgs(prefixArgs + listOf("pull", "/sdcard/Download/screenshots/$component/.", compDir.absolutePath))
            } else {
                setArgs(prefixArgs + listOf("pull", "/sdcard/Download/screenshots/.", baseDir.absolutePath))
            }
        }
    }

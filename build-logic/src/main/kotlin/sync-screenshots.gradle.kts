import java.io.File
import java.util.Properties

// Pulls rendered component screenshots from a connected device into docs assets.
// The adb binary is resolved from the SDK directory (local.properties, ANDROID_HOME, or
// ANDROID_SDK_ROOT) so this consumer-module script needs no Android Gradle Plugin types.
// Values are captured as plain locals inside the task registration so the task stays
// serializable for the configuration cache.
tasks.register<Exec>("syncComponentScreenshots") {
    group = "documentation"
    description =
        "Pulls rendered component screenshots and anatomy metadata from the connected device into docs assets."

    val targetDirPath =
        rootProject.layout.projectDirectory.dir("docs/docs-fumadocs/public/assets/components").asFile.absolutePath
    val componentValue = providers.gradleProperty("component").orNull
    val sdkDirPath =
        sequenceOf(
            rootProject.file("local.properties").takeIf { it.exists() }?.let { file ->
                Properties().apply { file.inputStream().use { load(it) } }.getProperty("sdk.dir")
            },
            System.getenv("ANDROID_HOME"),
            System.getenv("ANDROID_SDK_ROOT"),
            File(System.getProperty("user.home"), "Library/Android/sdk").absolutePath,
            File(System.getProperty("user.home"), "Android/Sdk").absolutePath,
        ).firstOrNull { !it.isNullOrBlank() && File(it).isDirectory }

    isIgnoreExitValue = true

    doFirst {
        val baseDir = File(targetDirPath)
        baseDir.mkdirs()
        val adbExec = sdkDirPath?.let { File(it, "platform-tools/adb").absolutePath } ?: "adb"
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
        val component = componentValue
        if (component != null) {
            val compDir = baseDir.resolve(component)
            compDir.mkdirs()
            setArgs(prefixArgs + listOf("pull", "/sdcard/Download/screenshots/$component/.", compDir.absolutePath))
        } else {
            setArgs(prefixArgs + listOf("pull", "/sdcard/Download/screenshots/.", baseDir.absolutePath))
        }
    }
}

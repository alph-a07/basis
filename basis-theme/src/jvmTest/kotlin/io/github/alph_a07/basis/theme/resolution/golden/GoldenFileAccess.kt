package io.github.alph_a07.basis.theme.resolution.golden

import java.io.File

/**
 * JVM implementation of golden file access.
 */
internal actual fun goldenDir(): String = File(
    System.getProperty("user.dir"),
    "src/commonTest/resources/golden",
).absolutePath

internal actual fun readGolden(id: String): String? {
    val file = File(goldenDir(), "$id.json")
    return if (file.exists()) file.readText() else null
}

internal actual fun writeGolden(id: String, content: String) {
    val file = File(goldenDir(), "$id.json")
    file.parentFile?.mkdirs()
    file.writeText(content)
}

internal actual fun updateMode(): Boolean = System.getenv("UPDATE_GOLDEN") == "1"

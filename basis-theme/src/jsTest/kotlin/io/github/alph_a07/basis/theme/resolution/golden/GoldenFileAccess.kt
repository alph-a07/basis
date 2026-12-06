package io.github.alph_a07.basis.theme.resolution.golden

/**
 * JS (Node.js) implementation of golden file access.
 *
 * The golden directory resolves from `BASIS_GOLDEN_DIR` when set, otherwise by walking up from the
 * Node working directory for `src/commonTest/resources/golden`. A missing golden file outside update
 * mode is an error, so JS parity cannot silently degrade to a JSON well-formedness check.
 */
internal actual fun goldenDir(): String {
    val override = js("process.env.BASIS_GOLDEN_DIR") as String?
    if (override != null) {
        return (js("require('path')").resolve(override, GOLDEN_RESOURCE_PATH) as String)
    }

    val path = js("require('path')")
    val fs = js("require('fs')")
    val tried = mutableListOf<String>()
    var dir = js("process.cwd()") as String

    while (true) {
        for (suffix in GOLDEN_SUFFIXES) {
            val candidate = path.join(dir, suffix) as String
            tried += candidate
            if (fs.existsSync(candidate)) return candidate
        }

        val parent = path.dirname(dir) as String
        if (parent == dir) break
        dir = parent
    }

    error(
        "Could not locate the golden directory from ${js("process.cwd()")}. Tried:\n" +
            tried.joinToString("\n"),
    )
}

internal actual fun readGolden(id: String): String? {
    val file = (js("require('path')").join(goldenDir(), "$id.json") as String)
    val fs = js("require('fs')")
    if (!(fs.existsSync(file) as Boolean)) {
        if (updateMode()) return null
        error(
            "Golden file '$id.json' is missing from ${goldenDir()}. " +
                "Run UPDATE_GOLDEN=1 ./gradlew :basis-theme:updateGoldenSnapshots to create it.",
        )
    }
    return fs.readFileSync(file, "utf8") as String
}

internal actual fun writeGolden(id: String, content: String) {
    val path = js("require('path')")
    val fs = js("require('fs')")
    val file = path.join(goldenDir(), "$id.json") as String
    fs.mkdirSync(path.dirname(file) as String, "{ recursive: true }")
    fs.writeFileSync(file, content, "utf8")
}

internal actual fun updateMode(): Boolean = (js("process.env.UPDATE_GOLDEN") as String?) == "1"

private const val GOLDEN_RESOURCE_PATH = "src/commonTest/resources/golden"

private val GOLDEN_SUFFIXES = listOf(GOLDEN_RESOURCE_PATH, "basis-theme/$GOLDEN_RESOURCE_PATH")

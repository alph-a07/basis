package io.github.alph_a07.basis.theme.resolution.golden

/**
 * JS (Node.js) implementation of golden file access - stub for test execution.
 * Actual golden comparison runs on JVM where file I/O is straightforward.
 */
internal actual fun goldenDir(): String = "src/commonTest/resources/golden"

internal actual fun readGolden(id: String): String? = null

internal actual fun writeGolden(id: String, content: String) {
    // No-op on JS; golden files are managed on JVM
}

internal actual fun updateMode(): Boolean = false

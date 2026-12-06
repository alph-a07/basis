package io.github.alph_a07.basis.theme.resolution.golden

/**
 * Platform-specific golden file access for multiplatform tests.
 */
internal expect fun goldenDir(): String

internal expect fun readGolden(id: String): String?

internal expect fun writeGolden(id: String, content: String)

internal expect fun updateMode(): Boolean

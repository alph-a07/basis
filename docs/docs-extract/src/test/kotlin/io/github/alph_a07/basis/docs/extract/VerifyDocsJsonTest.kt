package io.github.alph_a07.basis.docs.extract

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class VerifyDocsJsonTest {

    @Test
    fun ignoresCommitDifferencesAndFailsOnContentDrift() {
        val tempDir = Files.createTempDirectory("verify-docs-json-test").toFile()

        try {
            val generated = File(tempDir, "generated").apply { mkdirs() }
            val tracked = File(tempDir, "tracked").apply { mkdirs() }
            val files =
                listOf(
                    "components.json",
                    "modifiers.json",
                    "intent.json",
                    "patch-vocabulary.json",
                    "tokens.json",
                    "samples.json",
                    "references.json",
                )

            files.forEach { name ->
                File(generated, name).writeText(
                    """{"source":{"commit":"aaa"},"sourceUrl":"https://x/blob/aaaaaaa/x.kt","value":1}""",
                )

                File(tracked, name).writeText(
                    """{"source":{"commit":"bbb"},"sourceUrl":"https://x/blob/bbbbbbb/x.kt","value":1}""",
                )
            }

            verifyDocsJson(generated, tracked)

            File(generated, "tokens.json").writeText(
                """{"source":{"commit":"aaa"},"sourceUrl":"https://x/blob/aaaaaaa/x.kt","value":2}""",
            )

            val error =
                assertFailsWith<IllegalStateException> {
                    verifyDocsJson(generated, tracked)
                }

            assertTrue(error.message.orEmpty().contains("tokens.json differs"))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}

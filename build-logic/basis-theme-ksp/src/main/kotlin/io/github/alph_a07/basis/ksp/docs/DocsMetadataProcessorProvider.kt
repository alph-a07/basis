package io.github.alph_a07.basis.ksp.docs

import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider

/** Provides [DocsMetadataProcessor] to the KSP runtime. */
internal class DocsMetadataProcessorProvider : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        DocsMetadataProcessor(environment.codeGenerator, environment.logger)
}

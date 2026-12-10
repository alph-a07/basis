package io.github.alph_a07.basis.components.theme.locals

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.alph_a07.basis.components.theme.BasisDiagnostics

/**
 * Composition local holding the [BasisDiagnostics] for the current subtree.
 *
 * The default value is `null` outside a `BasisTheme` block; diagnostic consumers read this
 * local explicitly rather than through the render ambient.
 */
public val LocalBasisDiagnostics: ProvidableCompositionLocal<BasisDiagnostics?> =
    staticCompositionLocalOf { null }

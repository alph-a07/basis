package io.github.alph_a07.basis.components.theme.locals

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Composition local providing the effective backdrop color behind the current subtree.
 *
 * Surfaces provide this local with their own effective fill (composited over the parent
 * backdrop for see-through finishes), so nested translucent surfaces and their content can
 * adapt to the actual background stack instead of a nominal theme surface.
 */
public val LocalBasisBackdropColor: ProvidableCompositionLocal<Color> =
    compositionLocalOf { Color.Unspecified }

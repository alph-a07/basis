package io.github.alph_a07.basis.components.modifiers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage

/**
 * Shared state linking a captured background layer to overlaid [DesignLanguage.Glass] surfaces.
 *
 * Create an instance with [rememberBasisBackdropState], attach [Modifier.basisBackdrop] to the
 * background composable, and provide it to overlaid content through [LocalBasisBackdrop].
 */
@Stable
public class BasisBackdropState internal constructor() {
    internal var graphicsLayer: GraphicsLayer? = null
    internal var coordinates: LayoutCoordinates? = null
}

/**
 * Remembers a [BasisBackdropState] across compositions.
 *
 * @return A stable [BasisBackdropState] for capturing and sharing a background layer.
 */
@Composable
public fun rememberBasisBackdropState(): BasisBackdropState = remember { BasisBackdropState() }

/**
 * Ambient [BasisBackdropState] read by overlaid [DesignLanguage.Glass] surfaces to sample and
 * blur live background content on supported platforms.
 */
public val LocalBasisBackdrop: ProvidableCompositionLocal<BasisBackdropState?> =
    compositionLocalOf { null }

package io.github.alph_a07.basis.components.theme.conversion

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec

/**
 * Extracts the elevation from this [DepthSpec] as a Compose [Dp].
 *
 * @return Elevation in [Dp].
 */
public fun DepthSpec.toElevationDp(): Dp = elevation.toDp()

/**
 * Extracts the primary shadow layer blur from this [DepthSpec] as a Compose [Dp].
 *
 * @return First layer blur in [Dp], or zero when the spec has no layers.
 */
public fun DepthSpec.toShadowBlurDp(): Dp = layers.firstOrNull()?.blur?.toDp() ?: 0.dp

/**
 * Extracts the primary shadow layer vertical offset from this [DepthSpec] as a Compose [Dp].
 *
 * @return First layer vertical offset in [Dp], or zero when the spec has no layers.
 */
public fun DepthSpec.toShadowYOffsetDp(): Dp = layers.firstOrNull()?.offsetY?.toDp() ?: 0.dp

/**
 * Computes the shadow [Color] from the primary shadow layer.
 *
 * @return Layer color with its alpha modulated by the layer alpha, or transparent when the
 * spec has no layers.
 */
public fun DepthSpec.toShadowColor(): Color {
    val layer = layers.firstOrNull() ?: return Color.Transparent

    return layer.color.toColor().copy(alpha = layer.alpha * layer.color.a)
}

package io.github.alph_a07.basis.components.surface

import android.graphics.Matrix
import android.graphics.Paint
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alph_a07.basis.components.theme.conversion.toColor
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import io.github.alph_a07.basis.theme.tokens.scalars.ShadowLayer

/** Draws shadow layers matching [params] and polarity into this [DrawScope]. */
internal fun DrawScope.drawShadows(
    params: BasisSurfaceNodeParams,
    plan: ShadowPlan,
    paint: Paint,
) {
    if (params.language is DesignLanguage.Flat) {
        return
    }

    if (params.isDark && params.language !is DesignLanguage.Neo) {
        return
    }

    val layers = params.depth?.layers.orEmpty()

    if (params.language is DesignLanguage.Neo) {
        val shadowColor = resolveNeoShadowColor(params.isDark, layers)

        drawPath(plan.neoPath, shadowColor, style = Fill)

        return
    }

    layers.forEachIndexed { index, layer ->
        val shadowPath = plan.paths[index]

        if (layer.blur.value == 0f) {
            drawPath(shadowPath, layer.color.toColor().copy(alpha = layer.alpha), style = Fill)
        } else {
            drawBlurredShadow(shadowPath, layer, paint)
        }
    }
}

private fun resolveNeoShadowColor(
    isDark: Boolean,
    layers: List<ShadowLayer>,
): Color {
    if (isDark) {
        return Color.White.copy(alpha = NEO_DARK_SHADOW_ALPHA)
    }

    val canonicalColor = layers.firstOrNull()?.color?.toColor() ?: Color.Black
    val canonicalAlpha = (layers.firstOrNull()?.alpha ?: 1f).coerceAtLeast(NEO_MIN_ALPHA)

    return canonicalColor.copy(alpha = canonicalAlpha)
}

/** Returns an offset copy of [outline] for hard zero-blur neo shadows. */
internal fun DrawScope.translated(outline: Path, offsetXPx: Float, offsetYPx: Float): Path {
    val androidPath = android.graphics.Path(outline.asAndroidPath())
    androidPath.offset(offsetXPx, offsetYPx)

    return androidPath.asComposePath()
}

/** Transforms [outline] by [layer] spread and optional offset. */
internal fun DrawScope.transformed(
    outline: Path,
    layer: ShadowLayer,
    applyOffset: Boolean,
): Path {
    val spreadX = if (size.width > 0f) (1f + (2f * layer.spread.value * density) / size.width) else 1f
    val spreadY = if (size.height > 0f) (1f + (2f * layer.spread.value * density) / size.height) else 1f
    val offsetXPx = if (applyOffset) layer.offsetX.value * density else 0f
    val offsetYPx = if (applyOffset) layer.offsetY.value * density else 0f
    val matrix =
        Matrix().apply {
            postScale(spreadX, spreadY, size.width / CENTER_DIVISOR, size.height / CENTER_DIVISOR)

            postTranslate(offsetXPx, offsetYPx)
        }
    val androidPath = android.graphics.Path(outline.asAndroidPath())
    androidPath.transform(matrix)

    return androidPath.asComposePath()
}

private fun DrawScope.drawBlurredShadow(
    path: Path,
    layer: ShadowLayer,
    paint: Paint,
) {
    val color = layer.color.toColor()
    val blurPx = layer.blur.value * density
    val offsetXPx = layer.offsetX.value * density
    val offsetYPx = layer.offsetY.value * density
    if (Build.VERSION.SDK_INT < SHADOW_LAYER_MIN_API) {
        drawPath(path, color.copy(alpha = color.alpha * SOFT_SHADOW_ALPHA_FALLBACK), style = Fill)

        return
    }

    paint.apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        this.color = android.graphics.Color.TRANSPARENT

        setShadowLayer(
            blurPx,
            offsetXPx,
            offsetYPx,
            android.graphics.Color.argb(
                channel(layer.alpha),
                channel(color.red),
                channel(color.green),
                channel(color.blue),
            ),
        )
    }

    drawContext.canvas.nativeCanvas.drawPath(path.asAndroidPath(), paint)
}

private fun channel(value: Float): Int = (value * CHANNEL_SCALE).toInt().coerceIn(0, CHANNEL_MAX)

/** Canonical hard-shadow offset for the neo language, in dp. */
internal val NEO_OFFSET: Dp = 4.dp

private const val CENTER_DIVISOR: Float = 2f
private const val CHANNEL_SCALE: Float = 255f
private const val CHANNEL_MAX: Int = 255
private const val SHADOW_LAYER_MIN_API: Int = 28
private const val SOFT_SHADOW_ALPHA_FALLBACK: Float = 0.5f
private const val NEO_MIN_ALPHA: Float = 0.85f
private const val NEO_DARK_SHADOW_ALPHA: Float = 0.30f

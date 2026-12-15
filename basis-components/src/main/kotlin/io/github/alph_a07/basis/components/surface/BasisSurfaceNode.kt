package io.github.alph_a07.basis.components.surface

import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.alph_a07.basis.components.modifiers.BasisBackdropState
import io.github.alph_a07.basis.components.theme.conversion.toColor
import io.github.alph_a07.basis.theme.core.color.GradientDirection
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish

/**
 * Unified surface node: measures content like a box and draws shadow layers, fill, and border
 * in one cached outline pass.
 */
internal class BasisSurfaceNode(
    private var params: BasisSurfaceNodeParams,
) : Modifier.Node(),
    LayoutModifierNode,
    DrawModifierNode,
    LayoutAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    private var cachedRadiusPx: Float = -1f
    private var cachedWidth: Int = -1
    private var cachedHeight: Int = -1
    private var cachedPath: Path = Path()

    private val shadowPaint: Paint = Paint()
    private val layerPool: SurfaceLayerPool = SurfaceLayerPool()

    private var shadowCacheKey: ShadowCacheKey? = null
    private var cachedShadowPaths: List<Path> = emptyList()
    private var cachedNeoPath: Path = Path()

    private var cachedBrush: Brush? = null
    private var cachedBrushWidth: Int = -1
    private var cachedBrushHeight: Int = -1
    private var cachedBrushFinish: SurfaceFinish.Gradient? = null

    private var cachedStroke: Stroke? = null
    private var cachedStrokeWidthPx: Float = -1f

    private var glassCacheKey: GlassCacheKey? = null
    private var cachedGlassPlan: GlassBrushPlan? = null

    private var selfCoordinates: LayoutCoordinates? = null

    fun updateParams(nextParams: BasisSurfaceNodeParams) {
        val previousOwn = params.ownBackdropState
        if (previousOwn !== nextParams.ownBackdropState && previousOwn != null) {
            layerPool.clearOwnBackdropLinks(previousOwn, selfCoordinates)
        }
        params = nextParams

        nextParams.ownBackdropState?.coordinates = selfCoordinates
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        selfCoordinates = coordinates

        params.ownBackdropState?.coordinates = coordinates
    }

    override fun onDetach() {
        params.ownBackdropState?.let { layerPool.clearOwnBackdropLinks(it, selfCoordinates) }
        layerPool.releaseAll()
        selfCoordinates = null

        super.onDetach()
    }

    override fun MeasureScope.measure(
        measurable: androidx.compose.ui.layout.Measurable,
        constraints: androidx.compose.ui.unit.Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)

        return layout(placeable.width, placeable.height) {
            placeable.placeRelative(0, 0)
        }
    }

    override fun ContentDrawScope.draw() {
        val radiusPx = params.radius.toPx()
        val outline = outlinePath(radiusPx)
        val plan = shadowPlan(outline, radiusPx)
        val stroke = strokeFor(borderStrokePx(params))
        val graphicsContext = currentValueOf(LocalGraphicsContext)

        drawShadows(params, plan, shadowPaint)

        val shellInputs =
            ShellDrawInputs(
                params = params,
                outline = outline,
                stroke = stroke,
                gradientBrush = (params.finish as? SurfaceFinish.Gradient)?.let { cachedGradientBrush(it) },
                glassPlan = (params.language as? DesignLanguage.Glass)?.let { glassBrushPlan(it) },
                selfCoordinates = selfCoordinates,
                layerPool = layerPool,
                graphicsContext = graphicsContext,
            )

        drawShellWithCapture(shellInputs)

        clipPath(outline) { this@draw.drawContent() }
    }

    private fun DrawScope.outlinePath(radiusPx: Float): Path {
        val width = size.width.toInt()
        val height = size.height.toInt()

        if (radiusPx != cachedRadiusPx || width != cachedWidth || height != cachedHeight) {
            cachedRadiusPx = radiusPx
            cachedWidth = width
            cachedHeight = height

            cachedPath =
                Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f,
                            top = 0f,
                            right = size.width,
                            bottom = size.height,
                            cornerRadius = CornerRadius(radiusPx),
                        ),
                    )
                }
        }

        return cachedPath
    }

    private fun DrawScope.shadowPlan(
        outline: Path,
        radiusPx: Float,
    ): ShadowPlan {
        val key =
            ShadowCacheKey(
                width = size.width.toInt(),
                height = size.height.toInt(),
                density = density,
                radiusPx = radiusPx,
                depth = params.depth,
                language = params.language,
            )

        if (key != shadowCacheKey) {
            shadowCacheKey = key
            cachedNeoPath = translated(outline, NEO_OFFSET.toPx(), NEO_OFFSET.toPx())

            cachedShadowPaths =
                params.depth?.layers.orEmpty().map { layer ->
                    transformed(outline, layer, applyOffset = layer.blur.value == 0f)
                }
        }

        return ShadowPlan(paths = cachedShadowPaths, neoPath = cachedNeoPath)
    }

    private fun DrawScope.cachedGradientBrush(finish: SurfaceFinish.Gradient): Brush {
        val width = size.width.toInt()
        val height = size.height.toInt()

        if (width != cachedBrushWidth || height != cachedBrushHeight || finish != cachedBrushFinish) {
            cachedBrushWidth = width
            cachedBrushHeight = height
            cachedBrushFinish = finish

            cachedBrush = gradientBrush(finish)
        }

        return requireNotNull(cachedBrush)
    }

    private fun DrawScope.glassBrushPlan(language: DesignLanguage.Glass): GlassBrushPlan {
        val strokePx =
            (params.borderWidth?.toPx() ?: GLASS_SPECULAR_STROKE_WIDTH.toPx()).coerceAtLeast(MIN_BORDER_PX)
        val key =
            GlassCacheKey(
                width = size.width.toInt(),
                height = size.height.toInt(),
                frostColor = params.glassSurfaceColor,
                alpha = language.alpha,
                isDark = params.isDark,
                strokePx = strokePx,
            )

        if (key != glassCacheKey || cachedGlassPlan == null) {
            glassCacheKey = key

            cachedGlassPlan = buildGlassBrushPlan(key, size.width, size.height)
        }

        return requireNotNull(cachedGlassPlan)
    }

    private fun strokeFor(widthPx: Float): Stroke {
        if (widthPx != cachedStrokeWidthPx || cachedStroke == null) {
            cachedStrokeWidthPx = widthPx

            cachedStroke = Stroke(width = widthPx)
        }

        return requireNotNull(cachedStroke)
    }
}

private class SurfaceLayerPool {
    private var graphicsContext: GraphicsContext? = null
    private var glassBlurLayer: GraphicsLayer? = null
    private var cachedBlurPx: Float = -1f
    private var ownBackdropLayer: GraphicsLayer? = null

    @RequiresApi(Build.VERSION_CODES.S)
    fun ensureGlassBlurLayer(context: GraphicsContext, blurPx: Float): GraphicsLayer {
        graphicsContext = context
        val layer = glassBlurLayer ?: context.createGraphicsLayer().also { glassBlurLayer = it }

        if (blurPx != cachedBlurPx) {
            cachedBlurPx = blurPx
            val effect = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)

            layer.renderEffect = effect.asComposeRenderEffect()
        }

        return layer
    }

    fun ensureOwnBackdropLayer(context: GraphicsContext): GraphicsLayer {
        graphicsContext = context

        return ownBackdropLayer ?: context.createGraphicsLayer().also { ownBackdropLayer = it }
    }

    fun clearOwnBackdropLinks(
        state: BasisBackdropState,
        selfCoordinates: LayoutCoordinates?,
    ) {
        if (state.graphicsLayer === ownBackdropLayer) {
            state.graphicsLayer = null
        }

        if (state.coordinates === selfCoordinates) {
            state.coordinates = null
        }
    }

    fun releaseAll() {
        val ctx = graphicsContext
        glassBlurLayer?.let { ctx?.releaseGraphicsLayer(it) }
        ownBackdropLayer?.let { ctx?.releaseGraphicsLayer(it) }
        glassBlurLayer = null
        ownBackdropLayer = null
        cachedBlurPx = -1f

        graphicsContext = null
    }
}

private data class ShellDrawInputs(
    val params: BasisSurfaceNodeParams,
    val outline: Path,
    val stroke: Stroke,
    val gradientBrush: Brush?,
    val glassPlan: GlassBrushPlan?,
    val selfCoordinates: LayoutCoordinates?,
    val layerPool: SurfaceLayerPool,
    val graphicsContext: GraphicsContext,
)

private fun DrawScope.drawShellWithCapture(inputs: ShellDrawInputs) {
    val captureState = inputs.params.ownBackdropState

    if (captureState != null && inputs.params.language !is DesignLanguage.Glass) {
        val layer = inputs.layerPool.ensureOwnBackdropLayer(inputs.graphicsContext)
        captureState.graphicsLayer = layer
        layer.record {
            renderSurfaceShell(inputs)
        }

        drawLayer(layer)
    } else {
        renderSurfaceShell(inputs)
    }
}

private fun DrawScope.renderSurfaceShell(inputs: ShellDrawInputs) {
    val params = inputs.params
    val language = params.language
    if (language is DesignLanguage.Glass && inputs.glassPlan != null) {
        drawGlassSurface(inputs, language, inputs.glassPlan)

        return
    }

    if (inputs.gradientBrush != null) {
        drawPath(inputs.outline, brush = inputs.gradientBrush, style = Fill)
    } else {
        drawPath(inputs.outline, params.fillColor, style = Fill)
    }

    params.borderColor?.let { drawPath(inputs.outline, it, style = inputs.stroke) }
}

private fun DrawScope.drawGlassSurface(
    inputs: ShellDrawInputs,
    language: DesignLanguage.Glass,
    glassPlan: GlassBrushPlan,
) {
    drawBackdropBlurIfAvailable(inputs, language)
    drawPath(inputs.outline, brush = glassPlan.frostBrush, style = Fill)
    drawPath(inputs.outline, brush = glassPlan.sheenBrush, style = Fill)
    drawPath(inputs.outline, brush = glassPlan.specularBrush, style = glassPlan.specularStroke)

    val explicitBorder = inputs.params.borderColor ?: return

    drawPath(
        inputs.outline,
        explicitBorder.copy(alpha = EXPLICIT_GLASS_BORDER_ALPHA),
        style = glassPlan.specularStroke,
    )
}

private fun DrawScope.drawBackdropBlurIfAvailable(
    inputs: ShellDrawInputs,
    language: DesignLanguage.Glass,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val backdrop = inputs.params.backdropState ?: return
    if (backdrop === inputs.params.ownBackdropState) return

    val sourceLayer = backdrop.graphicsLayer ?: return
    val sourceCoords = backdrop.coordinates ?: return
    val selfCoords = inputs.selfCoordinates ?: return
    val attached = sourceCoords.isAttached && selfCoords.isAttached
    val hasArea = size.width.toInt() > 0 && size.height.toInt() > 0 && sourceCoords.size.width > 0
    if (!attached || !hasArea) return

    val blurPx = (language.blurRadius.value * density).coerceAtLeast(0f)
    if (blurPx <= 0f) return

    val relOffset = sourceCoords.localPositionOf(selfCoords, Offset.Zero)
    val blurLayer = inputs.layerPool.ensureGlassBlurLayer(inputs.graphicsContext, blurPx)
    val intSize = IntSize(size.width.toInt(), size.height.toInt())

    clipPath(inputs.outline) {
        blurLayer.record(size = intSize) {
            translate(left = -relOffset.x, top = -relOffset.y) {
                drawLayer(sourceLayer)
            }
        }

        drawLayer(blurLayer)
    }
}

private fun buildGlassBrushPlan(
    key: GlassCacheKey,
    width: Float,
    height: Float,
): GlassBrushPlan {
    val frost = key.frostColor
    val topAlpha = (key.alpha + GLASS_TOP_ALPHA_BOOST).coerceAtMost(GLASS_MAX_ALPHA)
    val bottomAlpha = (key.alpha - GLASS_BOTTOM_ALPHA_DROP).coerceAtLeast(GLASS_MIN_ALPHA)
    val frostBrush =
        Brush.linearGradient(
            0f to frost.copy(alpha = topAlpha),
            1f to frost.copy(alpha = bottomAlpha),
            start = Offset.Zero,
            end = Offset(width, height),
        )
    val sheenAlpha = if (key.isDark) DARK_SHEEN_ALPHA else LIGHT_SHEEN_ALPHA
    val sheenBrush =
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = sheenAlpha),
            1f to Color.Transparent,
            startY = 0f,
            endY = height * SHEEN_HEIGHT_FRACTION,
        )
    val specularBrush =
        Brush.linearGradient(
            0f to Color.White.copy(alpha = if (key.isDark) DARK_SPECULAR_TOP_ALPHA else LIGHT_SPECULAR_TOP_ALPHA),
            GLASS_SPECULAR_MID_STOP to
                Color.White.copy(alpha = if (key.isDark) DARK_SPECULAR_MID_ALPHA else LIGHT_SPECULAR_MID_ALPHA),
            1f to Color.White.copy(alpha = if (key.isDark) DARK_SPECULAR_END_ALPHA else LIGHT_SPECULAR_END_ALPHA),
            start = Offset.Zero,
            end = Offset(width, height),
        )

    return GlassBrushPlan(
        frostBrush = frostBrush,
        sheenBrush = sheenBrush,
        specularBrush = specularBrush,
        specularStroke = Stroke(width = key.strokePx),
    )
}

private fun DrawScope.borderStrokePx(params: BasisSurfaceNodeParams): Float {
    val width = params.borderWidth?.toPx() ?: DEFAULT_BORDER_WIDTH.toPx()

    return width.coerceAtLeast(MIN_BORDER_PX)
}

@Suppress("SpreadOperator")
private fun DrawScope.gradientBrush(finish: SurfaceFinish.Gradient): Brush {
    val stops = finish.stops.map { it.offset to it.color.toColor() }
    val start: Offset
    val end: Offset

    when (finish.direction) {
        GradientDirection.Vertical -> {
            start = Offset(0f, 0f)

            end = Offset(0f, size.height)
        }

        GradientDirection.Horizontal -> {
            start = Offset(0f, 0f)

            end = Offset(size.width, 0f)
        }

        GradientDirection.AngleDeg -> {
            start = Offset(0f, 0f)

            end = Offset(size.width, size.height)
        }
    }

    return Brush.linearGradient(*stops.toTypedArray(), start = start, end = end)
}

/** Cached transformed shadow paths for one (size, density, radius, depth, language) key. */
internal data class ShadowPlan(
    val paths: List<Path>,
    val neoPath: Path,
)

/** Cache key identifying one transformed shadow-path set. */
private data class ShadowCacheKey(
    val width: Int,
    val height: Int,
    val density: Float,
    val radiusPx: Float,
    val depth: DepthSpec?,
    val language: DesignLanguage,
)

/** Cache key for glass frost, inner sheen, and specular rim brushes. */
private data class GlassCacheKey(
    val width: Int,
    val height: Int,
    val frostColor: Color,
    val alpha: Float,
    val isDark: Boolean,
    val strokePx: Float,
)

/** Pre-built brushes and stroke for one glass surface pass. */
private data class GlassBrushPlan(
    val frostBrush: Brush,
    val sheenBrush: Brush,
    val specularBrush: Brush,
    val specularStroke: Stroke,
)

private val DEFAULT_BORDER_WIDTH: Dp = 1.dp
private val GLASS_SPECULAR_STROKE_WIDTH: Dp = 1.25.dp
private const val MIN_BORDER_PX: Float = 1f
private const val GLASS_TOP_ALPHA_BOOST: Float = 0.10f
private const val GLASS_BOTTOM_ALPHA_DROP: Float = 0.10f
private const val GLASS_MAX_ALPHA: Float = 0.68f
private const val GLASS_MIN_ALPHA: Float = 0.12f
private const val LIGHT_SHEEN_ALPHA: Float = 0.28f
private const val DARK_SHEEN_ALPHA: Float = 0.12f
private const val SHEEN_HEIGHT_FRACTION: Float = 0.45f
private const val GLASS_SPECULAR_MID_STOP: Float = 0.45f
private const val LIGHT_SPECULAR_TOP_ALPHA: Float = 0.85f
private const val LIGHT_SPECULAR_MID_ALPHA: Float = 0.18f
private const val LIGHT_SPECULAR_END_ALPHA: Float = 0.42f
private const val DARK_SPECULAR_TOP_ALPHA: Float = 0.48f
private const val DARK_SPECULAR_MID_ALPHA: Float = 0.12f
private const val DARK_SPECULAR_END_ALPHA: Float = 0.24f
private const val EXPLICIT_GLASS_BORDER_ALPHA: Float = 0.6f

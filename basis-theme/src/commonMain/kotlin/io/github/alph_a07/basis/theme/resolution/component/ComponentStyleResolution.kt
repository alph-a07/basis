package io.github.alph_a07.basis.theme.resolution.component

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.safeOklch
import io.github.alph_a07.basis.theme.core.format.toFloat32
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import io.github.alph_a07.basis.theme.tokens.core.resolveIn
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import kotlin.math.ln

/**
 * Merges style patches in ascending precedence order; for each field the last non-null value
 * wins, so more specific patches passed later override general ones.
 *
 * @param patches Patches ordered from least to most specific.
 * @return The merged patch.
 */
internal fun mergeStylePatches(patches: List<ComponentStylePatch>): ComponentStylePatch {
    var merged = ComponentStylePatch()

    for (patch in patches) {
        merged =
            ComponentStylePatch(
                surface = patch.surface ?: merged.surface,
                content = patch.content ?: merged.content,
                border = patch.border ?: merged.border,
                radius = patch.radius ?: merged.radius,
                typography = patch.typography ?: merged.typography,
                padding = patch.padding ?: merged.padding,
                gap = patch.gap ?: merged.gap,
                depth = patch.depth ?: merged.depth,
                borderWidth = patch.borderWidth ?: merged.borderWidth,
                finish = patch.finish ?: merged.finish,
                language = patch.language ?: merged.language,
            )
    }

    return merged
}

/**
 * Resolves every token path in [patch] to its concrete value in [theme].
 *
 * @param patch Merged patch whose paths are resolved.
 * @param theme Resolved theme tree for the mode being compiled.
 * @return The fully resolved style; unspecified fields remain null.
 */
internal fun resolveStyle(
    patch: ComponentStylePatch,
    theme: ResolvedTheme,
): ResolvedStyle {
    val resolvedSurface = patch.surface?.resolveIn(theme.color)
    val resolvedDepth = patch.depth?.resolveIn(theme.depth)
    val elevatedSurface =
        deriveDarkElevationSurface(
            baseSurface = resolvedSurface,
            surfacePath = patch.surface,
            depth = resolvedDepth,
            theme = theme,
        )

    return ResolvedStyle(
        surface = elevatedSurface,
        content = patch.content?.resolveIn(theme.color),
        border = patch.border?.resolveIn(theme.color),
        radius = patch.radius?.resolveIn(theme.radius),
        typography = patch.typography?.resolveIn(theme.typography),
        padding = patch.padding?.resolveIn(theme.spacing),
        gap = patch.gap?.resolveIn(theme.spacing),
        depth = resolvedDepth,
        borderWidth = patch.borderWidth?.resolveIn(theme.borderWidth),
        finish = patch.finish,
    )
}

/**
 * Derives color-driven surface luminance elevation in dark mode across [depth] levels.
 *
 * Dark mode expresses elevation through progressively lighter tonal fills rather than drop
 * shadows: `level1` preserves `surface.elevated`, while higher levels step monotonically
 * along logarithmic elevation progress while remaining below [DARK_ELEVATION_MAX_L] to keep
 * dark-polarity contrast intact.
 */
private fun deriveDarkElevationSurface(
    baseSurface: Oklch?,
    surfacePath: ColorTokenPath?,
    depth: DepthSpec?,
    theme: ResolvedTheme,
): Oklch? {
    if (theme.mode != ThemeMode.Dark || baseSurface == null || depth == null) {
        return baseSurface
    }
    if (surfacePath == ColorTokenPath.SurfaceInverse || baseSurface.l >= DARK_ELEVATION_SOURCE_MAX_L) {
        return baseSurface
    }

    val baseStep =
        if (surfacePath == ColorTokenPath.SurfaceDefault && depth.elevation.value > 0f) {
            (theme.color.surface.elevated.l - theme.color.surface.default.l).coerceAtLeast(0f)
        } else {
            0f
        }
    val baseElevation =
        theme.depth.level1.elevation.value
            .coerceAtLeast(MIN_BASE_ELEVATION_DP)
    val maxElevation =
        theme.depth.level4.elevation.value
            .coerceAtLeast(baseElevation + MIN_ELEVATION_SPAN_DP)
    val depthSpanRatio =
        if (depth.elevation.value > baseElevation) {
            val progress = ln((depth.elevation.value / baseElevation).toDouble())
            val fullSpan = ln((maxElevation / baseElevation).toDouble())
            (progress / fullSpan).coerceIn(0.0, MAX_DARK_ELEVATION_MULTIPLIER)
        } else {
            0.0
        }
    val lift = baseStep + (depthSpanRatio * DARK_ELEVATION_LIFT_SPAN).toFloat32()
    if (lift <= 0f) {
        return baseSurface
    }

    val liftedLightness = (baseSurface.l + lift).coerceAtMost(DARK_ELEVATION_MAX_L)

    return safeOklch(l = liftedLightness, c = baseSurface.c, h = baseSurface.h, a = baseSurface.a)
}

/**
 * Merges every rule matching one selector key into a single patch.
 *
 * Matching rules cascade by specificity (selector axis count), then by declaration order;
 * for each patch field the most specific, latest matching rule wins.
 *
 * @param rules Component rules in declaration order.
 * @param id Component family being compiled.
 * @param variant Variant key being compiled, or null for the general axis.
 * @param state State being compiled, or null for the general axis.
 * @return The merged patch for the selector key.
 */
internal fun mergedPatch(
    rules: List<ComponentRule>,
    id: ComponentId,
    variant: VariantId?,
    state: StateId?,
): ComponentStylePatch {
    val bySpecificity = compareBy<IndexedValue<ComponentRule>> { it.value.specificity }
    val sorted =
        matchingRules(rules, id, variant, state)
            .sortedWith(bySpecificity.thenBy { it.index })

    return mergeStylePatches(sorted.map { it.value.patch })
}

/**
 * Returns the rules matching one selector key, preserving declaration indices.
 *
 * A rule matches when its variant is null or equal to [variant] and its state is null or
 * equal to [state]. A null query selector matches only general rules.
 */
internal fun matchingRules(
    rules: List<ComponentRule>,
    id: ComponentId,
    variant: VariantId?,
    state: StateId?,
): List<IndexedValue<ComponentRule>> = rules.withIndex().filter { (_, rule) ->
    rule.component == id &&
        (rule.variant == null || (variant != null && rule.variant == variant)) &&
        (rule.state == null || (state != null && rule.state == state))
}

/** Upper lightness bound of dark surfaces eligible for elevation lift. */
private const val DARK_ELEVATION_SOURCE_MAX_L: Float = 0.5f

/** Maximum lightness allowed after dark-mode tonal elevation lift. */
private const val DARK_ELEVATION_MAX_L: Float = 0.44f

/** Total OKLCH lightness span added between level 1 and level 4 in dark mode. */
private const val DARK_ELEVATION_LIFT_SPAN: Double = 0.165

/** Upper multiplier cap for custom elevations exceeding level 4. */
private const val MAX_DARK_ELEVATION_MULTIPLIER: Double = 1.25

/** Lower elevation denominator guard in dp. */
private const val MIN_BASE_ELEVATION_DP: Float = 0.5f

/** Minimum span above base elevation in dp. */
private const val MIN_ELEVATION_SPAN_DP: Float = 0.5f

package io.github.alph_a07.basis.theme.resolution.derive

import io.github.alph_a07.basis.theme.core.color.GradientDirection
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.OklchGradient
import io.github.alph_a07.basis.theme.core.color.OklchStop
import io.github.alph_a07.basis.theme.core.color.gamutMapped
import io.github.alph_a07.basis.theme.core.color.safeOklch
import io.github.alph_a07.basis.theme.core.color.shiftHue
import io.github.alph_a07.basis.theme.core.format.toFloat32
import io.github.alph_a07.basis.theme.resolution.identity.BrandTints
import io.github.alph_a07.basis.theme.tokens.color.BrandColors
import io.github.alph_a07.basis.theme.tokens.color.ColorTokens
import io.github.alph_a07.basis.theme.tokens.color.FocusColors
import io.github.alph_a07.basis.theme.tokens.color.GradientColors
import io.github.alph_a07.basis.theme.tokens.color.SurfaceColors

/**
 * Derives the semantic color tree from base neutrals, brand identity and color [weights].
 *
 * @param base Base color tree for the mode.
 * @param neutralHue Warmth-shifted hue shared by non-anchor neutrals.
 * @param brand Brand anchors, or null when no brand color anchors them.
 * @param tints Presence tint strengths in effect, or null when presence is absent.
 * @param weights Mood and structural color multipliers.
 * @return The derived color tree, gamut mapped token by token.
 */
internal fun deriveColorTokens(
    base: ColorTokens,
    neutralHue: Float,
    brand: BrandColors?,
    tints: BrandTints?,
    weights: DerivationWeights,
): ColorTokens {
    val anchor = (brand?.primary ?: base.brand.primary).gamutMapped()
    val surfaces = deriveSurfaces(base.surface, neutralHue, weights, anchor, tints)
    val selectionTint = tints?.selection ?: 0f

    return ColorTokens(
        surface = surfaces,
        content = deriveContents(base.content, surfaces, neutralHue, weights),
        icon = deriveIcons(base.icon, surfaces, neutralHue, weights),
        border = deriveBorders(base.border, neutralHue, weights, anchor, tints),
        selection = deriveSelection(base.selection, anchor, neutralHue, weights, selectionTint),
        focus = deriveFocus(anchor, weights),
        positive = deriveStatus(base.positive, weights),
        negative = deriveStatus(base.negative, weights),
        caution = deriveStatus(base.caution, weights),
        info = deriveStatus(base.info, weights),
        gradient = deriveGradients(surfaces, anchor, brand, weights),
        brand = mapBrandGamut(brand ?: base.brand),
        scrim = base.scrim,
    )
}

internal fun verticalGradient(
    from: Oklch,
    to: Oklch,
): OklchGradient = OklchGradient(
    stops = listOf(OklchStop(from, 0f), OklchStop(to, 1f)),
    direction = GradientDirection.Vertical,
)

private fun deriveGradients(
    surfaces: SurfaceColors,
    anchor: Oklch,
    brand: BrandColors?,
    weights: DerivationWeights,
): GradientColors {
    val supporting =
        listOfNotNull(brand?.secondary, brand?.tertiary, brand?.quaternary).map { stop ->
            stop
                .copy(c = (stop.c.toDouble() * weights.accentChromaScale.toDouble()).toFloat32())
                .gamutMapped()
        }
    val fallback =
        anchor
            .copy(h = anchor.h.shiftHue(BRAND_GRADIENT_ROTATION))
            .copy(c = (anchor.c.toDouble() * weights.accentChromaScale.toDouble()).toFloat32())
            .gamutMapped()
    val stops = listOf(anchor) + supporting.ifEmpty { listOf(fallback) }
    val lastIndex = stops.size - 1

    return GradientColors(
        brand =
            OklchGradient(
                stops =
                    stops.mapIndexed { index, color ->
                        OklchStop(color, if (lastIndex == 0) 0f else index.toFloat() / lastIndex.toFloat())
                    },
                direction = GradientDirection.Vertical,
            ),
        surface = verticalGradient(surfaces.default, surfaces.elevated),
    )
}

private fun mapBrandGamut(brand: BrandColors): BrandColors {
    val primaryMapped = brand.primary.gamutMapped()
    val secondaryMapped = brand.secondary?.gamutMapped() ?: deriveHarmonicSecondary(primaryMapped)
    val tertiaryMapped = brand.tertiary?.gamutMapped() ?: deriveHarmonicTertiary(primaryMapped)
    val quaternaryMapped = brand.quaternary?.gamutMapped() ?: deriveHarmonicQuaternary(primaryMapped)

    return BrandColors(
        primary = primaryMapped,
        secondary = secondaryMapped,
        tertiary = tertiaryMapped,
        quaternary = quaternaryMapped,
    )
}

private fun deriveHarmonicSecondary(primary: Oklch): Oklch? {
    if (primary.c <= 0.01f) return null
    return primary.copy(
        h = primary.h.shiftHue(SECONDARY_HUE_OFFSET),
        c = (primary.c.toDouble() * SECONDARY_CHROMA_SCALE).toFloat32(),
    ).gamutMapped()
}

private fun deriveHarmonicTertiary(primary: Oklch): Oklch? {
    if (primary.c <= 0.01f) return null
    return primary.copy(
        h = primary.h.shiftHue(TERTIARY_HUE_OFFSET),
        c = (primary.c.toDouble() * TERTIARY_CHROMA_SCALE).toFloat32(),
    ).gamutMapped()
}

private fun deriveHarmonicQuaternary(primary: Oklch): Oklch? {
    if (primary.c <= 0.01f) return null
    return primary.copy(
        h = primary.h.shiftHue(QUATERNARY_HUE_OFFSET),
        c = (primary.c.toDouble() * QUATERNARY_CHROMA_SCALE).toFloat32(),
    ).gamutMapped()
}

private fun deriveFocus(
    anchor: Oklch,
    weights: DerivationWeights,
): FocusColors {
    val chroma = anchor.c.toDouble() * weights.accentChromaScale.toDouble()

    return FocusColors(ring = safeOklch(anchor.l, chroma.toFloat32(), anchor.h).gamutMapped())
}

/** Hue rotation applied to the second brand gradient stop, in degrees. */
private const val BRAND_GRADIENT_ROTATION: Float = 28f

/** Hue rotation for secondary split-complementary/analogous brand accent, in degrees. */
private const val SECONDARY_HUE_OFFSET: Float = 35f

/** Chroma scale for secondary brand accent relative to primary. */
private const val SECONDARY_CHROMA_SCALE: Double = 0.85

/** Hue rotation for tertiary contrasting brand accent, in degrees. */
private const val TERTIARY_HUE_OFFSET: Float = 135f

/** Chroma scale for tertiary brand accent relative to primary. */
private const val TERTIARY_CHROMA_SCALE: Double = 0.75

/** Hue rotation for quaternary brand accent, in degrees. */
private const val QUATERNARY_HUE_OFFSET: Float = 70f

/** Chroma scale for quaternary brand accent relative to primary. */
private const val QUATERNARY_CHROMA_SCALE: Double = 0.65

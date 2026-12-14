package io.github.alph_a07.basis.theme.resolution.base

import io.github.alph_a07.basis.theme.core.EmValue
import io.github.alph_a07.basis.theme.core.FontWeightValue
import io.github.alph_a07.basis.theme.core.LineHeightValue
import io.github.alph_a07.basis.theme.core.SpValue
import io.github.alph_a07.basis.theme.core.format.toFloat32
import io.github.alph_a07.basis.theme.intent.TypographyFeel
import io.github.alph_a07.basis.theme.resolution.constants.BaseTypeMetrics
import io.github.alph_a07.basis.theme.tokens.typography.ContentType
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import io.github.alph_a07.basis.theme.tokens.typography.MetadataType
import io.github.alph_a07.basis.theme.tokens.typography.StructureType
import io.github.alph_a07.basis.theme.tokens.typography.TypeColorRef
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole
import io.github.alph_a07.basis.theme.tokens.typography.TypographyTokens
import kotlin.math.pow

/**
 * Initializes the base typography tree ladders.
 *
 * Sizes descend by a fixed per-ladder ratio from the base size, and every role carries the
 * family the fonts stage resolved so no role is left unresolved.
 *
 * Structure sizes span the [feel] ladder endpoints; metadata sizes are fixed.
 *
 * @param metrics Base sizes and shared metrics.
 * @param feel Typography feel selecting the structure ladder endpoints.
 * @param structure Structure ladder family.
 * @param content Content ladder family.
 * @param metadata Metadata ladder family.
 * @return The base typography tree before derivation.
 */
internal fun baseTypographyTokens(
    metrics: BaseTypeMetrics,
    feel: TypographyFeel,
    structure: FontFamilyRef,
    content: FontFamilyRef,
    metadata: FontFamilyRef,
): TypographyTokens {
    val weight = FontWeightValue(metrics.weight)
    val lineHeight = LineHeightValue(metrics.lineHeight)
    val tracking = EmValue(metrics.letterSpacingEm)

    fun role(size: Float, color: TypeColorRef, family: FontFamilyRef): TypeRole = TypeRole(
        family = family,
        size = SpValue(size),
        weight = weight,
        lineHeight = lineHeight,
        letterSpacing = tracking,
        color = color,
    )

    fun ladder(base: Float, ratio: Double, levels: Int): List<Float> =
        List(levels) { index -> (base.toDouble() / ratio.pow(index.toDouble())).toFloat32() }

    val structureSizes = feelLadder(feel, STRUCTURE_LEVELS)
    val contentSizes = ladder(metrics.contentSizeDp, CONTENT_RATIO, CONTENT_LEVELS)
    val metadataSizes = METADATA_SIZES

    return TypographyTokens(
        structure =
            StructureType(
                level1 = role(structureSizes[0], TypeColorRef.ContentDefault, structure),
                level2 = role(structureSizes[1], TypeColorRef.ContentDefault, structure),
                level3 = role(structureSizes[2], TypeColorRef.ContentDefault, structure),
                level4 = role(structureSizes[3], TypeColorRef.ContentDefault, structure),
                level5 = role(structureSizes[4], TypeColorRef.ContentDefault, structure),
                level6 = role(structureSizes[5], TypeColorRef.ContentDefault, structure),
            ),
        content =
            ContentType(
                level1 = role(contentSizes[0], TypeColorRef.ContentDefault, content),
                level2 = role(contentSizes[1], TypeColorRef.ContentDefault, content),
                level3 = role(contentSizes[2], TypeColorRef.ContentDefault, content),
                level4 = role(contentSizes[3], TypeColorRef.ContentDefault, content),
                level5 = role(contentSizes[4], TypeColorRef.ContentDefault, content),
            ),
        metadata =
            MetadataType(
                level1 = role(metadataSizes[0], TypeColorRef.ContentMuted, metadata),
                level2 = role(metadataSizes[1], TypeColorRef.ContentMuted, metadata),
                level3 = role(metadataSizes[2], TypeColorRef.ContentMuted, metadata),
            ),
    )
}

/** Size ratio between adjacent content levels. */
private const val CONTENT_RATIO: Double = 1.15

/** Fixed metadata ladder sizes in sp, descending. */
private val METADATA_SIZES: List<Float> = listOf(13f, 12f, 11f)

/** Structure ladder endpoints (largest, smallest in sp) per typography feel. */
private fun structureEndpoints(feel: TypographyFeel): Pair<Float, Float> = when (feel) {
    TypographyFeel.Restrained -> RESTRAINED_STRUCTURE_MIN to RESTRAINED_STRUCTURE_MAX
    TypographyFeel.Balanced -> BALANCED_STRUCTURE_MIN to BALANCED_STRUCTURE_MAX
    TypographyFeel.Editorial -> EDITORIAL_STRUCTURE_MIN to EDITORIAL_STRUCTURE_MAX
}

/** Geometrically spaced structure sizes from [feel]'s largest to smallest endpoint. */
private fun feelLadder(feel: TypographyFeel, levels: Int): List<Float> {
    val (smallest, largest) = structureEndpoints(feel)
    val ratio = (largest.toDouble() / smallest.toDouble()).pow(1.0 / (levels - 1).toDouble())

    return List(levels) { index -> (largest.toDouble() / ratio.pow(index.toDouble())).toFloat32() }
}

/** Smallest restrained structure size in sp. */
private const val RESTRAINED_STRUCTURE_MIN: Float = 14f

/** Largest restrained structure size in sp. */
private const val RESTRAINED_STRUCTURE_MAX: Float = 28f

/** Smallest balanced structure size in sp. */
private const val BALANCED_STRUCTURE_MIN: Float = 15f

/** Largest balanced structure size in sp. */
private const val BALANCED_STRUCTURE_MAX: Float = 34f

/** Smallest editorial structure size in sp. */
private const val EDITORIAL_STRUCTURE_MIN: Float = 16f

/** Largest editorial structure size in sp. */
private const val EDITORIAL_STRUCTURE_MAX: Float = 42f

/** Level count of the structure ladder. */
private const val STRUCTURE_LEVELS: Int = 6

/** Level count of the content ladder. */
private const val CONTENT_LEVELS: Int = 5

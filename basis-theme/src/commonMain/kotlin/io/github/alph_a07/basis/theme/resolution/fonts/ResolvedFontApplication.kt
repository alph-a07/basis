package io.github.alph_a07.basis.theme.resolution.fonts

import io.github.alph_a07.basis.theme.core.FontWeightValue
import io.github.alph_a07.basis.theme.intent.controls.FontFeatureSpec
import io.github.alph_a07.basis.theme.intent.controls.WeightClamp
import io.github.alph_a07.basis.theme.resolution.constants.FONT_MAX_WEIGHT
import io.github.alph_a07.basis.theme.resolution.constants.FONT_MIN_WEIGHT
import io.github.alph_a07.basis.theme.resolution.constants.FONT_WEIGHT_STEP
import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath
import io.github.alph_a07.basis.theme.tokens.typography.ContentType
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef
import io.github.alph_a07.basis.theme.tokens.typography.MetadataType
import io.github.alph_a07.basis.theme.tokens.typography.StructureType
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole
import io.github.alph_a07.basis.theme.tokens.typography.TypographyTokens

/**
 * Propagates resolved families and optical weight compensations onto every role of the typography tree.
 *
 * @param typography Typography tree to update.
 * @param fonts Resolved font role assignments.
 * @param weightClamps Per-level weight bounds from Control, keyed by token path.
 * @param features Per-level OpenType feature tags from Control, keyed by token path.
 * @param isDark Whether the mode being resolved is Dark mode; when false, light-mode optical weight bias applies.
 * @return The typography tree with every family resolved, optical weights compensated, and clamps applied.
 */
internal fun applyResolvedFonts(
    typography: TypographyTokens,
    fonts: ResolvedFonts,
    weightClamps: Map<TypographyTokenPath, WeightClamp>,
    features: Map<TypographyTokenPath, FontFeatureSpec> = emptyMap(),
    isDark: Boolean = true,
): TypographyTokens {
    fun role(current: TypeRole, path: TypographyTokenPath): TypeRole {
        val family = fonts.familyFor(path)
        val opticalBias =
            if (!isDark && family is FontFamilyRef.Catalog) {
                val entry = GoogleFontCatalog.find(family.id)
                entry?.lightModeWeightBias ?: 0
            } else {
                0
            }
        val biasedWeight = offsetWeight(current.weight, opticalBias, family.isVariableWeightFont())
        val clampedWeight = weightClamps[path].clamp(biasedWeight, family.isVariableWeightFont())
        val resolvedFeatures = features[path]?.features ?: emptySet()

        return current.copy(
            family = family,
            weight = clampedWeight,
            features = resolvedFeatures,
        )
    }

    return typography.copy(
        structure =
            StructureType(
                level1 = role(typography.structure.level1, TypographyTokenPath.StructureLevel1),
                level2 = role(typography.structure.level2, TypographyTokenPath.StructureLevel2),
                level3 = role(typography.structure.level3, TypographyTokenPath.StructureLevel3),
                level4 = role(typography.structure.level4, TypographyTokenPath.StructureLevel4),
                level5 = role(typography.structure.level5, TypographyTokenPath.StructureLevel5),
                level6 = role(typography.structure.level6, TypographyTokenPath.StructureLevel6),
            ),
        content =
            ContentType(
                level1 = role(typography.content.level1, TypographyTokenPath.ContentLevel1),
                level2 = role(typography.content.level2, TypographyTokenPath.ContentLevel2),
                level3 = role(typography.content.level3, TypographyTokenPath.ContentLevel3),
                level4 = role(typography.content.level4, TypographyTokenPath.ContentLevel4),
                level5 = role(typography.content.level5, TypographyTokenPath.ContentLevel5),
            ),
        metadata =
            MetadataType(
                level1 = role(typography.metadata.level1, TypographyTokenPath.MetadataLevel1),
                level2 = role(typography.metadata.level2, TypographyTokenPath.MetadataLevel2),
                level3 = role(typography.metadata.level3, TypographyTokenPath.MetadataLevel3),
            ),
    )
}

/**
 * Offsets a font weight by [deltaUnits] raw units.
 *
 * Variable fonts preserve exact units clamped to `1..1000`; static fonts round the result
 * to the nearest hundred-step weight in `[100, 900]`.
 *
 * @param weight Current font weight value.
 * @param deltaUnits Raw weight units to add (positive or negative).
 * @param variable Whether the family carries a variable weight axis.
 * @return The offset font weight.
 */
internal fun offsetWeight(weight: FontWeightValue, deltaUnits: Int, variable: Boolean): FontWeightValue {
    val target = weight.weight + deltaUnits

    return if (variable) {
        FontWeightValue(target.coerceIn(FONT_MIN_WEIGHT, FONT_MAX_WEIGHT))
    } else {
        FontWeightValue(roundedWeight(target))
    }
}

/**
 * Clamps a raw integer weight to a valid [FontWeightValue] for the family's kind.
 *
 * @param weight Raw integer weight value.
 * @param variable Whether the family carries a variable weight axis.
 * @return A valid [FontWeightValue].
 */
internal fun clampWeight(weight: Int, variable: Boolean): FontWeightValue =
    if (variable) {
        FontWeightValue(weight.coerceIn(FONT_MIN_WEIGHT, FONT_MAX_WEIGHT))
    } else {
        FontWeightValue(roundedWeight(weight))
    }

private fun roundedWeight(weight: Int): Int {
    val rounded = ((weight + FONT_WEIGHT_STEP / 2) / FONT_WEIGHT_STEP) * FONT_WEIGHT_STEP
    return rounded.coerceIn(STATIC_MIN_WEIGHT, STATIC_MAX_WEIGHT)
}

private fun WeightClamp?.clamp(weight: FontWeightValue, variable: Boolean): FontWeightValue {
    if (this == null) return weight
    val lower = min?.weight ?: FONT_MIN_WEIGHT
    val upper = max?.weight ?: FONT_MAX_WEIGHT
    return clampWeight(weight.weight.coerceIn(lower, upper), variable)
}

/** Whether this family carries a variable `wght` axis; custom families are treated as variable. */
internal fun FontFamilyRef.isVariableWeightFont(): Boolean = when (this) {
    is FontFamilyRef.Catalog -> GoogleFontCatalog.find(id)?.axes?.any { it.tag == VARIABLE_WEIGHT_TAG } ?: false
    is FontFamilyRef.Custom -> true
}

/** Static weight lower bound (hundred-step grid). */
private const val STATIC_MIN_WEIGHT: Int = 100

/** Static weight upper bound (hundred-step grid). */
private const val STATIC_MAX_WEIGHT: Int = 900

/** Variation axis tag carrying the weight axis. */
private const val VARIABLE_WEIGHT_TAG: String = "wght"

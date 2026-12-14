package io.github.alph_a07.basis.theme.resolution.derive

import io.github.alph_a07.basis.theme.core.EmValue
import io.github.alph_a07.basis.theme.core.SpValue
import io.github.alph_a07.basis.theme.core.format.toFloat32
import io.github.alph_a07.basis.theme.resolution.constants.FONT_WEIGHT_STEP
import io.github.alph_a07.basis.theme.resolution.fonts.isVariableWeightFont
import io.github.alph_a07.basis.theme.resolution.fonts.offsetWeight
import io.github.alph_a07.basis.theme.tokens.typography.ContentType
import io.github.alph_a07.basis.theme.tokens.typography.MetadataType
import io.github.alph_a07.basis.theme.tokens.typography.StructureType
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole
import io.github.alph_a07.basis.theme.tokens.typography.TypographyTokens

/**
 * Applies typography weights to every role, keeping families and color references intact.
 *
 * @param typography Base typography tree.
 * @param weights Typography multipliers in effect.
 * @return The scaled typography tree.
 */
internal fun deriveTypographyTokens(
    typography: TypographyTokens,
    weights: DerivationWeights,
): TypographyTokens {
    val structure = typography.structure

    fun structureRole(role: TypeRole, boosted: Boolean): TypeRole {
        val biasUnits = (if (boosted) weights.structureWeightBias else 0) * FONT_WEIGHT_STEP

        return role.copy(
            weight = offsetWeight(role.weight, biasUnits, role.family.isVariableWeightFont()),
            letterSpacing =
                EmValue(
                    (role.letterSpacing.em.toDouble() * weights.structureTrackingScale.toDouble()).toFloat32(),
                ),
        )
    }

    fun contentRole(role: TypeRole): TypeRole = role.copy(
        size = SpValue((role.size.value.toDouble() * weights.contentBodyScale.toDouble()).toFloat32()),
    )

    fun metadataRole(role: TypeRole): TypeRole = role.copy(
        size = SpValue((role.size.value.toDouble() * weights.contentBodyScale.toDouble()).toFloat32()),
    )

    return typography.copy(
        structure =
            StructureType(
                level1 = structureRole(structure.level1, true),
                level2 = structureRole(structure.level2, true),
                level3 = structureRole(structure.level3, false),
                level4 = structureRole(structure.level4, false),
                level5 = structureRole(structure.level5, false),
                level6 = structureRole(structure.level6, false),
            ),
        content =
            ContentType(
                level1 = contentRole(typography.content.level1),
                level2 = contentRole(typography.content.level2),
                level3 = contentRole(typography.content.level3),
                level4 = contentRole(typography.content.level4),
                level5 = contentRole(typography.content.level5),
            ),
        metadata =
            MetadataType(
                level1 = metadataRole(typography.metadata.level1),
                level2 = metadataRole(typography.metadata.level2),
                level3 = metadataRole(typography.metadata.level3),
            ),
    )
}

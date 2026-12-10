package io.github.alph_a07.basis.components.theme.locals

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import io.github.alph_a07.basis.theme.tokens.typography.TypographyTokens
import java.util.Objects

/**
 * Compose [TextStyle] tree derived from the OKLCH [TypographyTokens] at the `BasisTheme`
 * entry boundary.
 *
 * @property structure Title and hierarchy ladder, level 1 largest.
 * @property content Body and readable-text ladder, level 1 largest.
 * @property metadata Caption, label, and helper ladder, level 1 largest.
 */
@Immutable
public class BasisTypographyLocals(
    public val structure: BasisStructureType,
    public val content: BasisContentType,
    public val metadata: BasisMetadataType,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisTypographyLocals &&
            structure == other.structure &&
            content == other.content &&
            metadata == other.metadata

    override fun hashCode(): Int = Objects.hash(structure, content, metadata)
}

/**
 * Compose [TextStyle] counterpart of the structure ladder.
 *
 * @property level1 Largest structure role.
 * @property level2 Second structure role.
 * @property level3 Third structure role.
 * @property level4 Fourth structure role.
 * @property level5 Fifth structure role.
 * @property level6 Smallest structure role.
 */
@Immutable
public class BasisStructureType(
    public val level1: TextStyle,
    public val level2: TextStyle,
    public val level3: TextStyle,
    public val level4: TextStyle,
    public val level5: TextStyle,
    public val level6: TextStyle,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisStructureType &&
            level1 == other.level1 &&
            level2 == other.level2 &&
            level3 == other.level3 &&
            level4 == other.level4 &&
            level5 == other.level5 &&
            level6 == other.level6

    override fun hashCode(): Int = Objects.hash(level1, level2, level3, level4, level5, level6)
}

/**
 * Compose [TextStyle] counterpart of the content ladder.
 *
 * @property level1 Largest content role.
 * @property level2 Second content role.
 * @property level3 Third content role.
 * @property level4 Fourth content role.
 * @property level5 Smallest content role.
 */
@Immutable
public class BasisContentType(
    public val level1: TextStyle,
    public val level2: TextStyle,
    public val level3: TextStyle,
    public val level4: TextStyle,
    public val level5: TextStyle,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisContentType &&
            level1 == other.level1 &&
            level2 == other.level2 &&
            level3 == other.level3 &&
            level4 == other.level4 &&
            level5 == other.level5

    override fun hashCode(): Int = Objects.hash(level1, level2, level3, level4, level5)
}

/**
 * Compose [TextStyle] counterpart of the metadata ladder.
 *
 * @property level1 Largest metadata role.
 * @property level2 Second metadata role.
 * @property level3 Smallest metadata role.
 */
@Immutable
public class BasisMetadataType(
    public val level1: TextStyle,
    public val level2: TextStyle,
    public val level3: TextStyle,
) {
    override fun equals(other: Any?): Boolean =
        other is BasisMetadataType &&
            level1 == other.level1 &&
            level2 == other.level2 &&
            level3 == other.level3

    override fun hashCode(): Int = Objects.hash(level1, level2, level3)
}

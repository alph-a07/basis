package io.github.alph_a07.basis.theme.tokens.typography

import io.github.alph_a07.basis.theme.core.EmValue
import io.github.alph_a07.basis.theme.core.FontWeightValue
import io.github.alph_a07.basis.theme.core.LineHeightValue
import io.github.alph_a07.basis.theme.core.SpValue
import io.github.alph_a07.basis.theme.core.codegen.BasisTokenPathFamily
import io.github.alph_a07.basis.theme.tokens.color.ColorTokens
import kotlinx.serialization.Serializable

/**
 * Role-centric typography tree of composite roles.
 * Structure carries hierarchy, Content carries readable body, Metadata carries captions and labels.
 *
 * @property structure Hierarchy text styles (titles and headings).
 * @property content Readable body text styles.
 * @property metadata Caption, label, and helper text styles.
 */
@BasisTokenPathFamily(prefix = "typography", kind = "typography role")
@Serializable
public data class TypographyTokens(
    public val structure: StructureType,
    public val content: ContentType,
    public val metadata: MetadataType,
)

/**
 * Title and hierarchy ladder, level 1 largest through level 6 smallest.
 *
 * @property level1 Largest title style.
 * @property level2 Title style at level 2.
 * @property level3 Title style at level 3.
 * @property level4 Title style at level 4.
 * @property level5 Title style at level 5.
 * @property level6 Smallest title style.
 */
@Serializable
public data class StructureType(
    public val level1: TypeRole,
    public val level2: TypeRole,
    public val level3: TypeRole,
    public val level4: TypeRole,
    public val level5: TypeRole,
    public val level6: TypeRole,
)

/**
 * Body and readable-text ladder, level 1 largest through level 5 smallest.
 *
 * @property level1 Largest body text style.
 * @property level2 Body text style at level 2.
 * @property level3 Body text style at level 3.
 * @property level4 Body text style at level 4.
 * @property level5 Smallest body text style.
 */
@Serializable
public data class ContentType(
    public val level1: TypeRole,
    public val level2: TypeRole,
    public val level3: TypeRole,
    public val level4: TypeRole,
    public val level5: TypeRole,
)

/**
 * Caption, label, and helper ladder, level 1 largest through level 3 smallest.
 *
 * @property level1 Largest caption style.
 * @property level2 Caption style at level 2.
 * @property level3 Smallest caption style.
 */
@Serializable
public data class MetadataType(
    public val level1: TypeRole,
    public val level2: TypeRole,
    public val level3: TypeRole,
)

/**
 * Composite typographic decision for one role level.
 *
 * @property family Font family selected by the fonts stage.
 * @property size Text size in sp.
 * @property weight Font weight, `1..1000` (hundred-step grid for static families).
 * @property lineHeight Line height multiplier, e.g. `1.25`.
 * @property letterSpacing Letter spacing in em relative to [size].
 * @property color Semantic color reference resolved against [ColorTokens].
 * @property features OpenType feature tags (for example `"tnum"`) applied to this level; empty when unset.
 */
@Serializable
public data class TypeRole(
    public val family: FontFamilyRef,
    public val size: SpValue,
    public val weight: FontWeightValue,
    public val lineHeight: LineHeightValue,
    public val letterSpacing: EmValue,
    public val color: TypeColorRef,
    public val features: Set<String> = emptySet(),
)

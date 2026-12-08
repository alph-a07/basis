package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath

internal fun flattenTypographyOverrides(
    typography: TypographyTokenOverrides,
    map: MutableMap<String, OverrideValue>,
) {
    flattenStructureType(typography.structure, map)
    flattenContentType(typography.content, map)

    flattenMetadataType(typography.metadata, map)
}

internal fun flattenStructureType(
    structure: StructureTypeOverrides?,
    map: MutableMap<String, OverrideValue>,
) {
    structure?.level1?.let { map[TypographyTokenPath.StructureLevel1.path] = OverrideValue.TypographyPatch(it) }
    structure?.level2?.let { map[TypographyTokenPath.StructureLevel2.path] = OverrideValue.TypographyPatch(it) }
    structure?.level3?.let { map[TypographyTokenPath.StructureLevel3.path] = OverrideValue.TypographyPatch(it) }
    structure?.level4?.let { map[TypographyTokenPath.StructureLevel4.path] = OverrideValue.TypographyPatch(it) }
    structure?.level5?.let { map[TypographyTokenPath.StructureLevel5.path] = OverrideValue.TypographyPatch(it) }

    structure?.level6?.let { map[TypographyTokenPath.StructureLevel6.path] = OverrideValue.TypographyPatch(it) }
}

internal fun flattenContentType(
    content: ContentTypeOverrides?,
    map: MutableMap<String, OverrideValue>,
) {
    content?.level1?.let { map[TypographyTokenPath.ContentLevel1.path] = OverrideValue.TypographyPatch(it) }
    content?.level2?.let { map[TypographyTokenPath.ContentLevel2.path] = OverrideValue.TypographyPatch(it) }
    content?.level3?.let { map[TypographyTokenPath.ContentLevel3.path] = OverrideValue.TypographyPatch(it) }
    content?.level4?.let { map[TypographyTokenPath.ContentLevel4.path] = OverrideValue.TypographyPatch(it) }

    content?.level5?.let { map[TypographyTokenPath.ContentLevel5.path] = OverrideValue.TypographyPatch(it) }
}

internal fun flattenMetadataType(
    metadata: MetadataTypeOverrides?,
    map: MutableMap<String, OverrideValue>,
) {
    metadata?.level1?.let { map[TypographyTokenPath.MetadataLevel1.path] = OverrideValue.TypographyPatch(it) }
    metadata?.level2?.let { map[TypographyTokenPath.MetadataLevel2.path] = OverrideValue.TypographyPatch(it) }

    metadata?.level3?.let { map[TypographyTokenPath.MetadataLevel3.path] = OverrideValue.TypographyPatch(it) }
}

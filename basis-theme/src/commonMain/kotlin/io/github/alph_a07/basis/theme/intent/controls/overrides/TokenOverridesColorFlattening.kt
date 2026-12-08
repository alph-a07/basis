package io.github.alph_a07.basis.theme.intent.controls.overrides

import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath

internal fun flattenColorOverrides(
    color: ColorTokenOverrides,
    map: MutableMap<String, OverrideValue>,
) {
    flattenSurfaceColor(color.surface, map)
    flattenContentAndIconColor(color.content, color.icon, map)
    flattenBorderAndSelection(color.border, color.selection, map)

    flattenStatusAndBrandColor(color, map)
}

internal fun flattenSurfaceColor(
    surface: SurfaceColorOverrides?,
    map: MutableMap<String, OverrideValue>,
) {
    surface?.default?.let { map[ColorTokenPath.SurfaceDefault.path] = OverrideValue.Color(it) }
    surface?.elevated?.let { map[ColorTokenPath.SurfaceElevated.path] = OverrideValue.Color(it) }
    surface?.recessed?.let { map[ColorTokenPath.SurfaceRecessed.path] = OverrideValue.Color(it) }

    surface?.inverse?.let { map[ColorTokenPath.SurfaceInverse.path] = OverrideValue.Color(it) }
}

internal fun flattenContentAndIconColor(
    content: ContentColorOverrides?,
    icon: IconColorOverrides?,
    map: MutableMap<String, OverrideValue>,
) {
    content?.default?.let { map[ColorTokenPath.ContentDefault.path] = OverrideValue.Color(it) }
    content?.muted?.let { map[ColorTokenPath.ContentMuted.path] = OverrideValue.Color(it) }
    content?.inverse?.let { map[ColorTokenPath.ContentInverse.path] = OverrideValue.Color(it) }

    icon?.default?.let { map[ColorTokenPath.IconDefault.path] = OverrideValue.Color(it) }
    icon?.muted?.let { map[ColorTokenPath.IconMuted.path] = OverrideValue.Color(it) }

    icon?.inverse?.let { map[ColorTokenPath.IconInverse.path] = OverrideValue.Color(it) }
}

internal fun flattenBorderAndSelection(
    border: BorderColorOverrides?,
    selection: SelectionColorOverrides?,
    map: MutableMap<String, OverrideValue>,
) {
    border?.default?.let { map[ColorTokenPath.BorderDefault.path] = OverrideValue.Color(it) }
    border?.muted?.let { map[ColorTokenPath.BorderMuted.path] = OverrideValue.Color(it) }
    border?.strong?.let { map[ColorTokenPath.BorderStrong.path] = OverrideValue.Color(it) }
    border?.inverse?.let { map[ColorTokenPath.BorderInverse.path] = OverrideValue.Color(it) }

    selection?.surface?.let { map[ColorTokenPath.SelectionSurface.path] = OverrideValue.Color(it) }
    selection?.content?.let { map[ColorTokenPath.SelectionContent.path] = OverrideValue.Color(it) }

    selection?.border?.let { map[ColorTokenPath.SelectionBorder.path] = OverrideValue.Color(it) }
}

internal fun flattenStatusAndBrandColor(
    color: ColorTokenOverrides,
    map: MutableMap<String, OverrideValue>,
) {
    color.focus?.ring?.let { map[ColorTokenPath.FocusRing.path] = OverrideValue.Color(it) }

    color.positive?.surface?.let { map[ColorTokenPath.PositiveSurface.path] = OverrideValue.Color(it) }
    color.negative?.surface?.let { map[ColorTokenPath.NegativeSurface.path] = OverrideValue.Color(it) }
    color.caution?.surface?.let { map[ColorTokenPath.CautionSurface.path] = OverrideValue.Color(it) }
    color.info?.surface?.let { map[ColorTokenPath.InfoSurface.path] = OverrideValue.Color(it) }

    color.brand?.primary?.let { map[ColorTokenPath.BrandPrimary.path] = OverrideValue.Color(it) }
    color.brand?.secondary?.let { map[ColorTokenPath.BrandSecondary.path] = OverrideValue.Color(it) }
    color.brand?.tertiary?.let { map[ColorTokenPath.BrandTertiary.path] = OverrideValue.Color(it) }

    color.brand?.quaternary?.let { map[ColorTokenPath.BrandQuaternary.path] = OverrideValue.Color(it) }
}

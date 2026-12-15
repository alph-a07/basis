package io.github.alph_a07.basis.docs.extract

internal object ReferenceCatalog {

    private const val ANDROID_COMPOSE_DOCS = "https://developer.android.com/reference/kotlin/androidx/compose"
    private const val KOTLIN_STDLIB_DOCS = "https://kotlinlang.org/api/latest/jvm/stdlib"
    private const val BASIS_GITHUB_THEME =
        "https://github.com/alph-a07/basis/blob/main/basis-theme/src/commonMain/kotlin/io/github/alph_a07/basis/theme"

    val internalEntries: List<ReferenceEntryDoc> =
        listOf(
            internalRef("BasisTheme", "/docs/getting-started/quickstart", "BasisTheme ambient provider"),
            internalRef(
                "BasisTheme.minTouchTarget",
                "/docs/modifiers/basis-min-touch-target",
                "BasisTheme.minTouchTarget",
            ),
            internalRef("BasisTheme.colors", "/docs/theming/set-brand", "BasisTheme.colors"),
            internalRef(
                "BasisTheme.colors.surface",
                "/docs/theming/set-brand",
                "BasisTheme.colors.surface",
            ),
            internalRef(
                "BasisTheme.colors.border",
                "/docs/theming/set-brand",
                "BasisTheme.colors.border",
            ),
            internalRef("BasisSurfaceDefaults", "/docs/components/surface", "BasisSurfaceDefaults"),
            internalRef(
                "BasisSurfaceDefaults.shape",
                "/docs/components/surface",
                "BasisSurfaceDefaults.shape",
            ),
            internalRef("SurfaceVariant", "/docs/components/surface", "SurfaceVariant"),
            internalRef(
                "SurfaceVariant.Default",
                "/docs/components/surface",
                "SurfaceVariant.Default",
            ),
            internalRef("BasisIntent", "/docs/intent", "BasisIntent root declaration"),
            internalRef("IdentityIntent", "/docs/intent#identity", "IdentityIntent"),
            internalRef(
                "TypographyIdentity",
                "/docs/intent#identity",
                "TypographyIdentity",
            ),
            internalRef("DesignIntent", "/docs/intent#design", "DesignIntent"),
            internalRef("DesignLanguage", "/docs/intent#design-language", "DesignLanguage"),
            internalRef("DesignLanguage.Tonal", "/docs/intent#design-language", "DesignLanguage.Tonal"),
            internalRef("DesignLanguage.Flat", "/docs/intent#design-language", "DesignLanguage.Flat"),
            internalRef("DesignLanguage.Glass", "/docs/intent#design-language", "DesignLanguage.Glass"),
            internalRef("DesignLanguage.Neo", "/docs/intent#design-language", "DesignLanguage.Neo"),
            internalRef("SupportingColors", "/docs/intent#identity", "SupportingColors"),
            internalRef("NeutralTone", "/docs/intent#identity", "NeutralTone"),
            internalRef("DensityFeel", "/docs/intent#design-density", "DensityFeel"),
            internalRef("RadiusFeel", "/docs/intent#design-radius", "RadiusFeel"),
            internalRef("TypographyFeel", "/docs/intent#design-typography", "TypographyFeel"),
            internalRef("MotionFeel", "/docs/intent#design-motion", "MotionFeel"),
            internalRef("TactileFeel", "/docs/intent#design-tactile", "TactileFeel"),
            internalRef("ControlIntent", "/docs/intent#control", "ControlIntent"),
            internalRef(
                "ConstraintsControl",
                "/docs/intent#control-constraints",
                "ConstraintsControl",
            ),
            internalRef(
                "ConstraintsControl.minTouchTarget",
                "/docs/intent#control-constraints",
                "ConstraintsControl.minTouchTarget",
            ),
            internalRef(
                "ContrastConstraint",
                "/docs/intent#control-constraints",
                "ContrastConstraint",
            ),
            internalRef(
                "TouchTargetConstraint",
                "/docs/intent#control-constraints",
                "TouchTargetConstraint",
            ),
            internalRef("MinMaxLevels", "/docs/intent#control-constraints", "MinMaxLevels"),
            internalRef("MotionConstraint", "/docs/intent#control-constraints", "MotionConstraint"),
            internalRef(
                "TypographyConstraints",
                "/docs/intent#control-constraints",
                "TypographyConstraints",
            ),
            internalRef("ModeControl", "/docs/intent#control-mode", "ModeControl"),
            internalRef("DarkSurfaceStyle", "/docs/intent#control-mode", "DarkSurfaceStyle"),
            internalRef("DarkSurfaceStyle.Tonal", "/docs/intent#control-mode", "DarkSurfaceStyle.Tonal"),
            internalRef("DarkSurfaceStyle.OledBlack", "/docs/intent#control-mode", "DarkSurfaceStyle.OledBlack"),
            internalRef("SurfaceFinish", "/docs/tokens", "SurfaceFinish"),
            internalRef("SurfaceFinish.Solid", "/docs/tokens", "SurfaceFinish.Solid"),
            internalRef("SurfaceFinish.Gradient", "/docs/tokens", "SurfaceFinish.Gradient"),
            internalRef("FontControl", "/docs/intent#control-fonts", "FontControl"),
            internalRef("BrandPresence", "/docs/theming/set-brand", "BrandPresence"),
            internalRef("BrandPresence.Balanced", "/docs/theming/set-brand", "BrandPresence.Balanced"),
            internalRef("Balanced", "/docs/theming/set-brand", "BrandPresence.Balanced"),
            internalRef("ColorSpec", "/docs/theming/set-brand", "ColorSpec"),
            internalRef("ThemeMode", "/docs/theming/dark-mode", "ThemeMode"),
            internalRef("ThemeMode.Light", "/docs/theming/dark-mode", "ThemeMode.Light"),
            internalRef("ThemeMode.Dark", "/docs/theming/dark-mode", "ThemeMode.Dark"),
            internalRef("LocalBasisTheme", "/docs/theming/dark-mode", "LocalBasisTheme composition local"),
            internalRef(
                "SurfaceColors",
                "/docs/theming/dark-mode#3-surface-lightness-steps",
                "SurfaceColors",
            ),
            internalRef(
                "SurfaceColors.inverse",
                "/docs/theming/dark-mode#3-surface-lightness-steps",
                "SurfaceColors.inverse",
            ),
            internalRef(
                "LocalBasisContentColor",
                "/docs/theming/customize-components",
                "LocalBasisContentColor composition local",
            ),
            internalRef("ComponentId", "/docs/theming/customize-components", "ComponentId"),
            internalRef("ComponentId.Surface", "/docs/theming/customize-components", "ComponentId.Surface"),
            internalRef("Treatment", "/docs/theming/customize-components", "Treatment visual archetype"),
            internalRef("Treatment.Fill", "/docs/theming/customize-components", "Treatment.Fill"),
            internalRef("Treatment.Outline", "/docs/theming/customize-components", "Treatment.Outline"),
            internalRef("Treatment.Soft", "/docs/theming/customize-components", "Treatment.Soft"),
            internalRef("Treatment.Ghost", "/docs/theming/customize-components", "Treatment.Ghost"),
            internalRef("Treatment.Inverse", "/docs/theming/customize-components", "Treatment.Inverse"),
            internalRef("ComponentOverrides", "/docs/theming/customize-components", "ComponentOverrides"),
            internalRef("ComponentRule", "/docs/patch-vocabulary", "ComponentRule"),
            internalRef("ComponentStylePatch", "/docs/patch-vocabulary", "ComponentStylePatch"),
            internalRef("VariantId", "/docs/patch-vocabulary", "VariantId"),
            internalRef("StateId", "/docs/intent", "StateId"),
            internalRef("RadiusTokenPath", "/docs/tokens", "RadiusTokenPath"),
            internalRef("ResolvedThemePair", "/docs/theming/check-theme-ci", "ResolvedThemePair"),
            internalRef("ResolutionReport", "/docs/theming/check-theme-ci", "ResolutionReport"),
            internalRef("ReportStatus", "/docs/theming/check-theme-ci", "ReportStatus"),
            internalRef("ReportStatus.Honored", "/docs/theming/check-theme-ci", "ReportStatus.Honored"),
            internalRef("ReportStatus.Modulated", "/docs/theming/check-theme-ci", "ReportStatus.Modulated"),
            internalRef(
                "ReportStatus.OverriddenByConstraint",
                "/docs/theming/check-theme-ci",
                "ReportStatus.OverriddenByConstraint",
            ),
            internalRef("ReportStatus.Rejected", "/docs/theming/check-theme-ci", "ReportStatus.Rejected"),
            internalRef("FontFamilyRegistry", "/docs/intent", "FontFamilyRegistry"),
            internalRef("AssetFont", "/docs/intent", "AssetFont"),
            internalRef("ResourceFont", "/docs/intent", "ResourceFont"),
            internalRef("TokenOverrides", "/docs/theming/customize-components", "TokenOverrides"),
            internalRef("TokenOverrides.paths", "/docs/theming/customize-components", "TokenOverrides.paths"),
            internalRef("OverrideValue", "/docs/theming/customize-components", "OverrideValue"),
            internalRef("OverrideValue.Color", "/docs/theming/customize-components", "OverrideValue.Color"),
            internalRef("ColorTokenPath", "/docs/theming/customize-components", "ColorTokenPath"),
            internalRef(
                "ColorTokenPath.SurfaceDefault",
                "/docs/theming/customize-components",
                "ColorTokenPath.SurfaceDefault",
            ),
            internalRef("TypographyTokenPath", "/docs/theming/customize-components", "TypographyTokenPath"),
            internalRef(
                "basisTouchTarget",
                "/docs/modifiers/basis-min-touch-target",
                "basisMinTouchTarget modifier",
            ),
            internalRef(
                "Modifier.basisTouchTarget",
                "/docs/modifiers/basis-min-touch-target",
                "Modifier.basisMinTouchTarget",
            ),
            internalRef("basisModifier", "/docs/modifiers", "basisModifier root extension"),
            internalRef("Modifier.basisModifier", "/docs/modifiers", "Modifier.basisModifier"),
            internalRef("BasisBackdropState", "/docs/modifiers/basis-backdrop", "BasisBackdropState"),
            internalRef(
                "rememberBasisBackdropState",
                "/docs/modifiers/basis-backdrop",
                "rememberBasisBackdropState",
            ),
            internalRef("LocalBasisBackdrop", "/docs/modifiers/basis-backdrop", "LocalBasisBackdrop"),
        )

    val externalEntries: List<ReferenceEntryDoc> =
        listOf(
            // Basis token specs (GitHub source links until Stage M generates /docs/tokens pages)
            externalRef(
                "BasisTheme.spacing",
                "$BASIS_GITHUB_THEME/tokens/scalars/SpacingTokens.kt",
                "BasisTheme.spacing (SpacingTokens)",
            ),
            externalRef(
                "BasisTheme.radius",
                "$BASIS_GITHUB_THEME/tokens/scalars/RadiusTokens.kt",
                "BasisTheme.radius (RadiusTokens)",
            ),
            externalRef(
                "BasisTheme.depth",
                "$BASIS_GITHUB_THEME/tokens/scalars/DepthTokens.kt",
                "BasisTheme.depth (DepthTokens: level1, level2, level3, level4)",
            ),
            externalRef(
                "BasisTheme.motion",
                "$BASIS_GITHUB_THEME/tokens/motion/MotionTokens.kt",
                "BasisTheme.motion (MotionTokens)",
            ),
            externalRef(
                "DpValue",
                "$BASIS_GITHUB_THEME/core/DpValue.kt",
                "io.github.alph_a07.basis.theme.core.DpValue",
            ),
            externalRef(
                "DepthSpec",
                "$BASIS_GITHUB_THEME/tokens/scalars/DepthTokens.kt",
                "io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec",
            ),
            // Compose Runtime & Graphics & UI
            externalRef(
                "Composable",
                "$ANDROID_COMPOSE_DOCS/runtime/Composable",
                "androidx.compose.runtime.Composable",
            ),
            externalRef("Shape", "$ANDROID_COMPOSE_DOCS/ui/graphics/Shape", "androidx.compose.ui.graphics.Shape"),
            externalRef(
                "RectangleShape",
                "$ANDROID_COMPOSE_DOCS/ui/graphics/RectangleShape",
                "androidx.compose.ui.graphics.RectangleShape",
            ),
            externalRef(
                "CircleShape",
                "$ANDROID_COMPOSE_DOCS/foundation/shape/CircleShape",
                "androidx.compose.foundation.shape.CircleShape",
            ),
            externalRef(
                "RoundedCornerShape",
                "$ANDROID_COMPOSE_DOCS/foundation/shape/RoundedCornerShape",
                "androidx.compose.foundation.shape.RoundedCornerShape",
            ),
            externalRef(
                "TextStyle",
                "$ANDROID_COMPOSE_DOCS/ui/text/TextStyle",
                "androidx.compose.ui.text.TextStyle",
            ),
            externalRef("Color", "$ANDROID_COMPOSE_DOCS/ui/graphics/Color", "androidx.compose.ui.graphics.Color"),
            externalRef(
                "Color.Unspecified",
                "$ANDROID_COMPOSE_DOCS/ui/graphics/Color#Unspecified()",
                "Color.Unspecified",
            ),
            externalRef("Color.Black", "$ANDROID_COMPOSE_DOCS/ui/graphics/Color#Black()", "Color.Black"),
            externalRef("Color.White", "$ANDROID_COMPOSE_DOCS/ui/graphics/Color#White()", "Color.White"),
            externalRef(
                "Color.Transparent",
                "$ANDROID_COMPOSE_DOCS/ui/graphics/Color#Transparent()",
                "Color.Transparent",
            ),
            externalRef(
                "BorderStroke",
                "$ANDROID_COMPOSE_DOCS/foundation/BorderStroke",
                "androidx.compose.foundation.BorderStroke",
            ),
            externalRef("Modifier", "$ANDROID_COMPOSE_DOCS/ui/Modifier", "androidx.compose.ui.Modifier"),
            externalRef(
                "PointerInputModifierNode",
                "$ANDROID_COMPOSE_DOCS/ui/input/PointerInputModifierNode",
                "androidx.compose.ui.input.PointerInputModifierNode",
            ),
            externalRef(
                "PointerInputModifierNode.touchBoundsExpansion",
                "$ANDROID_COMPOSE_DOCS/ui/input/PointerInputModifierNode#touchBoundsExpansion()",
                "PointerInputModifierNode.touchBoundsExpansion",
            ),
            externalRef("Brush", "$ANDROID_COMPOSE_DOCS/ui/graphics/Brush", "androidx.compose.ui.graphics.Brush"),
            externalRef(
                "SolidColor",
                "$ANDROID_COMPOSE_DOCS/ui/graphics/SolidColor",
                "androidx.compose.ui.graphics.SolidColor",
            ),
            // Compose Units
            externalRef("Dp", "$ANDROID_COMPOSE_DOCS/ui/unit/Dp", "androidx.compose.ui.unit.Dp"),
            externalRef("Dp.Unspecified", "$ANDROID_COMPOSE_DOCS/ui/unit/Dp#Unspecified()", "Dp.Unspecified"),
            externalRef("Dp.Hairline", "$ANDROID_COMPOSE_DOCS/ui/unit/Dp#Hairline()", "Dp.Hairline"),
            externalRef("Dp.Infinity", "$ANDROID_COMPOSE_DOCS/ui/unit/Dp#Infinity()", "Dp.Infinity"),
            externalRef("TextUnit", "$ANDROID_COMPOSE_DOCS/ui/unit/TextUnit", "androidx.compose.ui.unit.TextUnit"),
            externalRef(
                "TextUnit.Unspecified",
                "$ANDROID_COMPOSE_DOCS/ui/unit/TextUnit#Unspecified()",
                "TextUnit.Unspecified",
            ),
            // Semantics & Interaction
            externalRef("Role", "$ANDROID_COMPOSE_DOCS/ui/semantics/Role", "androidx.compose.ui.semantics.Role"),
            externalRef(
                "Role.Button",
                "$ANDROID_COMPOSE_DOCS/ui/semantics/Role#Button()",
                "androidx.compose.ui.semantics.Role.Button",
            ),
            externalRef(
                "Role.RadioButton",
                "$ANDROID_COMPOSE_DOCS/ui/semantics/Role#RadioButton()",
                "androidx.compose.ui.semantics.Role.RadioButton",
            ),
            externalRef(
                "Role.Checkbox",
                "$ANDROID_COMPOSE_DOCS/ui/semantics/Role#Checkbox()",
                "androidx.compose.ui.semantics.Role.Checkbox",
            ),
            externalRef(
                "Role.Switch",
                "$ANDROID_COMPOSE_DOCS/ui/semantics/Role#Switch()",
                "androidx.compose.ui.semantics.Role.Switch",
            ),
            externalRef(
                "Role.Tab",
                "$ANDROID_COMPOSE_DOCS/ui/semantics/Role#Tab()",
                "androidx.compose.ui.semantics.Role.Tab",
            ),
            externalRef(
                "Role.Image",
                "$ANDROID_COMPOSE_DOCS/ui/semantics/Role#Image()",
                "androidx.compose.ui.semantics.Role.Image",
            ),
            externalRef(
                "Role.DropdownList",
                "$ANDROID_COMPOSE_DOCS/ui/semantics/Role#DropdownList()",
                "androidx.compose.ui.semantics.Role.DropdownList",
            ),
            externalRef(
                "Role.None",
                "$ANDROID_COMPOSE_DOCS/ui/semantics/Role",
                "androidx.compose.ui.semantics.Role (None / Unassigned)",
            ),
            externalRef(
                "Indication",
                "$ANDROID_COMPOSE_DOCS/foundation/Indication",
                "androidx.compose.foundation.Indication",
            ),
            externalRef("Alignment", "$ANDROID_COMPOSE_DOCS/ui/Alignment", "androidx.compose.ui.Alignment"),
            externalRef(
                "Alignment.Center",
                "$ANDROID_COMPOSE_DOCS/ui/Alignment#Center()",
                "Alignment.Center",
            ),
            externalRef(
                "LayoutDirection",
                "$ANDROID_COMPOSE_DOCS/ui/unit/LayoutDirection",
                "androidx.compose.ui.unit.LayoutDirection",
            ),
            externalRef(
                "ContentDrawScope",
                "$ANDROID_COMPOSE_DOCS/ui/graphics/drawscope/ContentDrawScope",
                "androidx.compose.ui.graphics.drawscope.ContentDrawScope",
            ),
            externalRef(
                "DrawScope",
                "$ANDROID_COMPOSE_DOCS/ui/graphics/drawscope/DrawScope",
                "androidx.compose.ui.graphics.drawscope.DrawScope",
            ),
            externalRef(
                "SemanticsPropertyReceiver",
                "$ANDROID_COMPOSE_DOCS/ui/semantics/SemanticsPropertyReceiver",
                "androidx.compose.ui.semantics.SemanticsPropertyReceiver",
            ),
            externalRef(
                "InteractionSource",
                "$ANDROID_COMPOSE_DOCS/foundation/interaction/InteractionSource",
                "androidx.compose.foundation.interaction.InteractionSource",
            ),
            externalRef(
                "MutableInteractionSource",
                "$ANDROID_COMPOSE_DOCS/foundation/interaction/MutableInteractionSource",
                "androidx.compose.foundation.interaction.MutableInteractionSource",
            ),
            // Kotlin Standard Library
            externalRef("Int", "$KOTLIN_STDLIB_DOCS/kotlin/-int/", "kotlin.Int"),
            externalRef("Float", "$KOTLIN_STDLIB_DOCS/kotlin/-float/", "kotlin.Float"),
            externalRef("Double", "$KOTLIN_STDLIB_DOCS/kotlin/-double/", "kotlin.Double"),
            externalRef("Long", "$KOTLIN_STDLIB_DOCS/kotlin/-long/", "kotlin.Long"),
            externalRef("Boolean", "$KOTLIN_STDLIB_DOCS/kotlin/-boolean/", "kotlin.Boolean"),
            externalRef("String", "$KOTLIN_STDLIB_DOCS/kotlin/-string/", "kotlin.String"),
            externalRef("Unit", "$KOTLIN_STDLIB_DOCS/kotlin/-unit/", "kotlin.Unit"),
            externalRef("List", "$KOTLIN_STDLIB_DOCS/kotlin.collections/-list/", "kotlin.collections.List"),
            externalRef("Set", "$KOTLIN_STDLIB_DOCS/kotlin.collections/-set/", "kotlin.collections.Set"),
            externalRef("Map", "$KOTLIN_STDLIB_DOCS/kotlin.collections/-map/", "kotlin.collections.Map"),
            externalRef(
                "emptyList",
                "$KOTLIN_STDLIB_DOCS/kotlin.collections/empty-list.html",
                "kotlin.collections.emptyList",
            ),
            externalRef(
                "emptyMap",
                "$KOTLIN_STDLIB_DOCS/kotlin.collections/empty-map.html",
                "kotlin.collections.emptyMap",
            ),
            externalRef(
                "setOf",
                "$KOTLIN_STDLIB_DOCS/kotlin.collections/set-of.html",
                "kotlin.collections.setOf",
            ),
        )

    private fun internalRef(
        symbol: String,
        href: String,
        title: String,
    ): ReferenceEntryDoc =
        ReferenceEntryDoc(
            symbol = symbol,
            kind = ReferenceKind.Internal,
            href = href,
            title = title,
        )

    private fun externalRef(
        symbol: String,
        href: String,
        title: String,
    ): ReferenceEntryDoc =
        ReferenceEntryDoc(
            symbol = symbol,
            kind = ReferenceKind.External,
            href = href,
            title = title,
        )
}

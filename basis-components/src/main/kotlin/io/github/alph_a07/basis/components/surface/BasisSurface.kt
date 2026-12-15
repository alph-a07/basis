package io.github.alph_a07.basis.components.surface

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import io.github.alph_a07.basis.components.annotation.BasisComponentDoc
import io.github.alph_a07.basis.components.modifiers.LocalBasisBackdrop
import io.github.alph_a07.basis.components.modifiers.rememberBasisBackdropState
import io.github.alph_a07.basis.components.theme.BasisTheme
import io.github.alph_a07.basis.components.theme.conversion.toColor
import io.github.alph_a07.basis.components.theme.conversion.toDp
import io.github.alph_a07.basis.components.theme.locals.LocalBasisBackdropColor
import io.github.alph_a07.basis.components.theme.locals.LocalBasisContentColor
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish

/**
 * Renders a foundational surface container with semantic presentation styling.
 *
 * Styling comes entirely from the pre-resolved component table compiled during theme
 * resolution (variant defaults included); this composable never re-runs rule resolution
 * and accepts no per-instance styling parameters. The one exception is [language],
 * which consumers may set per instance; it overrides the patch and global intent
 * language for this surface only.
 *
 * @param modifier Composable [Modifier] applied to the outer container. Modifiers compose
 * around the surface in standard order; interaction modifiers wrap externally.
 * @param variant Semantic presentation variant defining surface and content styling.
 * @param language Design language override for this instance, or null to inherit the
 * resolved style's language.
 * @param content Composable slot hosted within the surface container.
 */
@BasisComponentDoc(
    id = "surface",
    family = "Foundation",
    role = "None",
    minTouchTargetDp = 0,
    respectsReducedMotion = true,
    quickStartSample =
        "BasisSurface(\n" +
            "    variant = SurfaceVariant.Elevated,\n" +
            ") {\n" +
            "    BasicText(\"Elevated Surface\")\n" +
            "}",
    states = [StateId.Default],
)
@Composable
public fun BasisSurface(
    modifier: Modifier = Modifier,
    variant: SurfaceVariant = SurfaceVariant.Default,
    language: DesignLanguage? = null,
    content: @Composable () -> Unit,
) {
    val setup = resolveSurfaceSetup(variant = variant, language = language)
    val backdropProvider = setup.nodeParams.ownBackdropState ?: setup.nodeParams.backdropState

    CompositionLocalProvider(
        LocalBasisContentColor provides setup.effectiveContentColor,
        LocalBasisBackdropColor provides setup.effectiveBackdrop,
        LocalBasisBackdrop provides backdropProvider,
    ) {
        Box(
            modifier = modifier.basisSurfaceNode(setup.nodeParams),
            propagateMinConstraints = false,
        ) {
            content()
        }
    }
}

private data class SurfaceSetup(
    val effectiveContentColor: Color,
    val effectiveBackdrop: Color,
    val nodeParams: BasisSurfaceNodeParams,
)

@Composable
private fun resolveSurfaceSetup(
    variant: SurfaceVariant,
    language: DesignLanguage?,
): SurfaceSetup {
    val components = BasisTheme.components
    val colors = BasisTheme.colors
    val resolvedStyle = remember(variant, components) { components.lookup(ComponentId.Surface, variant) }
    val resolvedLanguage = language ?: resolvedStyle?.language ?: DesignLanguage.Tonal
    val surfaceColor = resolvedStyle?.surface?.toColor() ?: colors.surface.default
    val isDark = colors.surface.default.luminance() < DARK_SURFACE_LUMINANCE_THRESHOLD
    val parentBackdrop = LocalBasisBackdropColor.current.takeIf { it.isSpecified } ?: colors.surface.default
    val glassSurfaceColor = resolveGlassSurfaceColor(resolvedLanguage, isDark, colors.surface.elevated)
    val finish = resolvedStyle?.finish
    val effectiveContentColor =
        resolveEffectiveContentColor(
            ContentColorInputs(
                language = resolvedLanguage,
                glassSurfaceColor = glassSurfaceColor,
                finish = finish,
                backdrop = parentBackdrop,
                resolvedContent = resolvedStyle?.content?.toColor() ?: colors.content.default,
                inverseContent = colors.content.inverse,
                defaultContent = colors.content.default,
            ),
        )
    val border =
        resolveBorderSelection(
            styleBorder = resolvedStyle?.border?.toColor(),
            styleBorderWidth = resolvedStyle?.borderWidth?.toDp(),
            language = resolvedLanguage,
            flatBorder = colors.border.default,
            neoBorderContent = effectiveContentColor,
        )
    val ownBackdropState =
        if (finish is SurfaceFinish.Gradient && resolvedLanguage !is DesignLanguage.Glass) {
            rememberBasisBackdropState()
        } else {
            null
        }

    return SurfaceSetup(
        effectiveContentColor = effectiveContentColor,
        effectiveBackdrop = resolveEffectiveBackdrop(resolvedLanguage, parentBackdrop, glassSurfaceColor, surfaceColor),
        nodeParams =
            BasisSurfaceNodeParams(
                radius = resolvedStyle?.radius?.toDp() ?: BasisTheme.radius.level2.toDp(),
                fillColor = surfaceColor,
                glassSurfaceColor = glassSurfaceColor,
                isDark = isDark,
                finish = finish,
                depth = resolvedStyle?.depth,
                language = resolvedLanguage,
                borderColor = border.color,
                borderWidth = border.width,
                backdropState = LocalBasisBackdrop.current,
                ownBackdropState = ownBackdropState,
            ),
    )
}

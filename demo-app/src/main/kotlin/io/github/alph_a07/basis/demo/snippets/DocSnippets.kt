package io.github.alph_a07.basis.demo.snippets

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import io.github.alph_a07.basis.components.modifiers.basisClickable
import io.github.alph_a07.basis.components.surface.BasisSurface
import io.github.alph_a07.basis.components.surface.SurfaceVariant
import io.github.alph_a07.basis.components.theme.BasisTheme
import io.github.alph_a07.basis.components.theme.conversion.toDp
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.BrandPresence
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.DensityFeel
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.intent.TypographyFeel
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.resolve
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath

// region quickstart_button

/** Displays a brand-filled sample button composed from theme tokens and the shared click interaction. */
@Composable
public fun BasisButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(BasisTheme.radius.level2.toDp()))
                .background(BasisTheme.colors.brand.primary)
                .basisClickable(onClick = onClick)
                .padding(
                    horizontal = BasisTheme.spacing.level4.toDp(),
                    vertical = BasisTheme.spacing.level2.toDp(),
                ),
    ) {
        content()
    }
}
// endregion quickstart_button

// region quickstart_app

/** Displays the quickstart sample with a themed welcome surface and call-to-action button. */
@Composable
public fun QuickstartApp() {
    BasisTheme {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(BasisTheme.spacing.level4.toDp()),
        ) {
            BasisSurface(variant = SurfaceVariant.Elevated) {
                Box(modifier = Modifier.padding(BasisTheme.spacing.level3.toDp())) {
                    BasicText(
                        text = "Welcome to Basis",
                        style = BasisTheme.typography.content.level1,
                    )
                }
            }

            BasisButton(
                onClick = { /* trigger action */ },
                modifier = Modifier.padding(top = BasisTheme.spacing.level3.toDp()),
            ) {
                BasicText(
                    text = "Get Started",
                    style = BasisTheme.typography.content.level1.copy(color = BasisTheme.colors.surface.default),
                )
            }
        }
    }
}
// endregion quickstart_app

// region set_brand_intent

/** Sample intent with a balanced blue brand identity. */
public val BrandIntent: BasisIntent =
    BasisIntent(
        identity =
            IdentityIntent(
                brandColor = ColorSpec.Hex("#0284C7"),
                presence = BrandPresence.Balanced,
            ),
    )
// endregion set_brand_intent

// region design_intent

/** Sample intent combining a blue brand identity with compact density and restrained typography. */
public val FullAppIntent: BasisIntent =
    BasisIntent(
        identity =
            IdentityIntent(
                brandColor = ColorSpec.Hex("#0284C7"),
            ),
        design =
            DesignIntent(
                density = DensityFeel.Compact,
                typography = TypographyFeel.Restrained,
            ),
    )
// endregion design_intent

// region support_dark_mode

/** Displays a surface that follows the system dark-mode setting. */
@Composable
public fun DarkModeApp() {
    // Defaults to isSystemInDarkTheme(), adapting to Android device settings
    BasisTheme(useDarkTheme = isSystemInDarkTheme()) {
        BasisSurface(modifier = Modifier.fillMaxSize()) {
            BasicText(
                text = "Adapts automatically to system dark mode",
                style = BasisTheme.typography.content.level1,
            )
        }
    }
}
// endregion support_dark_mode

// region dark_mode_user_setting

/** User-selectable theme mode for pinned or system light/dark rendering. */
public enum class AppThemeMode {
    /** Always renders the light tree. */
    Light,

    /** Always renders the dark tree. */
    Dark,

    /** Follows the system dark-mode setting. */
    System,
}

/** Displays a surface themed by the user-selected [AppThemeMode]. */
@Composable
public fun UserSettingThemedApp(userSetting: AppThemeMode) {
    val isDark =
        when (userSetting) {
            AppThemeMode.Light -> false
            AppThemeMode.Dark -> true
            AppThemeMode.System -> isSystemInDarkTheme()
        }

    BasisTheme(useDarkTheme = isDark) {
        BasisSurface(modifier = Modifier.fillMaxSize()) {
            BasicText(
                text = "Follows user preference setting",
                style = BasisTheme.typography.content.level1,
            )
        }
    }
}
// endregion dark_mode_user_setting

// region dark_mode_pinned

/** Displays a surface pinned to the dark tree regardless of the system setting. */
@Composable
public fun PinnedDarkModeApp() {
    // Pin UI to dark mode regardless of device settings
    BasisTheme(useDarkTheme = true) {
        BasisSurface(modifier = Modifier.fillMaxSize()) {
            BasicText(
                text = "Always rendered with dark surface tokens",
                style = BasisTheme.typography.content.level1,
            )
        }
    }
}
// endregion dark_mode_pinned

// region customize_components

/** Sample intent overriding the surface component radius through a component rule. */
public val CustomInteractiveIntent: BasisIntent =
    BasisIntent(
        control =
            ControlIntent(
                components =
                    ComponentOverrides(
                        rules =
                            listOf(
                                ComponentRule(
                                    component = ComponentId.Surface,
                                    patch = ComponentStylePatch(radius = RadiusTokenPath.Level2),
                                ),
                            ),
                    ),
            ),
    )
// endregion customize_components

// region check_theme_ci

/** Resolves a sample brand intent and fails when the report contains rejected or constraint-overridden entries. */
public fun verifyThemeInCi() {
    val brandIntent =
        BasisIntent(
            identity =
                IdentityIntent(
                    brandColor = ColorSpec.Hex("#0284C7"),
                    presence = BrandPresence.Balanced,
                ),
        )

    val result = resolve(brandIntent)
    val entries = result.report.entries

    // Strict policy: fail on any rejected intent values
    val rejected = entries.filter { it.status == ReportStatus.Rejected }

    check(rejected.isEmpty()) {
        "Theme intent contains ${rejected.size} rejected inputs: " +
            rejected.joinToString { "${it.path}: ${it.message}" }
    }

    // Optional policy: verify or fail on constraint-overridden values
    val overridden = entries.filter { it.status == ReportStatus.OverriddenByConstraint }

    check(overridden.isEmpty()) {
        "Theme intent contains ${overridden.size} values modified by constraints: " +
            overridden.joinToString { "${it.path}: ${it.message}" }
    }
}
// endregion check_theme_ci

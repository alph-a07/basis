package io.github.alph_a07.basis.components.theme

import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alph_a07.basis.components.modifiers.createBasisIndication
import io.github.alph_a07.basis.components.theme.BasisTheme.colors
import io.github.alph_a07.basis.components.theme.BasisTheme.typography
import io.github.alph_a07.basis.components.theme.conversion.toBasisColorLocals
import io.github.alph_a07.basis.components.theme.conversion.toBasisMotionLocals
import io.github.alph_a07.basis.components.theme.conversion.toBasisTypographyLocals
import io.github.alph_a07.basis.components.theme.conversion.toDp
import io.github.alph_a07.basis.components.theme.font.FontFamilyRegistry
import io.github.alph_a07.basis.components.theme.locals.BasisColorLocals
import io.github.alph_a07.basis.components.theme.locals.BasisComponentLocals
import io.github.alph_a07.basis.components.theme.locals.BasisMotionLocals
import io.github.alph_a07.basis.components.theme.locals.BasisTypographyLocals
import io.github.alph_a07.basis.components.theme.locals.LocalBasisDiagnostics
import io.github.alph_a07.basis.components.theme.locals.LocalBasisTheme
import io.github.alph_a07.basis.theme.intent.BasisEnvironment
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.resolution.report.ResolutionReport
import io.github.alph_a07.basis.theme.resolution.resolve
import io.github.alph_a07.basis.theme.tokens.color.StateAlphas
import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import io.github.alph_a07.basis.theme.tokens.core.ResolvedThemePair
import io.github.alph_a07.basis.theme.tokens.scalars.BorderWidthTokens
import io.github.alph_a07.basis.theme.tokens.scalars.DepthTokens
import io.github.alph_a07.basis.theme.tokens.scalars.RadiusTokens
import io.github.alph_a07.basis.theme.tokens.scalars.SizeTokens
import io.github.alph_a07.basis.theme.tokens.scalars.SpacingTokens
import io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef

/**
 * Ambient theme gate — all Basis components must be used within a `BasisTheme` block.
 *
 * ```kotlin
 * val pair = remember(intent) { resolve(intent) }
 * val theme = if (isSystemInDarkTheme()) pair.dark ?: pair.light!! else pair.light ?: pair.dark!!
 *
 * BasisTheme(theme = theme, report = pair.report) {
 *     // Basis components + app UI
 * }
 * ```
 *
 * Custom fonts must be registered in [fontRegistry] before entering this block; an unregistered
 * [FontFamilyRef.Custom] key will throw at theme construction time. Catalog Google Fonts are
 * resolved and downloaded automatically using [FontFamilyRegistry.Default].
 *
 * Component styles and hard constraints are read from the resolved theme itself
 * ([ResolvedTheme.components] / [ResolvedTheme.constraints]); they are never accepted as
 * split-brain parameters here. Resolution diagnostics are exposed only through the explicit
 * diagnostics local, never through the render ambient.
 *
 * ### Nested themes
 * When a BasisTheme is nested inside an existing `BasisTheme` block, the nested block
 * completely replaces the ambient for its composable subtree. There is no implicit blending
 * or merging of the outer and inner themes or their underlying intents. This allows
 * localized mode overrides (such as a dark card inside a light screen), branded feature
 * sections, or isolated component previews.
 *
 * @param theme The resolved single-mode theme tree.
 * @param fontRegistry Registry mapping font references to Compose font families. Defaults to
 * [FontFamilyRegistry.Default].
 * @param report Optional resolution diagnostics; forwarded to the diagnostics local for
 * advanced consumers, never required for normal component use.
 * @param content Composable subtree under the theme ambient.
 */
@Composable
public fun BasisTheme(
    theme: ResolvedTheme,
    fontRegistry: FontFamilyRegistry = FontFamilyRegistry.Default,
    report: ResolutionReport? = null,
    content: @Composable () -> Unit,
) {
    val ambient = remember(theme, fontRegistry) { buildAmbient(theme, fontRegistry) }
    val diagnostics = remember(theme, report) { BasisDiagnostics(theme = theme, report = report) }

    CompositionLocalProvider(
        LocalBasisTheme provides ambient,
        LocalBasisDiagnostics provides diagnostics,
        LocalIndication provides remember { createBasisIndication() },
        content = content,
    )
}

/**
 * Convenience overload that accepts a pre-resolved [ResolvedThemePair] and selects the tree for
 * [useDarkTheme].
 *
 * Supports single-mode and dual-mode resolution targets. If only one mode was requested and
 * generated (for example, light-only or dark-only), this falls back to the available tree
 * regardless of [useDarkTheme].
 *
 * @param pair Resolved light and dark pair.
 * @param useDarkTheme Whether to select the dark tree; defaults to [isSystemInDarkTheme].
 * @param fontRegistry Registry mapping font references to Compose font families. Defaults to
 * [FontFamilyRegistry.Default].
 * @param content Composable subtree under the theme ambient.
 */
@Composable
public fun BasisTheme(
    pair: ResolvedThemePair,
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    fontRegistry: FontFamilyRegistry = FontFamilyRegistry.Default,
    content: @Composable () -> Unit,
) {
    val theme = selectTheme(pair, useDarkTheme)

    BasisTheme(
        theme = theme,
        fontRegistry = fontRegistry,
        report = pair.report,
        content = content,
    )
}

/**
 * Convenience overload that runs [resolve] on [intent], selects the tree for [useDarkTheme],
 * and provides the ambient.
 *
 * The resolved pair is remembered across recompositions for the same [intent] instance.
 * Supports single-mode and dual-mode intent configurations.
 *
 * @param intent Design intent; defaults to empty [BasisIntent] which yields a coherent
 * default theme.
 * @param useDarkTheme Whether to select the dark tree; defaults to [isSystemInDarkTheme].
 * Ignored when [environment] is supplied explicitly; the environment's dark-theme flag then
 * selects the tree.
 * @param environment Host environment for resolution; when null, the system environment is
 * read from the current configuration and density.
 * @param fontRegistry Registry mapping font references to Compose font families. Defaults to
 * [FontFamilyRegistry.Default].
 * @param content Composable subtree under the theme ambient.
 */
@Composable
public fun BasisTheme(
    intent: BasisIntent = BasisIntent(),
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    environment: BasisEnvironment? = null,
    fontRegistry: FontFamilyRegistry = FontFamilyRegistry.Default,
    content: @Composable () -> Unit,
) {
    val resolvedEnvironment = environment ?: systemEnvironment()
    val pair = remember(intent, resolvedEnvironment) { resolve(intent, resolvedEnvironment) }

    BasisTheme(
        pair = pair,
        useDarkTheme = if (environment != null) resolvedEnvironment.darkTheme else useDarkTheme,
        fontRegistry = fontRegistry,
        content = content,
    )
}

/**
 * Reads the host [BasisEnvironment] from the current Android configuration and density.
 *
 * High contrast requires API 36; below it the flag stays `false`. Reduced motion follows the
 * animator duration scale setting (`0` means animations are disabled by the host).
 */
@Composable
private fun systemEnvironment(): BasisEnvironment {
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val resolver = context.contentResolver
    val accessibility = context.getSystemService(AccessibilityManager::class.java)

    val darkTheme =
        configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
    val highContrast =
        Build.VERSION.SDK_INT >= HIGH_CONTRAST_TEXT_API && accessibility?.isHighContrastTextEnabled == true
    val animatorScale = Settings.Global.getString(resolver, Settings.Global.ANIMATOR_DURATION_SCALE)
    val reducedMotion = animatorScale?.toFloatOrNull() == 0f

    return BasisEnvironment(
        darkTheme = darkTheme,
        highContrast = highContrast,
        fontScale = LocalDensity.current.fontScale,
        reducedMotion = reducedMotion,
        dynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    )
}

/**
 * Accessor object for reading theme values inside a `BasisTheme` block.
 *
 * Every property calls [requireAmbient] internally, so reading any value outside a
 * `BasisTheme` block throws [IllegalStateException] immediately with a descriptive message.
 *
 * ```kotlin
 * val surfaceColor = BasisTheme.colors.surface.default  // Compose Color
 * val bodyStyle = BasisTheme.typography.content.level2 // TextStyle
 * ```
 */
public object BasisTheme {

    /**
     * Full render ambient for the current subtree: stable theme values only, no diagnostics.
     *
     * Prefer the typed accessors ([colors], [typography], etc.) for normal component work.
     */
    public val current: BasisThemeAmbient
        @Composable @ReadOnlyComposable
        get() = requireAmbient()

    /** Compose-ready color locals. */
    public val colors: BasisColorLocals
        @Composable @ReadOnlyComposable
        get() = requireAmbient().colors

    /** Compose-ready typography locals. */
    public val typography: BasisTypographyLocals
        @Composable @ReadOnlyComposable
        get() = requireAmbient().typography

    /** Spacing ladder. */
    public val spacing: SpacingTokens
        @Composable @ReadOnlyComposable
        get() = requireAmbient().spacing

    /** Corner radius ladder. */
    public val radius: RadiusTokens
        @Composable @ReadOnlyComposable
        get() = requireAmbient().radius

    /** Elevation and shadow ladder. */
    public val depth: DepthTokens
        @Composable @ReadOnlyComposable
        get() = requireAmbient().depth

    /** Icon, avatar, control, and dot size ladders. */
    public val size: SizeTokens
        @Composable @ReadOnlyComposable
        get() = requireAmbient().size

    /** Compose animation-spec counterparts of semantic motion purposes. */
    public val motion: BasisMotionLocals
        @Composable @ReadOnlyComposable
        get() = requireAmbient().motion

    /** Interaction state layer opacities. */
    public val stateAlphas: StateAlphas
        @Composable @ReadOnlyComposable
        get() = requireAmbient().stateAlphas

    /** Border stroke width ladder. */
    public val borderWidth: BorderWidthTokens
        @Composable @ReadOnlyComposable
        get() = requireAmbient().borderWidth

    /** Pre-resolved component styles compiled during resolution. */
    public val components: BasisComponentLocals
        @Composable @ReadOnlyComposable
        get() = requireAmbient().components

    /** Hard constraints the resolved theme was enforced under. */
    public val constraints: ConstraintsControl
        @Composable @ReadOnlyComposable
        get() = requireAmbient().constraints

    /**
     * Minimum accessible touch target dimension resolved from theme constraints.
     *
     * Resolves to the resolved theme's touch-target constraint when configured, falling
     * back to 48.dp.
     */
    public val minTouchTarget: Dp
        @Composable @ReadOnlyComposable
        get() = requireAmbient().constraints.minTouchTarget?.minSize?.toDp() ?: DEFAULT_MIN_TOUCH_TARGET_DP

    /**
     * Diagnostics for the current subtree, or null outside a `BasisTheme` block.
     *
     * Normal component implementations must not depend on diagnostics; read them explicitly
     * through [LocalBasisDiagnostics] instead.
     */
    public val diagnostics: BasisDiagnostics?
        @Composable @ReadOnlyComposable
        get() = LocalBasisDiagnostics.current

    /** Registry mapping font references to Compose font families. */
    public val fontRegistry: FontFamilyRegistry
        @Composable @ReadOnlyComposable
        get() = requireAmbient().fontRegistry
}

/**
 * Returns the current [BasisThemeAmbient] or throws [IllegalStateException] when called
 * outside a `BasisTheme` block.
 *
 * Every public Basis component calls this (directly or through [BasisTheme] accessors) so
 * the error surfaces at the first composable read, not at a silent default.
 */
@Composable
@ReadOnlyComposable
internal fun requireAmbient(): BasisThemeAmbient =
    LocalBasisTheme.current
        ?: error("Basis components must be used within BasisTheme { … }")

private fun buildAmbient(
    theme: ResolvedTheme,
    fontRegistry: FontFamilyRegistry,
): BasisThemeAmbient {
    val colors = theme.color.toBasisColorLocals()

    return BasisThemeAmbient(
        colors = colors,
        typography = theme.typography.toBasisTypographyLocals(colors, fontRegistry),
        spacing = theme.spacing,
        radius = theme.radius,
        depth = theme.depth,
        size = theme.size,
        motion = theme.motion.toBasisMotionLocals(),
        components = BasisComponentLocals(theme.components),
        constraints = theme.constraints,
        fontRegistry = fontRegistry,
        stateAlphas = theme.stateAlphas,
        borderWidth = theme.borderWidth,
    )
}

private fun selectTheme(pair: ResolvedThemePair, useDarkTheme: Boolean): ResolvedTheme =
    (if (useDarkTheme) pair.dark ?: pair.light else pair.light ?: pair.dark)
        ?: error("ResolvedThemePair requires at least one mode.")

private val DEFAULT_MIN_TOUCH_TARGET_DP: Dp = 48.dp

/** API level that added `AccessibilityManager.isHighContrastTextEnabled`. */
private const val HIGH_CONTRAST_TEXT_API: Int = 36

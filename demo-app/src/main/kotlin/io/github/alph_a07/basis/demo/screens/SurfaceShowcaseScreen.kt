package io.github.alph_a07.basis.demo.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.alph_a07.basis.components.surface.BasisSurface
import io.github.alph_a07.basis.components.surface.SurfaceVariant
import io.github.alph_a07.basis.components.theme.BasisTheme
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.GradientDirection
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.OklchStop
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage
import io.github.alph_a07.basis.theme.tokens.scalars.SurfaceFinish

/** Scrollable surface showcase: Way 1 semantic matrix + Way 2 design-language emulation. */
@Composable
public fun SurfaceShowcaseScreen() {
    BasisSurface(
        modifier = Modifier.fillMaxSize(),
        variant = SurfaceVariant.Recessed,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item { Header("Variants x Languages") }
            for (variant in SurfaceVariant.entries) {
                item(key = "vt-$variant") {
                    VariantLanguagesGroup(variant)
                }
            }

            item { Header("Glass over backdrops") }
            item { GlassBackdropsSection() }

            item { Header("Depth ladder (Elevated)") }
            item { DepthLadderSection() }

            item { Header("Gradient finish") }
            item { GradientFinishSection() }

            item { Header("Global language (Neo theme-wide)") }
            item { GlobalNeoSection() }

            item { Header("Perf grid (120 surfaces)") }
            items(20) { row -> PerfGridRow(row) }

            item { Header("Design-language emulation") }
            item { DesignLanguageEmulationSection() }

            item { Box(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun VariantLanguagesGroup(variant: SurfaceVariant) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (language in LANGUAGES) {
            BasisSurface(
                modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp),
                variant = variant,
                language = language,
            ) {
                Label("${variant.name} - ${language?.let { it::class.simpleName } ?: "Tonal"}")
            }
        }
    }
}

@Composable
private fun GlassBackdropsSection() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BackdropPanel(Color(0xFF1D3557)) { NestedGlass("Glass on navy") }
        BackdropPanel(Color(0xFFFF8C42)) { NestedGlass("Glass on orange") }
        BackdropPanel(Color(0xFF1F2229)) { NestedGlass("Glass on near-black") }

        BackdropPanel(Color(0xFF7A4FA3)) { NestedGlass("Glass on purple") }
    }
}

@Composable
private fun DepthLadderSection() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (level in 1..4) {
            val intent =
                remember(level) {
                    BasisIntent(
                        identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                        control =
                            ControlIntent(
                                components =
                                    ComponentOverrides(
                                        rules =
                                            listOf(
                                                ComponentRule(
                                                    component = ComponentId.Surface,
                                                    patch =
                                                        ComponentStylePatch(
                                                            depth =
                                                                when (level) {
                                                                    1 -> DepthTokenPath.Level1
                                                                    2 -> DepthTokenPath.Level2
                                                                    3 -> DepthTokenPath.Level3
                                                                    else -> DepthTokenPath.Level4
                                                                },
                                                        ),
                                                ),
                                            ),
                                    ),
                            ),
                    )
                }

            BasisTheme(intent = intent) {
                BasisSurface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                    variant = SurfaceVariant.Elevated,
                ) {
                    Label("Depth L$level")
                }
            }
        }
    }
}

@Composable
private fun GradientFinishSection() {
    val gradientIntent =
        remember {
            BasisIntent(
                identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")),
                control =
                    ControlIntent(
                        components =
                            ComponentOverrides(
                                rules =
                                    listOf(
                                        ComponentRule(
                                            component = ComponentId.Surface,
                                            patch =
                                                ComponentStylePatch(
                                                    finish =
                                                        SurfaceFinish.Gradient(
                                                            stops =
                                                                listOf(
                                                                    OklchStop(Oklch(0.55f, 0.18f, 285f), 0f),
                                                                    OklchStop(Oklch(0.65f, 0.15f, 200f), 0.55f),
                                                                    OklchStop(Oklch(0.75f, 0.12f, 160f), 1f),
                                                                ),
                                                            direction = GradientDirection.Vertical,
                                                        ),
                                                ),
                                        ),
                                    ),
                            ),
                    ),
            )
        }

    BasisTheme(intent = gradientIntent) {
        BasisSurface(modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp)) {
            Label("Gradient finish surface")
        }
    }
}

@Composable
private fun GlobalNeoSection() {
    val neoIntent = remember { BasisIntent(design = DesignIntent(language = DesignLanguage.Neo)) }

    BasisTheme(intent = neoIntent) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (variant in SurfaceVariant.entries) {
                BasisSurface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                    variant = variant,
                ) {
                    Label(variant.name)
                }
            }
        }
    }
}

private val LANGUAGES: List<DesignLanguage?> =
    listOf(
        null,
        DesignLanguage.Flat,
        DesignLanguage.Neo,
        AUTO_GLASS_GRID,
    )

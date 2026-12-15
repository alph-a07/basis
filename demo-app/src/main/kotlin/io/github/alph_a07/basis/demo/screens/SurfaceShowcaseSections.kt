package io.github.alph_a07.basis.demo.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alph_a07.basis.components.modifiers.LocalBasisBackdrop
import io.github.alph_a07.basis.components.modifiers.basisBackdrop
import io.github.alph_a07.basis.components.modifiers.rememberBasisBackdropState
import io.github.alph_a07.basis.components.surface.BasisSurface
import io.github.alph_a07.basis.components.surface.SurfaceVariant
import io.github.alph_a07.basis.components.theme.BasisTheme
import io.github.alph_a07.basis.components.theme.conversion.toDp
import io.github.alph_a07.basis.components.theme.locals.LocalBasisBackdropColor
import io.github.alph_a07.basis.components.theme.locals.LocalBasisContentColor
import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.DesignIntent
import io.github.alph_a07.basis.theme.intent.IdentityIntent
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage

@Composable
internal fun Header(text: String) {
    BasicText(text = text, style = BasisTheme.typography.structure.level3)
}

@Composable
internal fun Label(
    text: String,
    contentPadding: Dp = 20.dp,
) {
    val contentColor = LocalBasisContentColor.current
    val style: TextStyle = BasisTheme.typography.content.level2

    Box(modifier = Modifier.padding(contentPadding)) {
        BasicText(text = text, style = style.copy(color = contentColor))
    }
}

@Composable
internal fun BackdropPanel(
    color: Color,
    content: @Composable () -> Unit,
) {
    val backdropState = rememberBasisBackdropState()
    val cornerShape = RoundedCornerShape(BasisTheme.radius.level2.toDp())

    CompositionLocalProvider(
        LocalBasisBackdropColor provides color,
        LocalBasisBackdrop provides backdropState,
    ) {
        Box(modifier = Modifier.fillMaxWidth().clip(cornerShape)) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .basisBackdrop(backdropState)
                        .background(
                            Brush.horizontalGradient(
                                listOf(color, color.copy(alpha = 0.72f), color),
                            ),
                        ),
            ) {
                BackdropOrbsCanvas()
            }

            Box(modifier = Modifier.padding(20.dp)) { content() }
        }
    }
}

@Composable
internal fun NestedGlass(label: String) {
    BasisSurface(
        modifier = Modifier.width(300.dp),
        language = AUTO_GLASS_CARD,
    ) {
        BasisSurface(
            modifier = Modifier.padding(12.dp),
            language = AUTO_GLASS_CARD,
        ) {
            Label(label)
        }
    }
}

@Composable
internal fun PerfGridRow(row: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val variants = SurfaceVariant.entries

        for (col in 0..5) {
            val index = row * 6 + col
            BasisSurface(
                modifier = Modifier.weight(1f).height(56.dp),
                variant = variants[index % variants.size],
                language =
                    when (index % 4) {
                        1 -> DesignLanguage.Flat
                        2 -> DesignLanguage.Neo
                        3 -> AUTO_GLASS_GRID
                        else -> null
                    },
            ) {
                Label("$index", contentPadding = 2.dp)
            }
        }
    }
}

@Composable
internal fun DesignLanguageEmulationSection() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BasisTheme(intent = BasisIntent(identity = IdentityIntent(brandColor = ColorSpec.Hex("#6750A4")))) {
            BasisSurface(
                modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                variant = SurfaceVariant.Elevated,
            ) {
                Label("Material tonal - Elevated")
            }
        }

        AppleFrostedBackdrop {
            NestedGlass("Apple frosted - over gradient")
        }

        BasisTheme(
            intent =
                BasisIntent(
                    identity = IdentityIntent(brandColor = ColorSpec.Hex("#FFD60A")),
                    design = DesignIntent(language = DesignLanguage.Neo),
                ),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BasisSurface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                    variant = SurfaceVariant.Elevated,
                ) {
                    Label("Neo-brutalist - Elevated")
                }

                BasisSurface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                    variant = SurfaceVariant.Outlined,
                ) {
                    Label("Neo-brutalist - Outlined")
                }
            }
        }

        BasisTheme(
            intent =
                BasisIntent(
                    identity = IdentityIntent(brandColor = ColorSpec.Hex("#1A1A1A")),
                    design = DesignIntent(language = DesignLanguage.Flat),
                ),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BasisSurface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                    variant = SurfaceVariant.Elevated,
                ) {
                    Label("Swiss flat - Elevated")
                }

                BasisSurface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                    variant = SurfaceVariant.Default,
                ) {
                    Label("Swiss flat - Default")
                }
            }
        }
    }
}

@Composable
private fun AppleFrostedBackdrop(content: @Composable () -> Unit) {
    val backdropState = rememberBasisBackdropState()
    val cornerShape = RoundedCornerShape(BasisTheme.radius.level2.toDp())

    CompositionLocalProvider(
        LocalBasisBackdropColor provides Color(0xFFB0613F),
        LocalBasisBackdrop provides backdropState,
    ) {
        Box(modifier = Modifier.fillMaxWidth().clip(cornerShape)) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .basisBackdrop(backdropState)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF5B2A86), Color(0xFFFF8C42), Color(0xFF2EC4B6)),
                            ),
                        ),
            ) {
                BackdropOrbsCanvas()
            }

            Box(modifier = Modifier.padding(20.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun BackdropOrbsCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = size.minDimension * 0.45f,
            center = Offset(size.width * 0.22f, size.height * 0.3f),
        )

        drawCircle(
            color = Color(0xFFFFD166).copy(alpha = 0.34f),
            radius = size.minDimension * 0.35f,
            center = Offset(size.width * 0.78f, size.height * 0.72f),
        )
    }
}

internal val AUTO_GLASS_CARD: DesignLanguage.Glass =
    DesignLanguage.Glass(
        alpha = 0.34f,
        blurRadius = DpValue(16f),
    )

internal val AUTO_GLASS_GRID: DesignLanguage.Glass =
    DesignLanguage.Glass(
        alpha = 0.32f,
        blurRadius = DpValue(12f),
    )

package io.github.alph_a07.basis.docs.extract

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.OklchGradient
import io.github.alph_a07.basis.theme.core.motion.MotionSpec
import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.resolution.resolve
import io.github.alph_a07.basis.theme.tokens.core.AvatarSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.BorderWidthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ControlSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DotSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.GradientTokenPath
import io.github.alph_a07.basis.theme.tokens.core.IconSizeTokenPath
import io.github.alph_a07.basis.theme.tokens.core.MotionTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath
import io.github.alph_a07.basis.theme.tokens.core.StateTokenPath
import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath
import io.github.alph_a07.basis.theme.tokens.core.resolveIn
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.putJsonArray

/**
 * Extracts the resolved token catalog from the KSP token path metadata and the default resolution.
 *
 * @property metadata Token path metadata emitted by `basis-theme-ksp`.
 */
public class TokensExtractor(
    private val metadata: DocsMetadata,
) {

    /**
     * Extracts the complete [TokensDocument].
     *
     * @param commit Current git commit SHA.
     * @return Fully populated [TokensDocument].
     */
    public fun extract(commit: String): TokensDocument {
        val pair = resolve(BasisIntent())
        val light = requireNotNull(pair.light) { "Default resolution produced no light tree." }
        val dark = requireNotNull(pair.dark) { "Default resolution produced no dark tree." }

        val tokens =
            metadata.tokenPaths.flatMap { tokenPath ->
                val leafMetaByPath = tokenPath.tokens.associateBy { it.path }

                tokenPath.paths.map { path ->
                    val leafMeta = leafMetaByPath[path]

                    TokenDocEntry(
                        path = path,
                        family = tokenPath.prefix,
                        valueType = tokenPath.enumName.removeSuffix("TokenPath"),
                        summary = leafMeta?.summary.orEmpty(),
                        defaultLight =
                            requireNotNull(valueOf(light, tokenPath.enumName, path)) {
                                "No light value for '$path'."
                            },
                        defaultDark =
                            requireNotNull(valueOf(dark, tokenPath.enumName, path)) {
                                "No dark value for '$path'."
                            },
                        since = leafMeta?.since.orEmpty().ifEmpty { tokenPath.since },
                        deprecated = leafMeta?.deprecated.orEmpty().ifEmpty { tokenPath.deprecated },
                    )
                }
            }

        require(tokens.isNotEmpty()) { "Docs metadata declares no token paths." }

        return TokensDocument(
            schemaVersion = "0.2.0",
            provenance = "generated",
            source = SourceCommit(commit = commit),
            tokens = tokens,
        )
    }

    @Suppress("CyclomaticComplexMethod")
    private fun valueOf(
        theme: ResolvedTheme,
        enumName: String,
        path: String,
    ): JsonElement? =
        when (enumName) {
            "ColorTokenPath" ->
                ColorTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.color)?.let(::colorValue)

            "GradientTokenPath" ->
                GradientTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.color.gradient)?.let(::gradientValue)

            "SpacingTokenPath" ->
                SpacingTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.spacing)?.let(::dpValue)

            "RadiusTokenPath" ->
                RadiusTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.radius)?.let(::dpValue)

            "BorderWidthTokenPath" ->
                BorderWidthTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.borderWidth)?.let(::dpValue)

            "StateTokenPath" ->
                StateTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.stateAlphas)?.let(::alphaValue)

            "IconSizeTokenPath" ->
                IconSizeTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.size.icon)?.let(::dpValue)

            "ControlSizeTokenPath" ->
                ControlSizeTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.size.control)?.let(::dpValue)

            "AvatarSizeTokenPath" ->
                AvatarSizeTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.size.avatar)?.let(::dpValue)

            "DotSizeTokenPath" ->
                DotSizeTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.size.dot)?.let(::dpValue)

            "DepthTokenPath" ->
                DepthTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.depth)?.let(::depthValue)

            "MotionTokenPath" ->
                MotionTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.motion)?.let(::motionValue)

            "TypographyTokenPath" ->
                TypographyTokenPath.entries.firstOrNull {
                    it.path == path
                }?.resolveIn(theme.typography)?.let(::roleValue)

            else -> null
        }

    private fun colorValue(color: Oklch) =
        buildJsonObject {
            put("l", JsonPrimitive(color.l))
            put("c", JsonPrimitive(color.c))
            put("h", JsonPrimitive(color.h))

            if (color.a != 1f) {
                put("a", JsonPrimitive(color.a))
            }
        }

    private fun gradientValue(gradient: OklchGradient) =
        buildJsonObject {
            put("direction", JsonPrimitive(gradient.direction.name))

            putJsonArray("stops") {
                gradient.stops.forEach { stop ->
                    add(
                        buildJsonObject {
                            put("offset", JsonPrimitive(stop.offset))

                            put("color", colorValue(stop.color))
                        },
                    )
                }
            }
        }

    private fun dpValue(value: DpValue) = JsonPrimitive(value.value)

    private fun alphaValue(value: Float) = JsonPrimitive(value)

    private fun depthValue(spec: DepthSpec) =
        buildJsonObject {
            put("elevation", JsonPrimitive(spec.elevation.value))

            putJsonArray("layers") {
                spec.layers.forEach { layer ->
                    add(
                        buildJsonObject {
                            put("offsetX", JsonPrimitive(layer.offsetX.value))
                            put("offsetY", JsonPrimitive(layer.offsetY.value))
                            put("blur", JsonPrimitive(layer.blur.value))
                            put("spread", JsonPrimitive(layer.spread.value))
                            put("color", colorValue(layer.color))

                            put("alpha", JsonPrimitive(layer.alpha))
                        },
                    )
                }
            }
        }

    private fun motionValue(spec: MotionSpec) =
        buildJsonObject {
            put("duration", JsonPrimitive(spec.duration.milliseconds))
            put("easing", JsonPrimitive(spec.easing.name))

            put("delay", JsonPrimitive(spec.delay.milliseconds))
        }

    private fun roleValue(role: TypeRole) =
        buildJsonObject {
            put("size", JsonPrimitive(role.size.value))
            put("weight", JsonPrimitive(role.weight.weight))
            put("lineHeight", JsonPrimitive(role.lineHeight.multiplier))

            put("letterSpacing", JsonPrimitive(role.letterSpacing.em))
        }
}

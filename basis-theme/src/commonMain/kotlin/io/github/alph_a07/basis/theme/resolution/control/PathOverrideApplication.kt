package io.github.alph_a07.basis.theme.resolution.control

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.ColorSpec
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.OklchGradient
import io.github.alph_a07.basis.theme.core.color.gamutMapped
import io.github.alph_a07.basis.theme.core.color.toOklchOrNull
import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.core.motion.MotionSpec
import io.github.alph_a07.basis.theme.core.motion.copyWithPatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.DepthSpecPatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.MotionSpecPatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideMode
import io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue
import io.github.alph_a07.basis.theme.intent.controls.overrides.TypeRolePatch
import io.github.alph_a07.basis.theme.intent.isWellFormed
import io.github.alph_a07.basis.theme.resolution.ThemeDraft
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.tokens.color.StateAlphas
import io.github.alph_a07.basis.theme.tokens.color.replaceToken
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
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath
import io.github.alph_a07.basis.theme.tokens.core.StateTokenPath
import io.github.alph_a07.basis.theme.tokens.core.TypographyTokenPath
import io.github.alph_a07.basis.theme.tokens.motion.MotionTokens
import io.github.alph_a07.basis.theme.tokens.scalars.AvatarSizes
import io.github.alph_a07.basis.theme.tokens.scalars.BorderWidthTokens
import io.github.alph_a07.basis.theme.tokens.scalars.ControlSizes
import io.github.alph_a07.basis.theme.tokens.scalars.DepthSpec
import io.github.alph_a07.basis.theme.tokens.scalars.DepthTokens
import io.github.alph_a07.basis.theme.tokens.scalars.DotSizes
import io.github.alph_a07.basis.theme.tokens.scalars.IconSizes
import io.github.alph_a07.basis.theme.tokens.scalars.RadiusTokens
import io.github.alph_a07.basis.theme.tokens.scalars.SpacingTokens
import io.github.alph_a07.basis.theme.tokens.scalars.copyWithPatch
import io.github.alph_a07.basis.theme.tokens.typography.ContentType
import io.github.alph_a07.basis.theme.tokens.typography.MetadataType
import io.github.alph_a07.basis.theme.tokens.typography.StructureType
import io.github.alph_a07.basis.theme.tokens.typography.TypeRole
import io.github.alph_a07.basis.theme.tokens.typography.TypographyTokens
import io.github.alph_a07.basis.theme.tokens.typography.copyWithPatch

/**
 * Applies the canonical flat path map of token overrides.
 *
 * Paths are matched against the generated token path enums, so an unknown path is reported as
 * rejected rather than silently ignored. Mode-scoped color and gradient values resolve per
 * mode; a value scoped away from [mode] is skipped with a report entry. Every recognized
 * path is recorded in [lockedPaths] so enforcement does not move Control-decided tokens.
 *
 * @param draft Draft tree after derivation and font assignment.
 * @param paths Dotted-path to override value pairs as specified.
 * @param mode Mode being resolved.
 * @param entries Accumulator of diagnostics for unknown and skipped paths.
 * @param lockedPaths Accumulator of token paths locked by path overrides.
 * @return The draft tree with every recognized path applied.
 */
internal fun applyPathOverrides(
    draft: ThemeDraft,
    paths: Map<String, OverrideValue>,
    mode: ThemeMode,
    entries: MutableList<ReportEntry>,
    lockedPaths: MutableSet<String>,
): ThemeDraft {
    var current = draft
    val ctx = OverrideApplicationContext(mode, entries, lockedPaths)

    paths.forEach { (path, value) ->
        current = applyPath(current, path, value, ctx)
        recordAppliedOverride(path, value, ctx)
    }

    return current
}

/** Context shared across path override applications. */
private data class OverrideApplicationContext(
    val mode: ThemeMode,
    val entries: MutableList<ReportEntry>,
    val lockedPaths: MutableSet<String>,
)

private fun applyPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue,
    ctx: OverrideApplicationContext,
): ThemeDraft = when (value) {
    is OverrideValue.Color -> applyColorPath(draft, path, value, ctx)
    is OverrideValue.Gradient -> applyGradientPath(draft, path, value, ctx)
    is OverrideValue.Dp -> applyDpPath(draft, path, value, ctx)
    is OverrideValue.Depth -> applyDepthPath(draft, path, value, ctx)
    is OverrideValue.DepthPatch -> applyDepthPatchPath(draft, path, value, ctx)
    is OverrideValue.Float -> applyFloatPath(draft, path, value, ctx)
    is OverrideValue.Motion -> applyMotionPath(draft, path, value, ctx)
    is OverrideValue.MotionPatch -> applyMotionPatchPath(draft, path, value, ctx)
    is OverrideValue.Typography -> applyTypographyPath(draft, path, value, ctx)
    is OverrideValue.TypographyPatch -> applyTypographyPatchPath(draft, path, value, ctx)
}

@Suppress("ReturnCount")
private fun applyColorPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue.Color,
    ctx: OverrideApplicationContext,
): ThemeDraft {
    val token = ColorTokenPath.entries.firstOrNull { it.path == path }
    if (token == null) {
        ctx.entries += unknownPath(path)
        return draft
    }

    val resolved = value.value.forMode(ctx.mode)
    if (resolved == null) {
        ctx.entries += skippedPath(path)
        return draft
    }

    val converted = resolved.toOklchOrNull()
    if (!resolved.isWellFormed() || converted == null) {
        ctx.entries +=
            ReportEntry(
                path = path,
                stage = ResolutionStage.Control,
                status = ReportStatus.Rejected,
                message = "Color override could not be interpreted and was rejected.",
                requested = resolved.toString(),
            )
        return draft
    }

    // Record the locked path and ensure the color is gamut-mapped
    ctx.lockedPaths += path
    val gamutMapped = converted.gamutMapped()

    return draft.copy(color = draft.color.replaceToken(token, gamutMapped))
}

@Suppress("ReturnCount")
private fun applyGradientPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue.Gradient,
    ctx: OverrideApplicationContext,
): ThemeDraft {
    val token = GradientTokenPath.entries.firstOrNull { it.path == path }
    if (token == null) {
        ctx.entries += unknownPath(path)
        return draft
    }

    val resolved = value.value.forMode(ctx.mode)
    if (resolved == null) {
        ctx.entries += skippedPath(path)
        return draft
    }

    ctx.lockedPaths += path
    val gamutMapped = resolved.copy(stops = resolved.stops.map { it.copy(color = it.color.gamutMapped()) })
    val gradient = draft.color.gradient

    return draft.copy(
        color =
            draft.color.copy(
                gradient =
                    when (token) {
                        GradientTokenPath.Brand -> gradient.copy(brand = gamutMapped)
                        GradientTokenPath.Surface -> gradient.copy(surface = gamutMapped)
                    },
            ),
    )
}

@Suppress("ReturnCount")
private fun applyDpPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue.Dp,
    ctx: OverrideApplicationContext,
): ThemeDraft {
    val spacingPath = SpacingTokenPath.entries.firstOrNull { it.path == path }
    if (spacingPath != null) {
        ctx.lockedPaths += path
        return draft.copy(spacing = replaceSpacing(draft.spacing, spacingPath, value.value))
    }

    val radiusPath = RadiusTokenPath.entries.firstOrNull { it.path == path }
    if (radiusPath != null) {
        ctx.lockedPaths += path
        return draft.copy(radius = replaceRadius(draft.radius, radiusPath, value.value))
    }

    val iconPath = IconSizeTokenPath.entries.firstOrNull { it.path == path }
    if (iconPath != null) {
        ctx.lockedPaths += path
        return draft.copy(size = draft.size.copy(icon = replaceIconSize(draft.size.icon, iconPath, value.value)))
    }

    val avatarPath = AvatarSizeTokenPath.entries.firstOrNull { it.path == path }
    if (avatarPath != null) {
        ctx.lockedPaths += path
        return draft.copy(
            size =
                draft.size.copy(
                    avatar = replaceAvatarSize(draft.size.avatar, avatarPath, value.value),
                ),
        )
    }

    val controlPath = ControlSizeTokenPath.entries.firstOrNull { it.path == path }
    if (controlPath != null) {
        ctx.lockedPaths += path
        return draft.copy(
            size =
                draft.size.copy(
                    control = replaceControlSize(draft.size.control, controlPath, value.value),
                ),
        )
    }

    val dotPath = DotSizeTokenPath.entries.firstOrNull { it.path == path }
    if (dotPath != null) {
        ctx.lockedPaths += path
        return draft.copy(size = draft.size.copy(dot = replaceDotSize(draft.size.dot, dotPath, value.value)))
    }

    val borderWidthPath = BorderWidthTokenPath.entries.firstOrNull { it.path == path }
    if (borderWidthPath != null) {
        ctx.lockedPaths += path
        return draft.copy(borderWidth = replaceBorderWidth(draft.borderWidth, borderWidthPath, value.value))
    }

    ctx.entries += unknownPath(path)
    return draft
}

@Suppress("ReturnCount")
private fun applyDepthPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue.Depth,
    ctx: OverrideApplicationContext,
): ThemeDraft {
    val token = DepthTokenPath.entries.firstOrNull { it.path == path }
    if (token == null) {
        ctx.entries += unknownPath(path)
        return draft
    }

    val resolved = value.value.forMode(ctx.mode)
    if (resolved == null) {
        ctx.entries += skippedPath(path)
        return draft
    }

    ctx.lockedPaths += path
    val clamped = resolved.copy(layers = resolved.layers.map { it.copy(alpha = it.alpha.coerceIn(0f, 1f)) })

    return draft.copy(depth = replaceDepth(draft.depth, token, clamped))
}

@Suppress("ReturnCount")
private fun applyFloatPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue.Float,
    ctx: OverrideApplicationContext,
): ThemeDraft {
    val token = StateTokenPath.entries.firstOrNull { it.path == path }
    if (token == null) {
        ctx.entries += unknownPath(path)
        return draft
    }

    val resolved = value.value.forMode(ctx.mode)
    if (resolved == null) {
        ctx.entries += skippedPath(path)
        return draft
    }

    ctx.lockedPaths += path
    val clamped = resolved.coerceIn(0f, 1f)

    return draft.copy(stateAlphas = replaceStateAlpha(draft.stateAlphas, token, clamped))
}

private fun replaceBorderWidth(
    borderWidth: BorderWidthTokens,
    path: BorderWidthTokenPath,
    value: DpValue,
): BorderWidthTokens = borderWidth.copy(
    hairline = if (path == BorderWidthTokenPath.Hairline) value else borderWidth.hairline,
    default = if (path == BorderWidthTokenPath.Default) value else borderWidth.default,
    bold = if (path == BorderWidthTokenPath.Bold) value else borderWidth.bold,
)

private fun replaceStateAlpha(
    stateAlphas: StateAlphas,
    path: StateTokenPath,
    value: Float,
): StateAlphas = stateAlphas.copy(
    pressed = if (path == StateTokenPath.Pressed) value else stateAlphas.pressed,
    hovered = if (path == StateTokenPath.Hovered) value else stateAlphas.hovered,
    focused = if (path == StateTokenPath.Focused) value else stateAlphas.focused,
    dragged = if (path == StateTokenPath.Dragged) value else stateAlphas.dragged,
    disabledContent = if (path == StateTokenPath.DisabledContent) value else stateAlphas.disabledContent,
    disabledContainer = if (path == StateTokenPath.DisabledContainer) value else stateAlphas.disabledContainer,
)

private fun applyDepthPatchPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue.DepthPatch,
    ctx: OverrideApplicationContext,
): ThemeDraft {
    val token = DepthTokenPath.entries.firstOrNull { it.path == path }
    if (token == null) {
        ctx.entries += unknownPath(path)
        return draft
    }

    ctx.lockedPaths += path
    return draft.copy(depth = replaceDepthPatch(draft.depth, token, value.value, ctx.mode))
}

private fun applyMotionPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue.Motion,
    ctx: OverrideApplicationContext,
): ThemeDraft {
    val token = MotionTokenPath.entries.firstOrNull { it.path == path }
    if (token == null) {
        ctx.entries += unknownPath(path)
        return draft
    }

    ctx.lockedPaths += path
    return draft.copy(motion = replaceMotion(draft.motion, token, value.value))
}

private fun applyMotionPatchPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue.MotionPatch,
    ctx: OverrideApplicationContext,
): ThemeDraft {
    val token = MotionTokenPath.entries.firstOrNull { it.path == path }
    if (token == null) {
        ctx.entries += unknownPath(path)
        return draft
    }

    ctx.lockedPaths += path
    return draft.copy(motion = replaceMotionPatch(draft.motion, token, value.value))
}

private fun applyTypographyPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue.Typography,
    ctx: OverrideApplicationContext,
): ThemeDraft {
    val token = TypographyTokenPath.entries.firstOrNull { it.path == path }
    if (token == null) {
        ctx.entries += unknownPath(path)
        return draft
    }

    ctx.lockedPaths += path
    return draft.copy(typography = replaceRole(draft.typography, token, value.value))
}

private fun applyTypographyPatchPath(
    draft: ThemeDraft,
    path: String,
    value: OverrideValue.TypographyPatch,
    ctx: OverrideApplicationContext,
): ThemeDraft {
    val token = TypographyTokenPath.entries.firstOrNull { it.path == path }
    if (token == null) {
        ctx.entries += unknownPath(path)
        return draft
    }

    ctx.lockedPaths += path
    return draft.copy(typography = replaceRolePatch(draft.typography, token, value.value))
}

/**
 * Records the precedence diagnostic for one applied override, once per path across modes.
 *
 * A Control override outranks the identity/design-derived value it replaces; the entry is the
 * audit trail for that win. Paths scoped away from every generated mode never lock and stay
 * silent here (their skipped-mode entry already reports them).
 */
private fun recordAppliedOverride(
    path: String,
    value: OverrideValue,
    ctx: OverrideApplicationContext,
) {
    if (path !in ctx.lockedPaths) {
        return
    }

    val alreadyRecorded =
        ctx.entries.any { entry ->
            entry.path == path && entry.stage == ResolutionStage.Control && entry.status == ReportStatus.Honored
        }
    if (alreadyRecorded) {
        return
    }

    ctx.entries +=
        ReportEntry(
            path = path,
            stage = ResolutionStage.Control,
            status = ReportStatus.Honored,
            message = "Control override applied over the derived value.",
            requested = value.requestedSummary(),
            enforced = value.appliedSummary(ctx.mode) ?: value.requestedSummary(),
        )
}

/** Deterministic summary of the whole authored override, stable across platforms. */
private fun OverrideValue.requestedSummary(): String = when (this) {
    is OverrideValue.Color -> "Color(${value.modeSummary { it.specSummary() }})"
    is OverrideValue.Gradient -> "Gradient(${value.modeSummary { it.gradientSummary() }})"
    is OverrideValue.Dp -> "Dp(${formatDeterministic(value.value)})"
    is OverrideValue.Depth -> "Depth(${value.modeSummary { it.depthSummary() }})"
    is OverrideValue.DepthPatch -> "DepthPatch(${value.depthPatchSummary()})"
    is OverrideValue.Float -> "Float(${value.modeSummary { formatDeterministic(it) }})"
    is OverrideValue.Motion -> "Motion(${value.motionSummary()})"
    is OverrideValue.MotionPatch -> "MotionPatch(${value.motionPatchSummary()})"
    is OverrideValue.Typography -> "Typography(${value.typeRoleSummary()})"
    is OverrideValue.TypographyPatch -> "TypographyPatch(${value.typeRolePatchSummary()})"
}

/** Deterministic summary of the value [OverrideValue] applies for [mode], or null when it applies nowhere. */
private fun OverrideValue.appliedSummary(mode: ThemeMode): String? = when (this) {
    is OverrideValue.Color -> value.forMode(mode)?.specSummary()
    is OverrideValue.Gradient -> value.forMode(mode)?.gradientSummary()
    is OverrideValue.Dp -> formatDeterministic(value.value)
    is OverrideValue.Depth -> value.forMode(mode)?.depthSummary()
    is OverrideValue.DepthPatch -> value.depthPatchSummary()
    is OverrideValue.Float -> value.forMode(mode)?.let { formatDeterministic(it.coerceIn(0f, 1f)) }
    is OverrideValue.Motion -> value.motionSummary()
    is OverrideValue.MotionPatch -> value.motionPatchSummary()
    is OverrideValue.Typography -> value.typeRoleSummary()
    is OverrideValue.TypographyPatch -> value.typeRolePatchSummary()
}

private fun <T> OverrideMode<T>.modeSummary(format: (T) -> String): String = when (this) {
    is OverrideMode.Both -> "Both(${format(value)})"
    is OverrideMode.LightOnly -> "LightOnly(${format(value)})"
    is OverrideMode.DarkOnly -> "DarkOnly(${format(value)})"
    is OverrideMode.Split -> "Split(light=${format(light)}, dark=${format(dark)})"
}

private fun ColorSpec.specSummary(): String = when (this) {
    is ColorSpec.Hex -> "Hex($value)"
    is ColorSpec.Argb -> "Argb($argb)"
    is ColorSpec.Hsl ->
        "Hsl(h=${formatDeterministic(h)}, s=${formatDeterministic(s)}, " +
            "l=${formatDeterministic(l)}, a=${formatDeterministic(a)})"
    is Oklch -> oklchSummary()
}

private fun Oklch.oklchSummary(): String =
    "Oklch(l=${formatDeterministic(l)}, c=${formatDeterministic(c)}, " +
        "h=${formatDeterministic(h)}, a=${formatDeterministic(a)})"

private fun OklchGradient.gradientSummary(): String =
    stops.joinToString(prefix = "Gradient(", postfix = ", dir=$direction)") { stop ->
        "${stop.color.oklchSummary()}@${formatDeterministic(stop.offset)}"
    }

private fun DepthSpec.depthSummary(): String {
    val layersSummary =
        layers.joinToString(prefix = "[", postfix = "]") { layer ->
            "Layer(offX=${formatDeterministic(
                layer.offsetX.value,
            )}, offY=${formatDeterministic(layer.offsetY.value)}, " +
                "blur=${formatDeterministic(layer.blur.value)}, spread=${formatDeterministic(layer.spread.value)}, " +
                "color=${layer.color.oklchSummary()}, alpha=${formatDeterministic(layer.alpha)})"
        }

    return "DepthSpec(elevation=${formatDeterministic(elevation.value)}, layers=$layersSummary)"
}

private fun DepthSpecPatch.depthPatchSummary(): String =
    "elevation=${elevation?.let { formatDeterministic(it.value) }}, " +
        "layers=${layers?.size}, " +
        "shadowAlpha=${shadowAlpha?.modeSummary { formatDeterministic(it) }}"

private fun MotionSpec.motionSummary(): String =
    "durationMs=${duration.milliseconds}, easing=$easing"

private fun MotionSpecPatch.motionPatchSummary(): String =
    "durationMs=${duration?.milliseconds}, easing=$easing, delayMs=${delay?.milliseconds}, spring=${spring != null}"

private fun TypeRole.typeRoleSummary(): String =
    "family=$family, size=${formatDeterministic(size.value)}, weight=${weight.weight}, " +
        "lineHeight=${formatDeterministic(lineHeight.multiplier)}, " +
        "letterSpacing=${formatDeterministic(letterSpacing.em)}, color=$color"

private fun TypeRolePatch.typeRolePatchSummary(): String =
    "family=$family, size=${size?.let { formatDeterministic(it.value) }}, weight=${weight?.weight}, " +
        "lineHeight=${lineHeight?.let { formatDeterministic(it.multiplier) }}, " +
        "letterSpacing=${letterSpacing?.let { formatDeterministic(it.em) }}, color=$color"

private fun unknownPath(path: String): ReportEntry = ReportEntry(
    path = path,
    stage = ResolutionStage.Control,
    status = ReportStatus.Rejected,
    message = "Override path does not address a known token.",
)

private fun skippedPath(path: String): ReportEntry = ReportEntry(
    path = path,
    stage = ResolutionStage.Control,
    status = ReportStatus.Rejected,
    message = "Override value is scoped to a mode that was not generated.",
)

private fun replaceSpacing(
    spacing: SpacingTokens,
    path: SpacingTokenPath,
    value: DpValue,
): SpacingTokens = spacing.copy(
    level1 = if (path == SpacingTokenPath.Level1) value else spacing.level1,
    level2 = if (path == SpacingTokenPath.Level2) value else spacing.level2,
    level3 = if (path == SpacingTokenPath.Level3) value else spacing.level3,
    level4 = if (path == SpacingTokenPath.Level4) value else spacing.level4,
    level5 = if (path == SpacingTokenPath.Level5) value else spacing.level5,
    level6 = if (path == SpacingTokenPath.Level6) value else spacing.level6,
    level7 = if (path == SpacingTokenPath.Level7) value else spacing.level7,
    level8 = if (path == SpacingTokenPath.Level8) value else spacing.level8,
)

private fun replaceRadius(
    radius: RadiusTokens,
    path: RadiusTokenPath,
    value: DpValue,
): RadiusTokens = radius.copy(
    none = if (path == RadiusTokenPath.None) value else radius.none,
    level1 = if (path == RadiusTokenPath.Level1) value else radius.level1,
    level2 = if (path == RadiusTokenPath.Level2) value else radius.level2,
    level3 = if (path == RadiusTokenPath.Level3) value else radius.level3,
    level4 = if (path == RadiusTokenPath.Level4) value else radius.level4,
    level5 = if (path == RadiusTokenPath.Level5) value else radius.level5,
    level6 = if (path == RadiusTokenPath.Level6) value else radius.level6,
    level7 = if (path == RadiusTokenPath.Level7) value else radius.level7,
    level8 = if (path == RadiusTokenPath.Level8) value else radius.level8,
    full = if (path == RadiusTokenPath.Full) value else radius.full,
)

private fun replaceDepth(
    depth: DepthTokens,
    path: DepthTokenPath,
    value: DepthSpec,
): DepthTokens = depth.copy(
    level1 = if (path == DepthTokenPath.Level1) value else depth.level1,
    level2 = if (path == DepthTokenPath.Level2) value else depth.level2,
    level3 = if (path == DepthTokenPath.Level3) value else depth.level3,
    level4 = if (path == DepthTokenPath.Level4) value else depth.level4,
)

private fun replaceDepthPatch(
    depth: DepthTokens,
    path: DepthTokenPath,
    value: DepthSpecPatch,
    mode: ThemeMode,
): DepthTokens {
    val current =
        when (path) {
            DepthTokenPath.Level1 -> depth.level1
            DepthTokenPath.Level2 -> depth.level2
            DepthTokenPath.Level3 -> depth.level3
            DepthTokenPath.Level4 -> depth.level4
        }
    val patched = current.copyWithPatch(value)
    val alpha = value.shadowAlpha?.forMode(mode)
    val adjusted =
        if (alpha == null) {
            patched.copy(layers = patched.layers.map { it.copy(alpha = it.alpha.coerceIn(0f, 1f)) })
        } else {
            val clamped = alpha.coerceIn(0f, 1f)
            patched.copy(layers = patched.layers.map { it.copy(alpha = clamped) })
        }
    return depth.copy(
        level1 = if (path == DepthTokenPath.Level1) adjusted else depth.level1,
        level2 = if (path == DepthTokenPath.Level2) adjusted else depth.level2,
        level3 = if (path == DepthTokenPath.Level3) adjusted else depth.level3,
        level4 = if (path == DepthTokenPath.Level4) adjusted else depth.level4,
    )
}

private fun replaceMotion(
    motion: MotionTokens,
    path: MotionTokenPath,
    value: MotionSpec,
): MotionTokens = motion.copy(
    feedback = if (path == MotionTokenPath.Feedback) value else motion.feedback,
    stateTransition = if (path == MotionTokenPath.StateTransition) value else motion.stateTransition,
    transformation = if (path == MotionTokenPath.Transformation) value else motion.transformation,
    expansion = if (path == MotionTokenPath.Expansion) value else motion.expansion,
    reposition = if (path == MotionTokenPath.Reposition) value else motion.reposition,
    emphasis = if (path == MotionTokenPath.Emphasis) value else motion.emphasis,
)

private fun replaceMotionPatch(
    motion: MotionTokens,
    path: MotionTokenPath,
    value: MotionSpecPatch,
): MotionTokens {
    val current =
        when (path) {
            MotionTokenPath.Feedback -> motion.feedback
            MotionTokenPath.StateTransition -> motion.stateTransition
            MotionTokenPath.Transformation -> motion.transformation
            MotionTokenPath.Expansion -> motion.expansion
            MotionTokenPath.Reposition -> motion.reposition
            MotionTokenPath.Emphasis -> motion.emphasis
        }
    return motion.copy(
        feedback = if (path == MotionTokenPath.Feedback) current.copyWithPatch(value) else motion.feedback,
        stateTransition =
            if (path ==
                MotionTokenPath.StateTransition
            ) {
                current.copyWithPatch(value)
            } else {
                motion.stateTransition
            },
        transformation =
            if (path ==
                MotionTokenPath.Transformation
            ) {
                current.copyWithPatch(value)
            } else {
                motion.transformation
            },
        expansion = if (path == MotionTokenPath.Expansion) current.copyWithPatch(value) else motion.expansion,
        reposition = if (path == MotionTokenPath.Reposition) current.copyWithPatch(value) else motion.reposition,
        emphasis = if (path == MotionTokenPath.Emphasis) current.copyWithPatch(value) else motion.emphasis,
    )
}

private fun replaceRole(
    typography: TypographyTokens,
    path: TypographyTokenPath,
    value: TypeRole,
): TypographyTokens = typography.copy(
    structure = replaceStructure(typography.structure, path, value),
    content = replaceContent(typography.content, path, value),
    metadata = replaceMetadata(typography.metadata, path, value),
)

private fun replaceRolePatch(
    typography: TypographyTokens,
    path: TypographyTokenPath,
    value: TypeRolePatch,
): TypographyTokens = typography.copy(
    structure = replaceStructurePatch(typography.structure, path, value),
    content = replaceContentPatch(typography.content, path, value),
    metadata = replaceMetadataPatch(typography.metadata, path, value),
)

private fun replaceStructure(
    structure: StructureType,
    path: TypographyTokenPath,
    value: TypeRole,
): StructureType = structure.copy(
    level1 = if (path == TypographyTokenPath.StructureLevel1) value else structure.level1,
    level2 = if (path == TypographyTokenPath.StructureLevel2) value else structure.level2,
    level3 = if (path == TypographyTokenPath.StructureLevel3) value else structure.level3,
    level4 = if (path == TypographyTokenPath.StructureLevel4) value else structure.level4,
    level5 = if (path == TypographyTokenPath.StructureLevel5) value else structure.level5,
    level6 = if (path == TypographyTokenPath.StructureLevel6) value else structure.level6,
)

private fun replaceContent(
    content: ContentType,
    path: TypographyTokenPath,
    value: TypeRole,
): ContentType = content.copy(
    level1 = if (path == TypographyTokenPath.ContentLevel1) value else content.level1,
    level2 = if (path == TypographyTokenPath.ContentLevel2) value else content.level2,
    level3 = if (path == TypographyTokenPath.ContentLevel3) value else content.level3,
    level4 = if (path == TypographyTokenPath.ContentLevel4) value else content.level4,
    level5 = if (path == TypographyTokenPath.ContentLevel5) value else content.level5,
)

private fun replaceMetadata(
    metadata: MetadataType,
    path: TypographyTokenPath,
    value: TypeRole,
): MetadataType = metadata.copy(
    level1 = if (path == TypographyTokenPath.MetadataLevel1) value else metadata.level1,
    level2 = if (path == TypographyTokenPath.MetadataLevel2) value else metadata.level2,
    level3 = if (path == TypographyTokenPath.MetadataLevel3) value else metadata.level3,
)

private fun replaceStructurePatch(
    structure: StructureType,
    path: TypographyTokenPath,
    value: TypeRolePatch,
): StructureType {
    val current =
        when (path) {
            TypographyTokenPath.StructureLevel1 -> structure.level1
            TypographyTokenPath.StructureLevel2 -> structure.level2
            TypographyTokenPath.StructureLevel3 -> structure.level3
            TypographyTokenPath.StructureLevel4 -> structure.level4
            TypographyTokenPath.StructureLevel5 -> structure.level5
            TypographyTokenPath.StructureLevel6 -> structure.level6
            else -> return structure
        }
    return structure.copy(
        level1 = if (path == TypographyTokenPath.StructureLevel1) current.copyWithPatch(value) else structure.level1,
        level2 = if (path == TypographyTokenPath.StructureLevel2) current.copyWithPatch(value) else structure.level2,
        level3 = if (path == TypographyTokenPath.StructureLevel3) current.copyWithPatch(value) else structure.level3,
        level4 = if (path == TypographyTokenPath.StructureLevel4) current.copyWithPatch(value) else structure.level4,
        level5 = if (path == TypographyTokenPath.StructureLevel5) current.copyWithPatch(value) else structure.level5,
        level6 = if (path == TypographyTokenPath.StructureLevel6) current.copyWithPatch(value) else structure.level6,
    )
}

private fun replaceContentPatch(
    content: ContentType,
    path: TypographyTokenPath,
    value: TypeRolePatch,
): ContentType {
    val current =
        when (path) {
            TypographyTokenPath.ContentLevel1 -> content.level1
            TypographyTokenPath.ContentLevel2 -> content.level2
            TypographyTokenPath.ContentLevel3 -> content.level3
            TypographyTokenPath.ContentLevel4 -> content.level4
            TypographyTokenPath.ContentLevel5 -> content.level5
            else -> return content
        }
    return content.copy(
        level1 = if (path == TypographyTokenPath.ContentLevel1) current.copyWithPatch(value) else content.level1,
        level2 = if (path == TypographyTokenPath.ContentLevel2) current.copyWithPatch(value) else content.level2,
        level3 = if (path == TypographyTokenPath.ContentLevel3) current.copyWithPatch(value) else content.level3,
        level4 = if (path == TypographyTokenPath.ContentLevel4) current.copyWithPatch(value) else content.level4,
        level5 = if (path == TypographyTokenPath.ContentLevel5) current.copyWithPatch(value) else content.level5,
    )
}

private fun replaceMetadataPatch(
    metadata: MetadataType,
    path: TypographyTokenPath,
    value: TypeRolePatch,
): MetadataType {
    val current =
        when (path) {
            TypographyTokenPath.MetadataLevel1 -> metadata.level1
            TypographyTokenPath.MetadataLevel2 -> metadata.level2
            TypographyTokenPath.MetadataLevel3 -> metadata.level3
            else -> return metadata
        }
    return metadata.copy(
        level1 = if (path == TypographyTokenPath.MetadataLevel1) current.copyWithPatch(value) else metadata.level1,
        level2 = if (path == TypographyTokenPath.MetadataLevel2) current.copyWithPatch(value) else metadata.level2,
        level3 = if (path == TypographyTokenPath.MetadataLevel3) current.copyWithPatch(value) else metadata.level3,
    )
}

private fun replaceIconSize(
    icon: IconSizes,
    path: IconSizeTokenPath,
    value: DpValue,
): IconSizes = icon.copy(
    level1 = if (path == IconSizeTokenPath.Level1) value else icon.level1,
    level2 = if (path == IconSizeTokenPath.Level2) value else icon.level2,
    level3 = if (path == IconSizeTokenPath.Level3) value else icon.level3,
    level4 = if (path == IconSizeTokenPath.Level4) value else icon.level4,
    level5 = if (path == IconSizeTokenPath.Level5) value else icon.level5,
)

private fun replaceAvatarSize(
    avatar: AvatarSizes,
    path: AvatarSizeTokenPath,
    value: DpValue,
): AvatarSizes = avatar.copy(
    level1 = if (path == AvatarSizeTokenPath.Level1) value else avatar.level1,
    level2 = if (path == AvatarSizeTokenPath.Level2) value else avatar.level2,
    level3 = if (path == AvatarSizeTokenPath.Level3) value else avatar.level3,
    level4 = if (path == AvatarSizeTokenPath.Level4) value else avatar.level4,
    level5 = if (path == AvatarSizeTokenPath.Level5) value else avatar.level5,
)

private fun replaceControlSize(
    control: ControlSizes,
    path: ControlSizeTokenPath,
    value: DpValue,
): ControlSizes = control.copy(
    level1 = if (path == ControlSizeTokenPath.Level1) value else control.level1,
    level2 = if (path == ControlSizeTokenPath.Level2) value else control.level2,
    level3 = if (path == ControlSizeTokenPath.Level3) value else control.level3,
    level4 = if (path == ControlSizeTokenPath.Level4) value else control.level4,
    level5 = if (path == ControlSizeTokenPath.Level5) value else control.level5,
)

private fun replaceDotSize(
    dot: DotSizes,
    path: DotSizeTokenPath,
    value: DpValue,
): DotSizes = dot.copy(
    level1 = if (path == DotSizeTokenPath.Level1) value else dot.level1,
    level2 = if (path == DotSizeTokenPath.Level2) value else dot.level2,
    level3 = if (path == DotSizeTokenPath.Level3) value else dot.level3,
)

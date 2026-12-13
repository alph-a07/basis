package io.github.alph_a07.basis.theme.resolution.normalize

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.controls.ConstraintsControl
import io.github.alph_a07.basis.theme.intent.controls.ContrastConstraint
import io.github.alph_a07.basis.theme.intent.controls.MinMaxLevels
import io.github.alph_a07.basis.theme.intent.controls.ModeControl
import io.github.alph_a07.basis.theme.intent.controls.MotionConstraint
import io.github.alph_a07.basis.theme.intent.controls.TouchTargetConstraint
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage

/**
 * Returns a copy of this control with every constructible-but-invalid axis normalized.
 *
 * Clamps, swaps, raises, filters, or drops invalid values and records one diagnostic per
 * correction in [entries], in declaration order.
 *
 * @param entries Accumulator for correction diagnostics.
 * @return Sanitized control safe for every resolution stage.
 */
internal fun ControlIntent.sanitized(entries: MutableList<ReportEntry>): ControlIntent = copy(
    mode = mode?.sanitized(entries),
    fonts = fonts?.sanitized(entries),
    constraints = constraints?.sanitized(entries),
    components = components?.sanitized(entries),
)

private fun ModeControl.sanitized(entries: MutableList<ReportEntry>): ModeControl {
    if (targets.isNotEmpty()) {
        return this
    }

    entries +=
        ReportEntry(
            path = "$MODE_PATH.targets",
            stage = ResolutionStage.Normalize,
            status = ReportStatus.Modulated,
            message = "Empty mode targets fall back to generating both modes.",
            requested = targets.toString(),
            enforced = DEFAULT_MODE_TARGETS,
        )

    return copy(targets = setOf(ThemeMode.Light, ThemeMode.Dark))
}

private fun ConstraintsControl.sanitized(entries: MutableList<ReportEntry>): ConstraintsControl = copy(
    minContrast = minContrast?.sanitizedContrast(entries),
    minTouchTarget = minTouchTarget?.sanitizedTouchTarget(entries),
    spacing = spacing?.sanitizedLevels("$CONSTRAINTS_PATH.spacing", entries),
    size = size?.sanitizedLevels("$CONSTRAINTS_PATH.size", entries),
    radius = radius?.sanitizedLevels("$CONSTRAINTS_PATH.radius", entries),
    motion = motion?.sanitizedMotion(entries),
)

private fun ContrastConstraint.sanitizedContrast(entries: MutableList<ReportEntry>): ContrastConstraint? {
    val path = "$CONSTRAINTS_PATH.minContrast.minRatio"

    return when {
        !minRatio.isFinite() -> {
            entries += rejectedEntry(path, "Non-finite contrast ratio is dropped.", formatDeterministic(minRatio))

            null
        }

        minRatio < MIN_RATIO -> {
            entries +=
                overriddenEntry(
                    path,
                    "Contrast ratio clamped into [1, 21].",
                    formatDeterministic(minRatio),
                    MIN_RATIO,
                )

            ContrastConstraint(MIN_RATIO)
        }

        minRatio > MAX_RATIO -> {
            entries +=
                overriddenEntry(
                    path,
                    "Contrast ratio clamped into [1, 21].",
                    formatDeterministic(minRatio),
                    MAX_RATIO,
                )

            ContrastConstraint(MAX_RATIO)
        }

        else -> this
    }
}

private fun TouchTargetConstraint.sanitizedTouchTarget(entries: MutableList<ReportEntry>): TouchTargetConstraint? {
    val path = "$CONSTRAINTS_PATH.minTouchTarget.minSize"

    return when {
        minSize.value <= 0f -> {
            entries +=
                rejectedEntry(path, "Non-positive touch target is dropped.", formatDeterministic(minSize.value))

            null
        }

        minSize.value < MIN_TOUCH_TARGET -> {
            entries +=
                overriddenEntry(
                    path,
                    "Touch target raised to the 48dp floor.",
                    formatDeterministic(minSize.value),
                    MIN_TOUCH_TARGET,
                )

            TouchTargetConstraint(DpValue(MIN_TOUCH_TARGET))
        }

        else -> this
    }
}

private fun MinMaxLevels.sanitizedLevels(
    path: String,
    entries: MutableList<ReportEntry>,
): MinMaxLevels {
    val lower = min
    val upper = max
    if (lower == null || upper == null || lower.value <= upper.value) {
        return this
    }

    entries +=
        ReportEntry(
            path = path,
            stage = ResolutionStage.Normalize,
            status = ReportStatus.OverriddenByConstraint,
            message = "Inverted min/max bounds were swapped.",
            requested = formatDeterministic(lower.value),
            enforced = formatDeterministic(upper.value),
        )

    return copy(min = upper, max = lower)
}

private fun MotionConstraint.sanitizedMotion(entries: MutableList<ReportEntry>): MotionConstraint {
    val path = "$CONSTRAINTS_PATH.motion.maxDurationBias"
    val bias = maxDurationBias

    return when {
        bias == null -> this
        !bias.isFinite() -> {
            entries += rejectedEntry(path, "Non-finite duration bias is dropped.", formatDeterministic(bias))

            copy(maxDurationBias = null)
        }

        bias < MIN_BIAS || bias > MAX_BIAS -> {
            val clamped = bias.coerceIn(MIN_BIAS, MAX_BIAS)
            entries += overriddenEntry(path, "Duration bias clamped into [-1, 1].", formatDeterministic(bias), clamped)

            copy(maxDurationBias = clamped)
        }

        else -> this
    }
}

internal fun rejectedEntry(
    path: String,
    message: String,
    requested: String,
): ReportEntry = ReportEntry(
    path = path,
    stage = ResolutionStage.Normalize,
    status = ReportStatus.Rejected,
    message = message,
    requested = requested,
)

internal fun overriddenEntry(
    path: String,
    message: String,
    requested: String,
    enforced: Float,
): ReportEntry = ReportEntry(
    path = path,
    stage = ResolutionStage.Normalize,
    status = ReportStatus.OverriddenByConstraint,
    message = message,
    requested = requested,
    enforced = formatDeterministic(enforced),
)

/** Report path root of the mode control. */
private const val MODE_PATH: String = "control.mode"

/** Report path root of the constraints control. */
private const val CONSTRAINTS_PATH: String = "control.constraints"

/** Enforced value summary for empty mode targets. */
private const val DEFAULT_MODE_TARGETS: String = "[Light, Dark]"

/** Lower bound of an honored contrast ratio. */
private const val MIN_RATIO: Float = 1f

/** Upper bound of an honored contrast ratio. */
private const val MAX_RATIO: Float = 21f

/** Lower bound of an honored duration bias. */
private const val MIN_BIAS: Float = -1f

/** Upper bound of an honored duration bias. */
private const val MAX_BIAS: Float = 1f

/** Minimum honored touch target edge length in dp. */
private const val MIN_TOUCH_TARGET: Float = 48f

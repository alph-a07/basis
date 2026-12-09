package io.github.alph_a07.basis.theme.resolution.enforce

import io.github.alph_a07.basis.theme.core.DpValue
import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.intent.controls.MinMaxLevels
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.SpacingTokenPath
import io.github.alph_a07.basis.theme.tokens.scalars.RadiusTokens
import io.github.alph_a07.basis.theme.tokens.scalars.SpacingTokens

/**
 * Clamps every spacing level into its inclusive min/max range.
 *
 * Visual control sizes are never raised here: the minimum touch target is a hit-bounds
 * concern enforced by the runtime touch-target modifier, not a visual size mutation.
 * Levels Control locked through a path override keep their locked value.
 *
 * @param spacing Derived spacing ladder.
 * @param clamp Min/max range as specified, or null for no clamp.
 * @param entries Accumulator of report entries for actual clamps.
 * @param lockedPaths Token paths Control locked, which clamps must not move.
 * @return The clamped spacing ladder.
 */
internal fun clampSpacing(
    spacing: SpacingTokens,
    clamp: MinMaxLevels?,
    entries: MutableList<ReportEntry>,
    lockedPaths: Set<String>,
): SpacingTokens {
    if (clamp == null) {
        return spacing
    }

    return spacing.copy(
        level1 = spacing.level1.clamped(clamp, SpacingTokenPath.Level1.path, entries, lockedPaths),
        level2 = spacing.level2.clamped(clamp, SpacingTokenPath.Level2.path, entries, lockedPaths),
        level3 = spacing.level3.clamped(clamp, SpacingTokenPath.Level3.path, entries, lockedPaths),
        level4 = spacing.level4.clamped(clamp, SpacingTokenPath.Level4.path, entries, lockedPaths),
        level5 = spacing.level5.clamped(clamp, SpacingTokenPath.Level5.path, entries, lockedPaths),
        level6 = spacing.level6.clamped(clamp, SpacingTokenPath.Level6.path, entries, lockedPaths),
        level7 = spacing.level7.clamped(clamp, SpacingTokenPath.Level7.path, entries, lockedPaths),
        level8 = spacing.level8.clamped(clamp, SpacingTokenPath.Level8.path, entries, lockedPaths),
    )
}

/**
 * Clamps every radius level into its inclusive min/max range.
 *
 * The `none` and `full` sentinels stay fixed so a clamp cannot turn them into ordinary levels.
 *
 * @param radius Derived radius ladder.
 * @param clamp Min/max range as specified, or null for no clamp.
 * @param entries Accumulator of report entries for actual clamps.
 * @param lockedPaths Token paths Control locked, which clamps must not move.
 * @return The clamped radius ladder.
 */
internal fun clampRadius(
    radius: RadiusTokens,
    clamp: MinMaxLevels?,
    entries: MutableList<ReportEntry>,
    lockedPaths: Set<String>,
): RadiusTokens {
    if (clamp == null) {
        return radius
    }

    return radius.copy(
        level1 = radius.level1.clamped(clamp, RadiusTokenPath.Level1.path, entries, lockedPaths),
        level2 = radius.level2.clamped(clamp, RadiusTokenPath.Level2.path, entries, lockedPaths),
        level3 = radius.level3.clamped(clamp, RadiusTokenPath.Level3.path, entries, lockedPaths),
        level4 = radius.level4.clamped(clamp, RadiusTokenPath.Level4.path, entries, lockedPaths),
        level5 = radius.level5.clamped(clamp, RadiusTokenPath.Level5.path, entries, lockedPaths),
        level6 = radius.level6.clamped(clamp, RadiusTokenPath.Level6.path, entries, lockedPaths),
        level7 = radius.level7.clamped(clamp, RadiusTokenPath.Level7.path, entries, lockedPaths),
        level8 = radius.level8.clamped(clamp, RadiusTokenPath.Level8.path, entries, lockedPaths),
    )
}

private fun DpValue.clamped(
    clamp: MinMaxLevels,
    path: String,
    entries: MutableList<ReportEntry>,
    lockedPaths: Set<String>,
): DpValue {
    val lower = clamp.min?.value
    val upper = clamp.max?.value
    val target = value.coerceIn(lower ?: value, upper ?: value)

    return when {
        target == value -> this
        path in lockedPaths -> {
            entries +=
                ReportEntry(
                    path = path,
                    stage = ResolutionStage.Enforce,
                    status = ReportStatus.Rejected,
                    message = "Clamp skipped because Control locked this token path.",
                    requested = formatDeterministic(value),
                    enforced = formatDeterministic(value),
                )
            this
        }
        else -> {
            entries +=
                ReportEntry(
                    path = path,
                    stage = ResolutionStage.Enforce,
                    status = ReportStatus.OverriddenByConstraint,
                    message = "Level clamped into the requested min/max range.",
                    requested = formatDeterministic(value),
                    enforced = formatDeterministic(target),
                )
            DpValue(target)
        }
    }
}

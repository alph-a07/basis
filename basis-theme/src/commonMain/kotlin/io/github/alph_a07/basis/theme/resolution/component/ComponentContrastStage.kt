package io.github.alph_a07.basis.theme.resolution.component

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.contrastRatio
import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.resolution.ResolutionContext
import io.github.alph_a07.basis.theme.resolution.ThemeDraft
import io.github.alph_a07.basis.theme.resolution.enforce.meetsContrast
import io.github.alph_a07.basis.theme.resolution.enforce.repairContrast
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.tokens.components.ResolvedComponentEntry

/**
 * Contrast enforcement for compiled component entries.
 *
 * Runs immediately after `ComponentStage` inside the pipeline, with the same contract the
 * token enforcement stage gives tokens: every foreground/background contrast in the emitted output meets
 * its floor, by repair when exactly one side was pinned, or by violation report when both
 * sides were pinned and neither may move. Compilation owns what the entries *are*; this
 * stage owns whether those combinations *hold*.
 */
internal object ComponentContrastStage {

    /**
     * Enforces content-on-surface and border-on-surface contrast on every compiled entry of [mode].
     *
     * @param context Resolution context holding diagnostics and drafts.
     * @param mode Target theme mode.
     */
    fun process(context: ResolutionContext, mode: ThemeMode) {
        val draft = requireNotNull(context.drafts[mode])
        val constraints = context.normalized.control?.constraints
        val minContrast = constraints?.minContrast?.minRatio ?: DEFAULT_MIN_CONTRAST
        val entries = draft.components.entries.map { entry -> enforceEntry(entry, draft, minContrast, context.entries) }

        context.drafts[mode] = draft.copy(components = draft.components.copy(entries = entries))
    }

    private fun enforceEntry(
        entry: ResolvedComponentEntry,
        draft: ThemeDraft,
        minContrast: Float,
        entries: MutableList<ReportEntry>,
    ): ResolvedComponentEntry {
        val key = EntryKey(entry.component, entry.variant, entry.state)
        val contentStyle =
            validateContrast(
                ContrastValidation(
                    style = entry.style,
                    draft = draft,
                    kind = ContrastKind.Content,
                    floor = minContrast,
                    entries = entries,
                    key = key,
                ),
            )
        val validated =
            validateContrast(
                ContrastValidation(
                    style = contentStyle,
                    draft = draft,
                    kind = ContrastKind.Border,
                    floor = BORDER_MIN_CONTRAST,
                    entries = entries,
                    key = key,
                ),
            )

        return entry.copy(style = validated)
    }

    private fun validateContrast(validation: ContrastValidation): ResolvedStyle = when {
        validation.foreground == null && validation.kind == ContrastKind.Border -> validation.style
        validation.foreground == null && validation.style.surface == null -> validation.style
        meetsContrast(validation.foregroundValue, validation.backing, validation.floor) -> validation.style
        validation.foregroundPinned && validation.surfacePinned -> dualPinViolation(validation)
        validation.foregroundPinned && validation.kind == ContrastKind.Border ->
            repairUnpinned(validation, materializeBacking = false)
        validation.foregroundPinned -> repairUnpinned(validation, materializeBacking = true)
        validation.surfacePinned -> repairUnpinned(validation, materializeBacking = false)
        else -> validation.style
    }

    private fun dualPinViolation(validation: ContrastValidation): ResolvedStyle {
        val achieved = contrastRatio(validation.foregroundValue, validation.backing)
        reportOnce(validation) {
            ReportEntry(
                path = validation.path,
                stage = ResolutionStage.ComponentContrast,
                status = ReportStatus.ContrastViolation,
                message =
                    "Dual-pinned component contrast pair achieved " +
                        "${formatDeterministic(achieved)} below floor ${formatDeterministic(validation.floor)}; " +
                        "neither side may move.",
                requested = formatDeterministic(validation.floor),
                enforced = formatDeterministic(achieved),
            )
        }

        return validation.style
    }

    private fun repairUnpinned(
        validation: ContrastValidation,
        materializeBacking: Boolean,
    ): ResolvedStyle {
        val repair =
            repairContrast(
                foreground = validation.foregroundValue,
                background = validation.backing,
                minRatio = validation.floor,
                backgroundLocked = !materializeBacking,
            )
        reportOnce(validation) {
            ReportEntry(
                path = validation.path,
                stage = ResolutionStage.ComponentContrast,
                status = ReportStatus.OverriddenByConstraint,
                message =
                    "Component contrast pair repaired to floor ${formatDeterministic(validation.floor)}; " +
                        "achieved ${formatDeterministic(repair.achievedRatio)}.",
                requested = formatDeterministic(validation.floor),
                enforced = formatDeterministic(repair.achievedRatio),
            )
        }

        return if (materializeBacking) {
            validation.withBacking(repair.background)
        } else {
            validation.withForeground(repair.foreground)
        }
    }

    /**
     * Appends a repair/violation entry unless the same pair (ignoring state segments of
     * materialized combinations) already reported the same requested/enforced outcome.
     */
    private fun reportOnce(
        validation: ContrastValidation,
        entry: () -> ReportEntry,
    ) {
        val candidate = entry()
        val alreadyReported =
            validation.entries.any { existing ->
                (existing.path == validation.reportKey || existing.path.startsWith("${validation.reportKey}.")) &&
                    existing.requested == candidate.requested &&
                    existing.enforced == candidate.enforced
            }

        if (!alreadyReported) {
            validation.entries += candidate
        }
    }

    /** Contrast pair under validation within a compiled entry. */
    private enum class ContrastKind {
        Content,
        Border,
    }

    /**
     * Resolved inputs for validating one foreground/background combination of a compiled entry.
     *
     * A side counts as pinned exactly when the compiled entry carries a resolved value for
     * it — entries only ever contain what rules pinned — so no separate pin tracking exists.
     *
     * @property style Entry style before this pair is validated.
     * @property draft Draft tree supplying token-tree defaults for unspecified sides.
     * @property kind Which combination this validation covers: content-on-surface or border-on-surface.
     * @property floor Contrast floor for this pair.
     * @property entries Accumulator of report entries.
     * @property key Selector key of the entry being validated.
     */
    private data class ContrastValidation(
        val style: ResolvedStyle,
        val draft: ThemeDraft,
        val kind: ContrastKind,
        val floor: Float,
        val entries: MutableList<ReportEntry>,
        val key: EntryKey,
    ) {
        /** Foreground resolved from the patch, or null when unspecified. */
        val foreground: Oklch?
            get() =
                when (kind) {
                    ContrastKind.Content -> style.content
                    ContrastKind.Border -> style.border
                }

        /** Foreground to validate against: the pinned value, or the token-tree default. */
        val foregroundValue: Oklch
            get() =
                foreground ?: when (kind) {
                    ContrastKind.Content -> draft.color.content.default
                    ContrastKind.Border -> draft.color.border.default
                }

        /** Backing surface to validate against: the pinned value, or the token-tree default. */
        val backing: Oklch get() = style.surface ?: draft.color.surface.default

        /** Whether the foreground was pinned and resolved to a value. */
        val foregroundPinned: Boolean get() = foreground != null

        /** Whether the surface was pinned and resolved to a value. */
        val surfacePinned: Boolean get() = style.surface != null

        /** Full report path for this pair, including the state segment. */
        val path: String get() = contrastPath(key, kind.name.lowercase())

        /** State-independent report path used to deduplicate identical outcomes. */
        val reportKey: String get() =
            contrastPath(
                EntryKey(key.component, key.variant, null),
                kind.name.lowercase(),
            )

        /** Returns the style with its foreground replaced by [repaired]. */
        fun withForeground(repaired: Oklch): ResolvedStyle = when (kind) {
            ContrastKind.Content -> style.copy(content = repaired)
            ContrastKind.Border -> style.copy(border = repaired)
        }

        /** Returns the style with its surface replaced by [repaired]. */
        fun withBacking(repaired: Oklch): ResolvedStyle = style.copy(surface = repaired)
    }
}

/** Default component content contrast floor when Control specifies none. */
private const val DEFAULT_MIN_CONTRAST: Float = 4.5f

/** Graphical contrast floor for component border pairs. */
private const val BORDER_MIN_CONTRAST: Float = 3f

package io.github.alph_a07.basis.theme.resolution.enforce

import io.github.alph_a07.basis.theme.core.SpValue
import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.core.color.Oklch
import io.github.alph_a07.basis.theme.core.color.contrastRatio
import io.github.alph_a07.basis.theme.core.color.mixOklch
import io.github.alph_a07.basis.theme.core.format.formatDeterministic
import io.github.alph_a07.basis.theme.intent.controls.MotionConstraint
import io.github.alph_a07.basis.theme.resolution.ResolutionContext
import io.github.alph_a07.basis.theme.resolution.ThemeDraft
import io.github.alph_a07.basis.theme.resolution.component.EntryKey
import io.github.alph_a07.basis.theme.resolution.component.ResolvedStyle
import io.github.alph_a07.basis.theme.resolution.component.contrastPath
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.resolution.report.TokenOrigin
import io.github.alph_a07.basis.theme.tokens.components.ResolvedComponentEntry
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage

/**
 * Enforcement stage applying hard constraint floors to a mode in two passes.
 *
 * Pass 1 ([processTokens]) runs after the control stage on the global token ladders.
 * Pass 2 ([processComponents]) runs after component compilation and enforces the same
 * floors on compiled component entries. Both passes share the effective contrast floor
 * and the pinned-token contract: repair when exactly one side may move, report a
 * violation when both sides are pinned.
 */
internal object EnforceStage {

    /**
     * Pass 1: enforces contrast, scalar clamps, motion, and readability floors on [mode] tokens.
     *
     * Visual control sizes are deliberately not raised to the touch-target floor: the floor
     * is enforced as expanded hit bounds by the runtime touch-target modifier instead.
     * Every repair respects the mode-scoped paths Control locked.
     *
     * @param context Resolution context holding controlled working themes, constraints, and locked paths.
     * @param mode Target theme mode to enforce.
     */
    fun processTokens(context: ResolutionContext, mode: ThemeMode) {
        val entryCountBefore = context.entries.size
        val draft = requireNotNull(context.drafts[mode])
        val constraints = context.normalized.control?.constraints
        val minContrast = effectiveMinContrast(context)
        val motionConstraint = effectiveMotionConstraint(context.environment.reducedMotion, constraints?.motion)
        val minText = constraints?.typography?.minReadableSize ?: DEFAULT_MIN_TEXT_SIZE
        val isDark = mode == ThemeMode.Dark
        val lockedPaths = context.lockedPathsFor(mode)

        val color = enforceContrast(draft.color, minContrast, lockedPaths, isDark, context.entries)

        context.drafts[mode] =
            draft.copy(
                color = color,
                spacing = clampSpacing(draft.spacing, constraints?.spacing, context.entries, lockedPaths),
                radius = clampRadius(draft.radius, constraints?.radius, context.entries, lockedPaths),
                motion = enforceMotion(draft.motion, motionConstraint, context.entries, lockedPaths),
                typography =
                    enforceTypographyConstraints(draft.typography, minText, isDark, context.entries, lockedPaths),
            )
        markEnforcedPaths(context, mode, entryCountBefore)
    }

    /**
     * Pass 2: enforces content-on-surface and border-on-surface contrast on every component entry.
     *
     * @param context Resolution context holding diagnostics and drafts.
     * @param mode Target theme mode to enforce.
     */
    fun processComponents(context: ResolutionContext, mode: ThemeMode) {
        val entryCountBefore = context.entries.size
        val draft = requireNotNull(context.drafts[mode])
        val minContrast = effectiveMinContrast(context)
        val componentTable = draft.components
        val entries =
            componentTable.entries.map { entry -> enforceEntry(entry, draft, minContrast, context.entries) }

        context.drafts[mode] = draft.copy(components = componentTable.copy(entries = entries))
        markEnforcedPaths(context, mode, entryCountBefore)
    }

    /** Marks every path this pass repaired or flagged as decided by enforcement. */
    private fun markEnforcedPaths(
        context: ResolutionContext,
        mode: ThemeMode,
        entryCountBefore: Int,
    ) {
        val repaired =
            context.entries
                .subList(entryCountBefore, context.entries.size)
                .map { it.path }
                .filter { it.startsWith("components.") || it in context.provenanceFor(mode) }

        context.markProvenance(mode, repaired, TokenOrigin.Enforce)
    }

    private fun effectiveMinContrast(context: ResolutionContext): Float {
        val constraints = context.normalized.control?.constraints
        val authored = constraints?.minContrast?.minRatio ?: DEFAULT_MIN_CONTRAST

        return if (context.environment.highContrast) {
            maxOf(authored, HIGH_CONTRAST_MIN_RATIO)
        } else {
            authored
        }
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

        val finished = enforceGlassContent(validated, draft, minContrast, entries, key)

        return entry.copy(style = finished)
    }

    /**
     * Repairs content contrast over a translucent finish against its worst-case backdrops.
     *
     * The fallback surface is composited over pure black and pure white; content must meet
     * the floor against both extremes (the scrim floor). Pinned content that cannot meet
     * either extreme is reported as a violation instead of being moved.
     */
    private fun enforceGlassContent(
        style: ResolvedStyle,
        draft: ThemeDraft,
        minContrast: Float,
        entries: MutableList<ReportEntry>,
        key: EntryKey,
    ): ResolvedStyle {
        val finish = style.language as? DesignLanguage.Glass

        return if (finish == null) {
            style
        } else {
            enforceGlassFinish(GlassValidation(style, finish, draft, minContrast, entries, key))
        }
    }

    /**
     * Repairs or reports content contrast over one translucent finish against both backdrop
     * extremes (pure black and pure white composited under the fallback surface).
     */
    private fun enforceGlassFinish(validation: GlassValidation): ResolvedStyle {
        val style = validation.style
        val finish = validation.finish
        val entries = validation.entries
        val minContrast = validation.minContrast
        val content = validation.content
        val overBlack = validation.overBlack
        val overWhite = validation.overWhite
        val ratioBlack = validation.ratioBlack
        val ratioWhite = validation.ratioWhite
        val path = validation.path

        return when {
            ratioBlack >= minContrast && ratioWhite >= minContrast -> style

            style.content != null -> {
                val achieved = minOf(ratioBlack, ratioWhite)
                entries +=
                    ReportEntry(
                        path = path,
                        stage = ResolutionStage.Enforce,
                        status = ReportStatus.ContrastViolation,
                        message =
                            "Pinned content over glass finish achieved " +
                                "${formatDeterministic(achieved)} below floor ${formatDeterministic(minContrast)} " +
                                "against a worst-case backdrop; content may not move.",
                        requested = formatDeterministic(minContrast),
                        enforced = formatDeterministic(achieved),
                    )

                style
            }

            else -> {
                val worstBackdrop = if (ratioBlack <= ratioWhite) overBlack else overWhite
                val otherBackdrop = if (ratioBlack <= ratioWhite) overWhite else overBlack
                val firstRepair =
                    ContrastSolver.solve(content, worstBackdrop, minContrast, backgroundLocked = true).foreground
                val repaired =
                    if (contrastRatio(firstRepair, otherBackdrop) >= minContrast) {
                        firstRepair
                    } else {
                        ContrastSolver.solve(content, otherBackdrop, minContrast, backgroundLocked = true).foreground
                    }
                val repairedRatio = minOf(contrastRatio(repaired, overBlack), contrastRatio(repaired, overWhite))

                entries +=
                    ReportEntry(
                        path = path,
                        stage = ResolutionStage.Enforce,
                        status = ReportStatus.OverriddenByConstraint,
                        message =
                            "Glass content repaired against worst-case backdrop to " +
                                "${formatDeterministic(repairedRatio)} (floor ${formatDeterministic(minContrast)}).",
                        requested = formatDeterministic(minContrast),
                        enforced = formatDeterministic(repairedRatio),
                    )

                style.copy(content = repaired)
            }
        }
    }
}

/**
 * Resolved inputs for validating content over one translucent finish.
 *
 * @property style Entry style before translucent validation.
 * @property finish Glass language being enforced.
 * @property draft Draft tree supplying the default content color.
 * @property minContrast Contrast floor for this pair.
 * @property entries Accumulator of report entries.
 * @property key Selector key of the entry being validated.
 */
private data class GlassValidation(
    val style: ResolvedStyle,
    val finish: DesignLanguage.Glass,
    val draft: ThemeDraft,
    val minContrast: Float,
    val entries: MutableList<ReportEntry>,
    val key: EntryKey,
) {
    /** Content to validate: the pinned value, or the token-tree default. */
    val content: Oklch get() = style.content ?: draft.color.content.default

    /** Resolved frost surface for glass validation: explicit override or elevated theme surface. */
    private val effectiveFallback: Oklch get() = finish.fallbackSurface ?: draft.color.surface.elevated

    /** Fallback surface composited over pure black. */
    val overBlack: Oklch get() = mixOklch(BLACK_SCRIM, effectiveFallback, finish.alpha)

    /** Fallback surface composited over pure white. */
    val overWhite: Oklch get() = mixOklch(WHITE_BACKDROP, effectiveFallback, finish.alpha)

    /** Achieved ratio against the black extreme. */
    val ratioBlack: Float get() = contrastRatio(content, overBlack)

    /** Achieved ratio against the white extreme. */
    val ratioWhite: Float get() = contrastRatio(content, overWhite)

    /** Full report path for the content pair. */
    val path: String get() = contrastPath(key, ContrastKind.Content.name.lowercase())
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
            stage = ResolutionStage.Enforce,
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
        ContrastSolver.solve(
            foreground = validation.foregroundValue,
            background = validation.backing,
            minRatio = validation.floor,
            backgroundLocked = !materializeBacking,
        )
    reportOnce(validation) {
        ReportEntry(
            path = validation.path,
            stage = ResolutionStage.Enforce,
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

/**
 * Effective motion constraint: host reduced motion ORs with the authored preference.
 *
 * @param environmentReducedMotion Whether the host environment requests reduced motion.
 * @param authored Motion constraint authored under Control, or null when unspecified.
 * @return The constraint enforcement applies, or null when neither side specifies motion floors.
 */
private fun effectiveMotionConstraint(
    environmentReducedMotion: Boolean,
    authored: MotionConstraint?,
): MotionConstraint? = when {
    environmentReducedMotion ->
        authored?.copy(preferReducedMotion = true)
            ?: MotionConstraint(preferReducedMotion = true)
    else -> authored
}

/** Pure black backdrop extreme for translucent worst-case compositing. */
private val BLACK_SCRIM: Oklch = Oklch(0f, 0f, 0f)

/** Pure white backdrop extreme for translucent worst-case compositing. */
private val WHITE_BACKDROP: Oklch = Oklch(1f, 0f, 0f)

/** Default minimum contrast ratio when Control specifies none. */
private const val DEFAULT_MIN_CONTRAST: Float = 4.5f

/** Minimum contrast ratio applied when the host environment requests high contrast. */
private const val HIGH_CONTRAST_MIN_RATIO: Float = 7f

/** Graphical contrast floor for component border pairs. */
private const val BORDER_MIN_CONTRAST: Float = 3f

/** Default minimum rendered text size in sp when Control specifies none. */
private val DEFAULT_MIN_TEXT_SIZE: SpValue = SpValue(11f)

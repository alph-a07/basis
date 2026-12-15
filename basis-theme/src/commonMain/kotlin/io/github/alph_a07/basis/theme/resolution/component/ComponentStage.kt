package io.github.alph_a07.basis.theme.resolution.component

import io.github.alph_a07.basis.theme.core.ThemeMode
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.resolution.ResolutionContext
import io.github.alph_a07.basis.theme.resolution.ThemeDraft
import io.github.alph_a07.basis.theme.resolution.report.ReportEntry
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.tokens.components.ResolvedComponentEntry
import io.github.alph_a07.basis.theme.tokens.components.ResolvedComponentTable
import io.github.alph_a07.basis.theme.tokens.core.BorderWidthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme
import io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage

/**
 * Selector key of one compiled component entry: a component family with optional variant and state axes.
 *
 * @property component Component family the entry styles.
 * @property variant Variant key within the family, or null for the general axis.
 * @property state Interaction state the entry styles, or null for the general axis.
 */
internal data class EntryKey(
    val component: ComponentId,
    val variant: VariantId?,
    val state: StateId?,
)

/**
 * Builds the stable report path for one component pair, e.g. `components.surface.filled.pressed.content`.
 *
 * @param key Selector key of the compiled entry the pair belongs to.
 * @param leaf Pair leaf name (`content`, `border`), or null for the pair group itself.
 * @return Dotted report path.
 */
internal fun contrastPath(
    key: EntryKey,
    leaf: String?,
): String = buildList {
    add("components")
    add(key.component.name.lowercase())
    key.variant?.let { add(it.name) }
    key.state?.let { add(it.name.lowercase()) }
    leaf?.let { add(it) }
}.joinToString(".")

/**
 * Component stage compiling ordered component rules into the resolved component table.
 *
 * Runs immediately after enforcement inside the pipeline. Compilation materializes every
 * declared variant × state combination (plus the general axes) so lookup is exact. Pair
 * contrast enforcement is a separate concern, owned by the second `EnforceStage` pass.
 */
internal object ComponentStage {
    /**
     * Compiles the component rules of [context] for [mode] into its draft's component table.
     *
     * @param context Resolution context holding component rules and diagnostics.
     * @param mode Target theme mode.
     */
    fun process(context: ResolutionContext, mode: ThemeMode) {
        val draft = requireNotNull(context.drafts[mode])
        val control = context.normalized.control
        val rules = control?.components?.rules.orEmpty()
        val theme =
            ResolvedTheme(
                mode = mode,
                color = draft.color,
                typography = draft.typography,
                spacing = draft.spacing,
                radius = draft.radius,
                depth = draft.depth,
                size = draft.size,
                motion = draft.motion,
                stateAlphas = draft.stateAlphas,
                borderWidth = draft.borderWidth,
            )

        reportRuleClashes(rules, context.entries)

        val entries = compileEntries(EntryScope(context, draft, theme), rules)
        context.drafts[mode] = draft.copy(components = ResolvedComponentTable(entries = entries))
    }

    private fun compileEntries(
        scope: EntryScope,
        rules: List<ComponentRule>,
    ): List<ResolvedComponentEntry> = componentsToCompile(rules).flatMap { (component, componentRules) ->
        val ruleVariants = componentRules.map { it.variant }
        val surfaceDefaults =
            if (component == ComponentId.Surface) {
                DEFAULT_SURFACE_VARIANTS.map { VariantId(it) }
            } else {
                emptyList()
            }
        val variants = (ruleVariants + surfaceDefaults + null).distinct()
        val states = (componentRules.map { it.state } + null).distinct()

        variants.flatMap { variant ->
            states.mapNotNull { state -> compileEntry(scope, rules, EntryKey(component, variant, state)) }
        }
    }

    /** Rule groups plus the surface family, whose variant defaults always compile. */
    private fun componentsToCompile(
        rules: List<ComponentRule>,
    ): Map<ComponentId, List<ComponentRule>> {
        val grouped = rules.groupBy { it.component }

        return if (ComponentId.Surface in grouped) {
            grouped
        } else {
            grouped + (ComponentId.Surface to emptyList())
        }
    }

    private fun compileEntry(
        scope: EntryScope,
        rules: List<ComponentRule>,
        key: EntryKey,
    ): ResolvedComponentEntry? {
        val ruleMerged = mergedPatch(rules, key.component, key.variant, key.state)
        val defaultPatch = defaultSurfacePatch(key)
        val merged =
            if (defaultPatch != null) {
                mergeStylePatches(listOf(defaultPatch, ruleMerged))
            } else {
                ruleMerged
            }

        if (merged == ComponentStylePatch()) {
            return null
        }

        val style = resolveStyle(merged, scope.theme)

        return ResolvedComponentEntry(
            component = key.component,
            variant = key.variant,
            state = key.state,
            style = withLanguage(style, merged, scope),
        )
    }

    /** Resolves the entry language: patch over global intent over tonal. */
    private fun withLanguage(style: ResolvedStyle, merged: ComponentStylePatch, scope: EntryScope): ResolvedStyle {
        val language = merged.language ?: scope.context.normalized.design.language ?: DesignLanguage.Tonal

        return style.copy(language = language)
    }

    /** Compiled-at-resolution default patch for one surface variant, or null when none applies. */
    private fun defaultSurfacePatch(key: EntryKey): ComponentStylePatch? {
        if (key.component != ComponentId.Surface || key.state != null) {
            return null
        }

        return when (key.variant?.name) {
            "default" ->
                ComponentStylePatch(
                    surface = ColorTokenPath.SurfaceDefault,
                    content = ColorTokenPath.ContentDefault,
                    radius = RadiusTokenPath.Level2,
                )

            "elevated" ->
                ComponentStylePatch(
                    surface = ColorTokenPath.SurfaceElevated,
                    content = ColorTokenPath.ContentDefault,
                    radius = RadiusTokenPath.Level2,
                    depth = DepthTokenPath.Level1,
                )

            "recessed" ->
                ComponentStylePatch(
                    surface = ColorTokenPath.SurfaceRecessed,
                    content = ColorTokenPath.ContentDefault,
                    radius = RadiusTokenPath.Level2,
                )

            "outlined" ->
                ComponentStylePatch(
                    surface = ColorTokenPath.SurfaceDefault,
                    content = ColorTokenPath.ContentDefault,
                    border = ColorTokenPath.BorderDefault,
                    radius = RadiusTokenPath.Level2,
                    borderWidth = BorderWidthTokenPath.Default,
                )

            "inverse" ->
                ComponentStylePatch(
                    surface = ColorTokenPath.SurfaceInverse,
                    content = ColorTokenPath.ContentInverse,
                    radius = RadiusTokenPath.Level2,
                )

            else -> null
        }
    }

    private fun reportRuleClashes(
        rules: List<ComponentRule>,
        entries: MutableList<ReportEntry>,
    ) {
        rules
            .groupBy { EntryKey(it.component, it.variant, it.state) }
            .entries
            .filter { it.value.size >= 2 }
            .forEach { (key, group) ->
                val overlapping =
                    PATCH_FIELDS.filter { (_, pinned) -> group.count { pinned(it.patch) } > 1 }.map { it.first }

                if (overlapping.isNotEmpty()) {
                    entries +=
                        ReportEntry(
                            path = contrastPath(key, null),
                            stage = ResolutionStage.Component,
                            status = ReportStatus.Modulated,
                            message =
                                "Component rules clash on ${overlapping.joinToString()}; " +
                                    "the later declaration wins per field.",
                            requested = group.size.toString(),
                            enforced = "1",
                        )
                }
            }
    }

    /**
     * Shared inputs for compiling entries in one mode.
     *
     * @property context Resolution context holding component rules and diagnostics.
     * @property draft Draft tree for the mode being compiled.
     * @property theme Snapshot of the draft fields, used to resolve patch token paths.
     */
    private data class EntryScope(
        val context: ResolutionContext,
        val draft: ThemeDraft,
        val theme: ResolvedTheme,
    )

    /** Patch field names with their pinned predicates, in declaration order. */
    private val PATCH_FIELDS: List<Pair<String, (ComponentStylePatch) -> Boolean>> =
        listOf(
            "surface" to { it.surface != null },
            "content" to { it.content != null },
            "border" to { it.border != null },
            "radius" to { it.radius != null },
            "typography" to { it.typography != null },
            "padding" to { it.padding != null },
            "gap" to { it.gap != null },
            "depth" to { it.depth != null },
            "borderWidth" to { it.borderWidth != null },
            "finish" to { it.finish != null },
            "language" to { it.language != null },
        )
}

/** Surface variant names whose default entries are compiled at resolution. */
private val DEFAULT_SURFACE_VARIANTS: List<String> = listOf("default", "elevated", "recessed", "outlined", "inverse")

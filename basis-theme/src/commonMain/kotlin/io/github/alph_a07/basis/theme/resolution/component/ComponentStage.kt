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
import io.github.alph_a07.basis.theme.tokens.core.ResolvedTheme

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
    ): List<ResolvedComponentEntry> = rules.groupBy { it.component }.entries.flatMap { (component, componentRules) ->
        val variants = (componentRules.map { it.variant } + null).distinct()
        val states = (componentRules.map { it.state } + null).distinct()

        variants.flatMap { variant ->
            states.mapNotNull { state -> compileEntry(scope, rules, EntryKey(component, variant, state)) }
        }
    }

    private fun compileEntry(
        scope: EntryScope,
        rules: List<ComponentRule>,
        key: EntryKey,
    ): ResolvedComponentEntry? {
        val merged = mergedPatch(rules, key.component, key.variant, key.state)

        if (merged == ComponentStylePatch()) {
            return null
        }

        return ResolvedComponentEntry(
            component = key.component,
            variant = key.variant,
            state = key.state,
            style = resolveStyle(merged, scope.theme),
        )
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
        )
}

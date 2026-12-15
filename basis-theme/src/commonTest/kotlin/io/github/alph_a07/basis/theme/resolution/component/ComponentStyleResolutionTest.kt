package io.github.alph_a07.basis.theme.resolution.component

import io.github.alph_a07.basis.theme.intent.BasisIntent
import io.github.alph_a07.basis.theme.intent.ControlIntent
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentId
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentOverrides
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentRule
import io.github.alph_a07.basis.theme.intent.controls.overrides.ComponentStylePatch
import io.github.alph_a07.basis.theme.intent.controls.overrides.StateId
import io.github.alph_a07.basis.theme.intent.controls.overrides.VariantId
import io.github.alph_a07.basis.theme.resolution.report.ReportStatus
import io.github.alph_a07.basis.theme.resolution.report.ResolutionStage
import io.github.alph_a07.basis.theme.resolution.resolve
import io.github.alph_a07.basis.theme.tokens.core.ColorTokenPath
import io.github.alph_a07.basis.theme.tokens.core.DepthTokenPath
import io.github.alph_a07.basis.theme.tokens.core.RadiusTokenPath
import io.github.alph_a07.basis.theme.tokens.core.ResolvedThemePair
import io.github.alph_a07.basis.theme.tokens.core.resolveIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ComponentStyleResolutionTest {

    private fun resolveWithRules(vararg rules: ComponentRule): ResolvedThemePair =
        resolve(
            BasisIntent(
                control =
                    ControlIntent(
                        components = ComponentOverrides(rules = rules.toList()),
                    ),
            ),
        )

    @Test
    fun generalRule_resolvesPinnedFieldsAndLeavesRestNull() {
        val pair =
            resolveWithRules(
                ComponentRule(
                    component = ComponentId.Surface,
                    patch = ComponentStylePatch(surface = ColorTokenPath.SurfaceDefault),
                ),
            )
        val theme = pair.light!!

        val style = theme.components.lookup(ComponentId.Surface)

        assertNotNull(style)
        assertEquals(ColorTokenPath.SurfaceDefault.resolveIn(theme.color), style.surface)
        assertNull(style.content)
        assertNull(style.radius)
    }

    @Test
    fun cascade_mostSpecificLatestRuleWinsPerField() {
        val pair =
            resolveWithRules(
                ComponentRule(
                    component = ComponentId.Surface,
                    patch =
                        ComponentStylePatch(
                            surface = ColorTokenPath.SurfaceDefault,
                            radius = RadiusTokenPath.Level1,
                        ),
                ),
                ComponentRule(
                    component = ComponentId.Surface,
                    state = StateId.Pressed,
                    patch = ComponentStylePatch(surface = ColorTokenPath.SurfaceRecessed),
                ),
                ComponentRule(
                    component = ComponentId.Surface,
                    variant = VariantId.of(TestSurfaceVariant.Filled),
                    patch = ComponentStylePatch(surface = ColorTokenPath.SurfaceElevated),
                ),
                ComponentRule(
                    component = ComponentId.Surface,
                    variant = VariantId.of(TestSurfaceVariant.Filled),
                    state = StateId.Pressed,
                    patch = ComponentStylePatch(radius = RadiusTokenPath.Level2),
                ),
            )
        val theme = pair.light!!

        // variant + state: radius from the most specific rule, surface from the variant rule
        // (variant declared after state at equal specificity, so it wins the field).
        val filledPressed =
            theme.components.lookup(ComponentId.Surface, TestSurfaceVariant.Filled, StateId.Pressed)
        assertNotNull(filledPressed)
        assertEquals(
            ColorTokenPath.SurfaceElevated.resolveIn(theme.color),
            filledPressed.surface,
        )
        assertEquals(RadiusTokenPath.Level2.resolveIn(theme.radius), filledPressed.radius)

        // variant only: variant surface, general radius fallback.
        val filled = theme.components.lookup(ComponentId.Surface, TestSurfaceVariant.Filled)
        assertNotNull(filled)
        assertEquals(ColorTokenPath.SurfaceElevated.resolveIn(theme.color), filled.surface)
        assertEquals(RadiusTokenPath.Level1.resolveIn(theme.radius), filled.radius)

        // state only: state surface beats general.
        val pressed = theme.components.lookup(ComponentId.Surface, state = StateId.Pressed)
        assertNotNull(pressed)
        assertEquals(ColorTokenPath.SurfaceRecessed.resolveIn(theme.color), pressed.surface)

        // general only.
        val general = theme.components.lookup(ComponentId.Surface)
        assertNotNull(general)
        assertEquals(ColorTokenPath.SurfaceDefault.resolveIn(theme.color), general.surface)
        assertEquals(RadiusTokenPath.Level1.resolveIn(theme.radius), general.radius)
    }

    @Test
    fun variantSelector_matchesEnumEntryExactly() {
        val pair =
            resolveWithRules(
                ComponentRule(
                    component = ComponentId.Surface,
                    variant = VariantId.of(TestSurfaceVariant.Recessed),
                    patch = ComponentStylePatch(surface = ColorTokenPath.SurfaceRecessed),
                ),
            )
        val theme = pair.light!!

        val recessed = theme.components.lookup(ComponentId.Surface, TestSurfaceVariant.Recessed)
        assertNotNull(recessed)
        assertEquals(ColorTokenPath.SurfaceRecessed.resolveIn(theme.color), recessed.surface)

        // Other variants resolve to their compiled defaults, never to the recessed rule.
        val elevated = theme.components.lookup(ComponentId.Surface, TestSurfaceVariant.Elevated)
        assertNotNull(elevated)
        assertEquals(ColorTokenPath.SurfaceElevated.resolveIn(theme.color), elevated.surface)
        assertNull(theme.components.lookup(ComponentId.Surface))
    }

    @Test
    fun depthPatch_resolvesDepthSpec() {
        val pair =
            resolveWithRules(
                ComponentRule(
                    component = ComponentId.Surface,
                    patch = ComponentStylePatch(depth = DepthTokenPath.Level3),
                ),
            )
        val theme = pair.light!!

        val style = theme.components.lookup(ComponentId.Surface)

        assertNotNull(style)
        assertEquals(DepthTokenPath.Level3.resolveIn(theme.depth), style.depth)
    }

    @Test
    fun darkModeElevationDepth_liftsSurfaceLightnessMonotonicallyAcrossLevels() {
        fun elevatedDarkLightness(level: DepthTokenPath): Float {
            val pair =
                resolveWithRules(
                    ComponentRule(
                        component = ComponentId.Surface,
                        variant = VariantId.of(TestSurfaceVariant.Elevated),
                        patch =
                            ComponentStylePatch(
                                surface = ColorTokenPath.SurfaceElevated,
                                depth = level,
                            ),
                    ),
                )
            val surfaceEntry =
                pair.dark!!.components.lookup(ComponentId.Surface, TestSurfaceVariant.Elevated)
            return surfaceEntry!!.surface!!.l
        }

        val l1 = elevatedDarkLightness(DepthTokenPath.Level1)
        val l2 = elevatedDarkLightness(DepthTokenPath.Level2)
        val l3 = elevatedDarkLightness(DepthTokenPath.Level3)
        val l4 = elevatedDarkLightness(DepthTokenPath.Level4)

        assertTrue(l2 > l1, "Expected Dark Level2 ($l2) > Level1 ($l1)")
        assertTrue(l3 > l2, "Expected Dark Level3 ($l3) > Level2 ($l2)")
        assertTrue(l4 > l3, "Expected Dark Level4 ($l4) > Level3 ($l3)")
    }

    @Test
    fun clashingRules_reportModulatedEntryAndLaterDeclarationWins() {
        val pair =
            resolveWithRules(
                ComponentRule(
                    component = ComponentId.Surface,
                    patch = ComponentStylePatch(surface = ColorTokenPath.SurfaceDefault),
                ),
                ComponentRule(
                    component = ComponentId.Surface,
                    patch = ComponentStylePatch(surface = ColorTokenPath.SurfaceElevated),
                ),
            )
        val theme = pair.light!!

        assertTrue(
            pair.report.entries.any {
                it.stage == ResolutionStage.Component &&
                    it.status == ReportStatus.Modulated &&
                    it.path == "components.surface"
            },
        )
        val style = theme.components.lookup(ComponentId.Surface)
        assertEquals(ColorTokenPath.SurfaceElevated.resolveIn(theme.color), style?.surface)
    }

    @Test
    fun noRules_lookupReturnsNull() {
        val theme = resolve(BasisIntent()).light!!

        assertNull(theme.components.lookup(ComponentId.Surface))
        assertNull(theme.components.lookup(ComponentId.Surface, TestSurfaceVariant.Filled, StateId.Pressed))
    }
}

/** Stand-in surface variant enum for typed [VariantId] selector tests. */
private enum class TestSurfaceVariant {
    Filled,
    Elevated,
    Recessed,
    Outlined,
}

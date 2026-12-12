package io.github.alph_a07.basis.components.modifiers

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alph_a07.basis.theme.core.DpValue
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import org.junit.Test

/** Unit tests for [basisMinTouchTarget]. */
class TouchTargetModifierTest {

    @Test
    fun basisMinTouchTarget_default_returnsModifier() {
        val modifier = Modifier.basisMinTouchTarget()

        assertNotNull(modifier)
    }

    @Test
    fun basisMinTouchTarget_withDp_returnsModifier() {
        val modifier = Modifier.basisMinTouchTarget(min = 48.dp)

        assertNotNull(modifier)
    }

    @Test
    fun basisMinTouchTarget_withDpValue_returnsModifier() {
        val modifier = Modifier.basisMinTouchTarget(min = DpValue(48f))

        assertNotNull(modifier)
    }

    @Test
    fun effectiveMinTouchTargetDp_belowFloorCallSite_clampsTo48dp() {
        assertEquals(48.dp, effectiveMinTouchTargetDp(callSiteMin = 24.dp, themeConstraintMin = null))
    }

    @Test
    fun effectiveMinTouchTargetDp_unspecifiedCallSite_usesThemeConstraint() {
        assertEquals(56.dp, effectiveMinTouchTargetDp(callSiteMin = Dp.Unspecified, themeConstraintMin = 56.dp))
    }

    @Test
    fun effectiveMinTouchTargetDp_themeConstraintBelowFloor_clampsTo48dp() {
        assertEquals(48.dp, effectiveMinTouchTargetDp(callSiteMin = Dp.Unspecified, themeConstraintMin = 32.dp))
    }

    @Test
    fun effectiveMinTouchTargetDp_aboveFloorCallSite_winsOverThemeConstraint() {
        assertEquals(64.dp, effectiveMinTouchTargetDp(callSiteMin = 64.dp, themeConstraintMin = 56.dp))
    }
}

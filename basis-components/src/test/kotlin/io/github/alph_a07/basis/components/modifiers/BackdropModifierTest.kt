package io.github.alph_a07.basis.components.modifiers

import androidx.compose.ui.Modifier
import kotlin.test.assertNotSame
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Unit tests for [BasisBackdropState] and [Modifier.basisBackdrop]. */
class BackdropModifierTest {

    @Test
    fun backdropStateStartsDetachedAndCreatesDistinctElements() {
        val first = BasisBackdropState()
        val second = BasisBackdropState()

        assertNull(first.graphicsLayer)
        assertNull(first.coordinates)

        val modA = Modifier.basisBackdrop(first)
        val modB = Modifier.basisBackdrop(second)

        assertNotNull(modA)
        assertNotSame(modA, modB)
    }
}

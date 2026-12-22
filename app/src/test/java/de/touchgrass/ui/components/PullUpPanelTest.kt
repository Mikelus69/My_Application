package de.touchgrass.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PullUpPanelTest {
    @Test
    fun `ein kurzer Zug reicht zum Öffnen und Schließen`() {
        assertTrue(panelOpensAfterDrag(wasOpen = false, fraction = 0.2f, velocity = 0f, flingVelocity = 500f))
        assertFalse(panelOpensAfterDrag(wasOpen = true, fraction = 0.8f, velocity = 0f, flingVelocity = 500f))
    }

    @Test
    fun `wer kaum zieht, ändert nichts`() {
        assertFalse(panelOpensAfterDrag(wasOpen = false, fraction = 0.1f, velocity = -400f, flingVelocity = 500f))
        assertTrue(panelOpensAfterDrag(wasOpen = true, fraction = 0.9f, velocity = 400f, flingVelocity = 500f))
    }

    @Test
    fun `ein schneller Wisch entscheidet nach seiner Richtung`() {
        assertTrue(panelOpensAfterDrag(wasOpen = false, fraction = 0.05f, velocity = -800f, flingVelocity = 500f))
        assertFalse(panelOpensAfterDrag(wasOpen = false, fraction = 0.9f, velocity = 800f, flingVelocity = 500f))
        assertFalse(panelOpensAfterDrag(wasOpen = true, fraction = 0.95f, velocity = 800f, flingVelocity = 500f))
    }
}

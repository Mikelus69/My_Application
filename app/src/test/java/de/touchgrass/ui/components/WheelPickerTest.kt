package de.touchgrass.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WheelPickerTest {
    @Test
    fun `am Anfang steht der Startwert in der Mitte`() {
        for (value in listOf(0, 6, 23)) assertEquals(value, wheelValueAt(wheelStartIndex(value, 24), 0, 100, 24))
        for (value in listOf(0, 59)) assertEquals(value, wheelValueAt(wheelStartIndex(value, 60), 0, 100, 60))
    }

    @Test
    fun `nach der letzten Zahl kommt wieder die erste`() {
        assertEquals(0, wheelValueAt(wheelStartIndex(59, 60) + 1, 0, 100, 60))
        assertEquals(23, wheelValueAt(wheelStartIndex(0, 24) - 1, 0, 100, 24))
    }

    @Test
    fun `erst ab einer halben Zeile zählt die nächste Zahl`() {
        val start = wheelStartIndex(6, 24)

        assertEquals(6, wheelValueAt(start, 49, 100, 24))
        assertEquals(7, wheelValueAt(start, 50, 100, 24))
    }

    @Test
    fun `für TalkBack springt das Rad direkt zur gewünschten Zahl`() {
        val start = wheelStartIndex(6, 24)

        assertEquals(start + 3, wheelScrollTarget(9, start, 0, 100, 24))
        assertEquals(9, wheelValueAt(wheelScrollTarget(9, start, 0, 100, 24), 0, 100, 24))
        assertEquals(5, wheelValueAt(wheelScrollTarget(5, start, 60, 100, 24), 0, 100, 24))
    }

    @Test
    fun `das Rad lässt sich in beide Richtungen weit drehen`() {
        val start = wheelStartIndex(0, 60)

        assertTrue(start >= 60 * 100)
        assertTrue(wheelRowCount(60) - start >= 60 * 100)
    }
}

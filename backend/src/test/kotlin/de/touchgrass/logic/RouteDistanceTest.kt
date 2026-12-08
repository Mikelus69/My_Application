package de.touchgrass.logic

import kotlin.test.Test
import kotlin.test.assertEquals

class RouteDistanceTest {
    @Test
    fun `ein Grad Breite sind 111195 Meter`() {
        assertEquals(111195, RouteDistance.meters(listOf(listOf(listOf(0.0, 0.0), listOf(1.0, 0.0)))))
    }

    @Test
    fun `Punkte eines Abschnitts werden zusammengezählt`() {
        assertEquals(111195, RouteDistance.meters(listOf(listOf(listOf(0.0, 0.0), listOf(0.5, 0.0), listOf(1.0, 0.0)))))
        assertEquals(222390, RouteDistance.meters(listOf(listOf(listOf(0.0, 0.0), listOf(1.0, 0.0), listOf(0.0, 0.0)))))
        assertEquals(166792, RouteDistance.meters(listOf(listOf(listOf(59.0, 0.0), listOf(60.0, 0.0), listOf(60.0, 1.0)))))
        assertEquals(Int.MAX_VALUE, RouteDistance.meters(listOf(List(109) { if (it % 2 == 0) listOf(0.0, 0.0) else listOf(0.0, 180.0) })))
    }

    @Test
    fun `Abschnitte werden nicht verbunden`() {
        assertEquals(222390, RouteDistance.meters(listOf(listOf(listOf(0.0, 0.0), listOf(1.0, 0.0)), listOf(listOf(10.0, 0.0), listOf(11.0, 0.0)))))
    }
}

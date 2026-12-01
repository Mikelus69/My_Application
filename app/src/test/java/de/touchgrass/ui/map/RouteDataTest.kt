package de.touchgrass.ui.map

import de.touchgrass.data.dto.RouteDto
import de.touchgrass.testing.testRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.GeoJsonObject
import org.maplibre.spatialk.geojson.Position
import org.maplibre.spatialk.geojson.toJson

class RouteDataTest {
    @Test
    fun `Abschnitte werden zu Linien aus Länge und Breite`() {
        val withLonePoint = RouteDto(listOf(listOf(listOf(47.9, 10.9)), testRoute.segments[0], emptyList()))
        val forMapLibre: GeoJsonObject = testRoute.lines()

        assertEquals(
            listOf(
                listOf(Position(longitude = 11.0, latitude = 48.0), Position(longitude = 11.0, latitude = 48.01)),
                listOf(Position(longitude = 11.0, latitude = 48.1), Position(longitude = 11.02, latitude = 48.11)),
            ),
            testRoute.lines().features.map { it.geometry.coordinates },
        )
        assertEquals(
            listOf(listOf(Position(longitude = 11.0, latitude = 48.0), Position(longitude = 11.0, latitude = 48.01))),
            withLonePoint.lines().features.map { it.geometry.coordinates },
        )
        assertTrue(forMapLibre.toJson().contains("[[11.0,48.0],[11.0,48.01]]"))
    }

    @Test
    fun `Ausschnitt, Start und Ziel umfassen die ganze Strecke`() {
        val withEmptySegments = RouteDto(listOf(emptyList(), testRoute.segments[0], emptyList()))
        val withoutPoints = RouteDto(listOf(emptyList()))

        assertEquals(BoundingBox(west = 11.0, south = 48.0, east = 11.02, north = 48.11), testRoute.boundingBox())
        assertEquals(GeoPoint(48.0, 11.0), testRoute.startPoint())
        assertEquals(GeoPoint(48.11, 11.02), testRoute.endPoint())
        assertEquals(GeoPoint(48.0, 11.0), withEmptySegments.startPoint())
        assertEquals(GeoPoint(48.01, 11.0), withEmptySegments.endPoint())
        assertNull(withoutPoints.boundingBox())
        assertNull(withoutPoints.startPoint())
        assertNull(withoutPoints.endPoint())
    }
}

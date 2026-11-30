package com.issora.core.infrastructure.util;

import com.issora.core.infrastructure.dto.CoordinateDTO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeoUtilsTest {
    private static CoordinateDTO point(double latitude, double longitude) {
        return new CoordinateDTO(latitude, longitude);
    }

    @Test
    void polygonIncludesBothOppositeEdgesAndVerticesButNotOutsidePoints() {
        List<CoordinateDTO> square = List.of(
                point(0, 0), point(0, 2), point(2, 2), point(2, 0), point(0, 0));

        assertTrue(GeoUtils.isPointInside(point(1, 1), square));
        for (CoordinateDTO boundary : List.of(
                point(0, 1), point(2, 1), point(1, 0), point(1, 2),
                point(0, 0), point(0, 2), point(2, 2), point(2, 0))) {
            assertTrue(GeoUtils.isPointInside(boundary, square));
        }
        assertFalse(GeoUtils.isPointInside(point(-1, 1), square));
        assertFalse(GeoUtils.isPointInside(point(3, 1), square));
        assertFalse(GeoUtils.isPointInside(point(1, Math.nextUp(2.0)), square));
        assertTrue(GeoUtils.isPointInside(point(1, Math.nextDown(2.0)), square));
        assertFalse(GeoUtils.isPointInside(point(0, 0), List.of()));
    }

    @Test
    void zonesKeepIndependentMembershipIncludingTheirOverlap() {
        assertTrue(GeoUtils.isPointInsideAndahuaylas(point(-13.634, -73.350)));
        assertTrue(GeoUtils.isPointInsideSanJeronimo(point(-13.634, -73.350)));
        assertTrue(GeoUtils.isPointInsideAndahuaylas(point(-13.637, -73.355)));
        assertFalse(GeoUtils.isPointInsideSanJeronimo(point(-13.637, -73.355)));
        assertFalse(GeoUtils.isPointInsideAndahuaylas(point(-13.638, -73.341)));
        assertTrue(GeoUtils.isPointInsideSanJeronimo(point(-13.638, -73.341)));
        assertFalse(GeoUtils.isPointInsideAndahuaylas(point(0, 0)));
        assertFalse(GeoUtils.isPointInsideSanJeronimo(point(0, 0)));
    }

    @SuppressWarnings("deprecation")
    @Test
    void publicVertexMutationsCannotChangeOfficialZones() {
        CoordinateDTO andahuaylas = CityPolygon.ANDAHUAYLAS_ZONE.get(0);
        CoordinateDTO sanJeronimo = CityPolygon.SAN_JERONIMO_ZONE.get(0);
        double andahuaylasLat = andahuaylas.getLatitude();
        double andahuaylasLon = andahuaylas.getLongitude();
        double sanJeronimoLat = sanJeronimo.getLatitude();
        double sanJeronimoLon = sanJeronimo.getLongitude();

        try {
            andahuaylas.setLatitude(0);
            andahuaylas.setLongitude(0);
            sanJeronimo.setLatitude(0);
            sanJeronimo.setLongitude(0);

            assertEquals(andahuaylasLat, CityPolygon.ANDAHUAYLAS_VERTICES.get(0).latitude());
            assertEquals(andahuaylasLon, CityPolygon.ANDAHUAYLAS_VERTICES.get(0).longitude());
            assertEquals(sanJeronimoLat, CityPolygon.SAN_JERONIMO_VERTICES.get(0).latitude());
            assertEquals(sanJeronimoLon, CityPolygon.SAN_JERONIMO_VERTICES.get(0).longitude());
            assertTrue(GeoUtils.isPointInside(point(0, 0), CityPolygon.ANDAHUAYLAS_ZONE));
            assertTrue(GeoUtils.isPointInsideAndahuaylas(point(-13.634, -73.350)));
            assertTrue(GeoUtils.isPointInsideSanJeronimo(point(-13.634, -73.350)));
            assertFalse(GeoUtils.isPointInsideAndahuaylas(point(0, 0)));
            assertFalse(GeoUtils.isPointInsideSanJeronimo(point(0, 0)));
        } finally {
            andahuaylas.setLatitude(andahuaylasLat);
            andahuaylas.setLongitude(andahuaylasLon);
            sanJeronimo.setLatitude(sanJeronimoLat);
            sanJeronimo.setLongitude(sanJeronimoLon);
        }
    }

    @Test
    void distanceScoreRejectsNonFiniteValuesAndKeepsFiniteContract() {
        for (double invalid : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> GeoUtils.distanceScore(invalid, 10));
            assertThrows(IllegalArgumentException.class, () -> GeoUtils.distanceScore(5, invalid));
        }
        assertEquals(0.5, GeoUtils.distanceScore(5, 0));
        assertEquals(0.5, GeoUtils.distanceScore(5, -10));
        assertEquals(1.0, GeoUtils.distanceScore(0, 10));
        assertEquals(0.5, GeoUtils.distanceScore(5, 10));
        assertEquals(0.0, GeoUtils.distanceScore(20, 10));
    }
}

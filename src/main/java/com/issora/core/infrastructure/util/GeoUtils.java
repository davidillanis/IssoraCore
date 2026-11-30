package com.issora.core.infrastructure.util;

import com.issora.core.infrastructure.dto.CoordinateDTO;

import java.util.List;

public class GeoUtils {
    private static final double EARTH_RADIUS_KM = 6371.0;

    private GeoUtils(){}

    /**
     * Includes points exactly on edges and vertices, without a tolerance for nearby
     * points. The caller's mutable polygon is sampled for this invocation only.
     */
    public static boolean isPointInside(CoordinateDTO dto, List<CoordinateDTO> polygon) {
        return isPointInsideVertices(dto, CityPolygon.snapshot(polygon));
    }

    private static boolean isPointInsideVertices(CoordinateDTO dto, List<CityPolygon.Vertex> polygon) {
        if (polygon.size() < 3) {
            return false;
        }
        double latitude = dto.getLatitude();
        double longitude = dto.getLongitude();

        boolean inside = false;

        for (int i = 0, j = polygon.size() - 1; i < polygon.size(); j = i++) {
            double xi = polygon.get(i).latitude();
            double yi = polygon.get(i).longitude();

            double xj = polygon.get(j).latitude();
            double yj = polygon.get(j).longitude();

            if (onSegment(latitude, longitude, xi, yi, xj, yj)) {
                return true;
            }

            boolean intersect = ((yi > longitude) != (yj > longitude)) && (latitude < (xj - xi) * (longitude - yi) / (yj - yi) + xi);

            if (intersect) {
                inside = !inside;
            }
        }

        return inside;
    }

    private static boolean onSegment(double x, double y, double ax, double ay, double bx, double by) {
        if (ax == bx && ay == by) {
            return x == ax && y == ay;
        }
        if ((x == ax && y == ay) || (x == bx && y == by)) {
            return true;
        }
        return (x - ax) * (by - ay) == (y - ay) * (bx - ax)
                && x >= Math.min(ax, bx) && x <= Math.max(ax, bx)
                && y >= Math.min(ay, by) && y <= Math.max(ay, by);
    }

    public static boolean isPointInsideAndahuaylas(CoordinateDTO dto){
        return isPointInsideVertices(dto, CityPolygon.ANDAHUAYLAS_VERTICES);
    }

    public static boolean isPointInsideSanJeronimo(CoordinateDTO dto){
        return isPointInsideVertices(dto, CityPolygon.SAN_JERONIMO_VERTICES);
    }

    public static double haversineKm(CoordinateDTO point1, CoordinateDTO point2) {
        double latDistance = Math.toRadians(point2.getLatitude() - point1.getLatitude());
        double lonDistance = Math.toRadians(point2.getLongitude() - point1.getLongitude());

        double h = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(point1.getLatitude()))
                * Math.cos(Math.toRadians(point2.getLatitude()))
                * Math.sin(lonDistance / 2)
                * Math.sin(lonDistance / 2);

        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(h));
    }

    public static double distanceScore(double distanceKm, double maxDistanceKm) {
        if (!Double.isFinite(distanceKm) || !Double.isFinite(maxDistanceKm)) {
            throw new IllegalArgumentException("Distances must be finite");
        }
        if (maxDistanceKm <= 0) return 0.5;
        return Math.clamp(1.0 - (distanceKm / maxDistanceKm), 0.0, 1.0);
    }
}

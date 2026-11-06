package com.issora.core.infrastructure.util;

import com.issora.core.infrastructure.dto.CoordinateDTO;

import java.util.List;

public class GeoUtils {
    private static final double EARTH_RADIUS_KM = 6371.0;

    private GeoUtils(){}

    public static boolean isPointInside(CoordinateDTO dto, List<CoordinateDTO> polygon) {
        double latitude= dto.getLatitude();
        double longitude=dto.getLongitude();

        boolean inside = false;

        for (int i = 0, j = polygon.size() - 1; i < polygon.size(); j = i++) {
            double xi = polygon.get(i).getLatitude();
            double yi = polygon.get(i).getLongitude();

            double xj = polygon.get(j).getLatitude();
            double yj = polygon.get(j).getLongitude();

            boolean intersect = ((yi > longitude) != (yj > longitude)) && (latitude < (xj - xi) * (longitude - yi) / (yj - yi) + xi);

            if (intersect) {
                inside = !inside;
            }
        }

        return inside;
    }

    public static boolean isPointInsideAndahuaylas(CoordinateDTO dto){
        return isPointInside(dto, CityPolygon.ANDAHUAYLAS_ZONE);
    }

    public static boolean isPointInsideSanJeronimo(CoordinateDTO dto){
        return isPointInside(dto, CityPolygon.SAN_JERONIMO_ZONE);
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
        if (maxDistanceKm <= 0) return 0.5;
        return Math.clamp(1.0 - (distanceKm / maxDistanceKm), 0.0, 1.0);
    }
}

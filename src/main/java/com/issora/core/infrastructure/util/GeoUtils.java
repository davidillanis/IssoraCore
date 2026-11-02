package com.issora.core.infrastructure.util;

import com.issora.core.infrastructure.dto.CoordinateDTO;

import java.util.List;

public class GeoUtils {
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
}

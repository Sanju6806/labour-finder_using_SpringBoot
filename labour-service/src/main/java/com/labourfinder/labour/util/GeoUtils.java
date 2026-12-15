package com.labourfinder.labour.util;

public final class GeoUtils {

    public static final double EARTH_RADIUS_KM = 6371.0088;
    private static final double KM_PER_DEGREE_LAT = 111.32;

    private GeoUtils() {
    }

    /** Great-circle distance between two points, in kilometres (haversine formula). */
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    /**
     * Bounding box enclosing a circle of radiusKm around (lat, lng): {minLat, maxLat, minLng, maxLng}.
     * Used as a cheap indexed pre-filter before the exact distance check.
     */
    public static double[] boundingBox(double lat, double lng, double radiusKm) {
        double dLat = radiusKm / KM_PER_DEGREE_LAT;
        double cosLat = Math.cos(Math.toRadians(lat));
        // Near the poles the longitude span degenerates; fall back to the full range.
        double dLng = cosLat < 1e-6 ? 180.0 : Math.min(180.0, radiusKm / (KM_PER_DEGREE_LAT * cosLat));
        return new double[]{
                Math.max(-90.0, lat - dLat), Math.min(90.0, lat + dLat),
                Math.max(-180.0, lng - dLng), Math.min(180.0, lng + dLng)
        };
    }
}

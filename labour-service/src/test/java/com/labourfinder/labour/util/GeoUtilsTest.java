package com.labourfinder.labour.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class GeoUtilsTest {

    @Test
    void distanceBetweenBengaluruAndChennaiIsAbout290Km() {
        double km = GeoUtils.distanceKm(12.9716, 77.5946, 13.0827, 80.2707);
        assertThat(km).isCloseTo(290.0, within(5.0));
    }

    @Test
    void distanceToSelfIsZero() {
        assertThat(GeoUtils.distanceKm(17.385, 78.4867, 17.385, 78.4867)).isZero();
    }

    @Test
    void boundingBoxContainsPointsInsideRadius() {
        double[] box = GeoUtils.boundingBox(12.9716, 77.5946, 10);
        // A point ~9 km north must fall inside the box.
        double northLat = 12.9716 + 9 / 111.32;
        assertThat(northLat).isBetween(box[0], box[1]);
        assertThat(box[2]).isLessThan(77.5946);
        assertThat(box[3]).isGreaterThan(77.5946);
    }
}

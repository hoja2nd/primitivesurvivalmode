package dev.primitivesurvival.world.earth;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EarthProjectionTest {
    @Test void polesReflectLatitudeLongitudeHeadingAndMultipleLaps(){
        var north=MAP.foldPoles(100,-MAP.height()*.5-7,180);
        assertEquals(100-MAP.width()*.5,north.x(),1e-9);assertEquals(-MAP.height()*.5+7,north.z(),1e-9);assertEquals(0,north.yaw());assertTrue(north.reflected());
        var south=MAP.foldPoles(100,MAP.height()*.5+7,0);
        assertEquals(100-MAP.width()*.5,south.x(),1e-9);assertEquals(MAP.height()*.5-7,south.z(),1e-9);assertEquals(-180,south.yaw());
        var diagonal=MAP.foldPoles(50,-MAP.height()*.5-3,150);assertEquals(30,diagonal.yaw());
        var laps=MAP.foldPoles(100,MAP.height()*2.+12,45);assertEquals(100,laps.x());assertEquals(12,laps.z());assertEquals(45,laps.yaw());assertFalse(laps.reflected());
    }
    private static final EarthProjection MAP = EarthProjection.EARTH;

    @Test void targetDimensionsAndLandmarkRoundTrips() {
        assertEquals(8192, MAP.width());
        assertEquals(4096, MAP.height());
        for (double[] location : new double[][]{{126.978,37.5665},{86.925,27.988},{-70,-23},{18.4,-33.9},{0,0},{179.99,-16}}) {
            var point = MAP.toWorld(location[0], location[1]);
            var roundTrip = MAP.toGeographic(point.x(), point.z());
            assertEquals(location[0], roundTrip.longitude(), 1e-10);
            assertEquals(location[1], roundTrip.latitude(), 1e-10);
        }
    }

    @Test void eastWestSeamAndMultipleLaps() {
        assertEquals(-4096, MAP.foldX(4096));
        assertEquals(-4095.5, MAP.foldX(4096.5));
        assertEquals(4095.5, MAP.foldX(-4096.5));
        for (int laps : new int[]{-10000,-1,0,1,10000}) assertEquals(123.25, MAP.foldX(123.25 + laps * 8192.0));
        assertEquals(1, MAP.shortestDeltaX(4095.5, -4095.5));
        assertEquals(-1, MAP.shortestDeltaX(-4095.5, 4095.5));
    }

    @Test void northSouthAreDifferentPoles() {
        assertEquals(-2048, MAP.toWorld(0,90).z());
        assertEquals(2048, MAP.toWorld(0,-90).z());
        assertTrue(MAP.insidePoles(-2048));
        assertFalse(MAP.insidePoles(2048));
        assertThrows(IllegalArgumentException.class, () -> MAP.toGeographic(0,2049));
    }

    @Test void scaleAndInvalidInput() {
        var actual = MAP.toWorld(127,37);
        var test = EarthProjection.TEST.toWorld(127,37);
        assertEquals(actual.x()/4, test.x());
        assertEquals(actual.z()/4, test.z());
        assertThrows(IllegalArgumentException.class, () -> new EarthProjection(1000,500));
        assertThrows(IllegalArgumentException.class, () -> MAP.toWorld(0,91));
        assertThrows(IllegalArgumentException.class, () -> MAP.foldX(Double.NaN));
    }
    @Test void legacySaveProjectionRemainsSeparate() {
        assertEquals(32768,EarthProjection.LEGACY.width());assertEquals(16384,EarthProjection.LEGACY.height());
        assertEquals(MAP.toWorld(127,37).x()*4,EarthProjection.LEGACY.toWorld(127,37).x());
        assertEquals(-16384,EarthProjection.LEGACY.foldX(16384));
    }
}

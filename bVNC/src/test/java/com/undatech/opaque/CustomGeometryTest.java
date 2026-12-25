package com.undatech.opaque;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Custom remote display geometry: dimensions are clamped to the protocol minimum.
 */
public class CustomGeometryTest {

    @Test
    public void clampsUnsetAndUndersizedDimensionsUpToTheMinimum() {
        int min = RemoteClientLibConstants.CUSTOM_GEOMETRY_MIN_WIDTH;
        assertEquals(min, RemoteClientLibConstants.clampCustomGeometryDimension(0, min));
        assertEquals(min, RemoteClientLibConstants.clampCustomGeometryDimension(-100, min));
        assertEquals(min, RemoteClientLibConstants.clampCustomGeometryDimension(min - 1, min));
        assertEquals(min, RemoteClientLibConstants.clampCustomGeometryDimension(min, min));
        assertEquals(1024, RemoteClientLibConstants.clampCustomGeometryDimension(1024, min));
    }
}

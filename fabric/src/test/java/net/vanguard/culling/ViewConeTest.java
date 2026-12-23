package net.vanguard.culling;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViewConeTest {
    private static final double FOV = 70.0;
    private static final double TAN_HALF_FOV = Math.tan(Math.toRadians(FOV * 0.5));

    private static ViewCone cone(double fov, double aspect) {
        ViewCone cone = new ViewCone();
        // Facing +Z, screen right is -X, screen up is +Y.
        cone.update(0, 0, 1, -1, 0, 0, 0, 1, 0, fov, aspect);
        return cone;
    }

    @Test
    void centeredPointIsInside() {
        ViewCone cone = cone(FOV, 16.0 / 9.0);
        assertFalse(cone.isOutside(0.0, 0.0, 10.0, 1.0));
        assertEquals(0.0, cone.eccentricity(0.0, 0.0, 10.0), 1.0E-9);
    }

    @Test
    void verticalEdgesUseVerticalFov() {
        ViewCone cone = cone(FOV, 1.0);
        double justInside = TAN_HALF_FOV * 0.99;
        double justOutside = TAN_HALF_FOV * 1.01;
        assertFalse(cone.isOutside(0.0, justInside, 1.0, 1.0));
        assertTrue(cone.isOutside(0.0, justOutside, 1.0, 1.0));
        assertEquals(1.0, cone.eccentricity(0.0, TAN_HALF_FOV, 1.0), 1.0E-9);
    }

    @Test
    void horizontalEdgesUseAspectAwareFov() {
        // At 45 degrees, a particle is inside a 2:1 window but outside a square one.
        assertFalse(cone(FOV, 2.0).isOutside(1.0, 0.0, 1.0, 1.0));
        assertTrue(cone(FOV, 1.0).isOutside(1.0, 0.0, 1.0, 1.0));
        assertFalse(cone(FOV, 16.0 / 9.0).isOutside(0.9, 0.0, 1.0, 1.0));
    }

    @Test
    void particlesBehindCameraAreOutside() {
        ViewCone cone = cone(FOV, 16.0 / 9.0);
        assertTrue(cone.isOutside(0.0, 0.0, -1.0, 1.0));
        assertTrue(cone.isOutside(1.0, 0.0, 0.0, 1.0));
        assertEquals(Double.POSITIVE_INFINITY, cone.eccentricity(0.0, 0.0, -1.0));
    }

    @Test
    void cameraPositionItselfIsNeverOutside() {
        ViewCone cone = cone(FOV, 16.0 / 9.0);
        assertFalse(cone.isOutside(0.0, 0.0, 0.0, 1.0));
        assertEquals(0.0, cone.eccentricity(0.0, 0.0, 0.0), 1.0E-9);
    }

    @Test
    void fovRatioWidensTheCone() {
        ViewCone cone = cone(FOV, 16.0 / 9.0);
        double horizontal = TAN_HALF_FOV * (16.0 / 9.0) * 0.75;
        assertTrue(cone.isOutside(horizontal, 0.0, 1.0, 0.5));
        assertFalse(cone.isOutside(horizontal, 0.0, 1.0, 1.0));
    }

    @Test
    void invalidOrNonPositiveInputNeverCulls() {
        ViewCone cone = new ViewCone();
        assertFalse(cone.isOutside(0.0, 0.0, -5.0, 1.0));
        assertEquals(0.0, cone.eccentricity(1.0, 1.0, 1.0), 1.0E-9);

        ViewCone valid = cone(FOV, 16.0 / 9.0);
        assertFalse(valid.isOutside(100.0, 100.0, 0.1, 0.0));
        assertFalse(valid.isOutside(100.0, 100.0, 0.1, -1.0));

        cone.update(0, 0, 0, -1, 0, 0, 0, 1, 0, FOV, 1.0);
        assertFalse(cone.isValid());
        cone.clear();
        assertFalse(cone.isOutside(0.0, 0.0, -1.0, 1.0));
    }

    @Test
    void rotatedBasisIsRespected() {
        ViewCone cone = new ViewCone();
        // Facing -X, screen right is +Z, screen up is +Y.
        cone.update(-1, 0, 0, 0, 0, 1, 0, 1, 0, 90.0, 1.0);
        assertFalse(cone.isOutside(-1.0, 0.0, 0.9, 1.0));
        assertTrue(cone.isOutside(-1.0, 0.0, 1.1, 1.0));
        assertTrue(cone.isOutside(1.0, 0.0, 0.0, 1.0));
    }

    @Test
    void eccentricityIsOneAtTheNearestEdge() {
        ViewCone cone = cone(FOV, 16.0 / 9.0);
        double tanHalfHorizontal = TAN_HALF_FOV * (16.0 / 9.0);
        assertEquals(1.0, cone.eccentricity(tanHalfHorizontal, 0.0, 1.0), 1.0E-9);
        assertEquals(0.5, cone.eccentricity(tanHalfHorizontal * 0.5, 0.0, 1.0), 1.0E-9);
        // A point well beyond the side edge is capped by the dominant axis, not a circular angle.
        assertEquals(2.0, cone.eccentricity(tanHalfHorizontal * 2.0, 0.0, 1.0), 1.0E-9);
    }
}

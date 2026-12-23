package net.vanguard.culling;

/**
 * Allocation-free representation of the camera's view pyramid for one frame.
 *
 * <p>Minecraft's field of view is vertical; the horizontal field of view depends on the window
 * aspect ratio. Testing particles against a circular cone built from the vertical FOV therefore
 * culls visible particles near the left and right edges of wide windows. This class keeps the
 * camera basis and both half-FOV tangents, so the particle test is an exact, cheap half-space test
 * and the LOD eccentricity is measured in normalized screen space (0 at the center, 1 at the
 * nearest screen edge). Both tests use only dot products, with no square roots or trigonometry in
 * the per-entity and per-particle hot paths.</p>
 */
public final class ViewCone {
    private static final double MIN_HALF_FOV_DEGREES = 10.0;
    private static final double MAX_HALF_FOV_DEGREES = 85.0;
    private static final double MIN_ASPECT_RATIO = 0.25;
    private static final double MAX_ASPECT_RATIO = 8.0;

    private double forwardX;
    private double forwardY;
    private double forwardZ;
    private double rightX;
    private double rightY;
    private double rightZ;
    private double upX;
    private double upY;
    private double upZ;
    private double tanHalfFovX;
    private double tanHalfFovY;
    private boolean valid;

    /**
     * Rebuilds the cone from the camera basis. The basis vectors do not need to be normalized;
     * degenerate input marks the cone invalid so callers never cull against bad data.
     *
     * @param rightX screen-right vector (the negation of the camera's left vector)
     * @param upX    screen-up vector
     * @param fovDegrees vertical field of view in degrees
     * @param aspectRatio window width divided by height
     */
    public void update(
            double forwardX, double forwardY, double forwardZ,
            double rightX, double rightY, double rightZ,
            double upX, double upY, double upZ,
            double fovDegrees, double aspectRatio
    ) {
        double forwardLengthSq = forwardX * forwardX + forwardY * forwardY + forwardZ * forwardZ;
        double rightLengthSq = rightX * rightX + rightY * rightY + rightZ * rightZ;
        double upLengthSq = upX * upX + upY * upY + upZ * upZ;
        if (!(forwardLengthSq > 1.0E-12) || !(rightLengthSq > 1.0E-12) || !(upLengthSq > 1.0E-12)
                || !Double.isFinite(fovDegrees) || !(fovDegrees > 0.0)
                || !Double.isFinite(aspectRatio) || !(aspectRatio > 0.0)) {
            this.valid = false;
            return;
        }

        double inverseForwardLength = 1.0 / Math.sqrt(forwardLengthSq);
        double inverseRightLength = 1.0 / Math.sqrt(rightLengthSq);
        double inverseUpLength = 1.0 / Math.sqrt(upLengthSq);
        this.forwardX = forwardX * inverseForwardLength;
        this.forwardY = forwardY * inverseForwardLength;
        this.forwardZ = forwardZ * inverseForwardLength;
        this.rightX = rightX * inverseRightLength;
        this.rightY = rightY * inverseRightLength;
        this.rightZ = rightZ * inverseRightLength;
        this.upX = upX * inverseUpLength;
        this.upY = upY * inverseUpLength;
        this.upZ = upZ * inverseUpLength;

        double halfFovDegrees = Math.max(MIN_HALF_FOV_DEGREES, Math.min(MAX_HALF_FOV_DEGREES, fovDegrees * 0.5));
        double tanHalfFov = Math.tan(Math.toRadians(halfFovDegrees));
        double clampedAspect = Math.max(MIN_ASPECT_RATIO, Math.min(MAX_ASPECT_RATIO, aspectRatio));
        this.tanHalfFovY = tanHalfFov;
        this.tanHalfFovX = tanHalfFov * clampedAspect;
        this.valid = true;
    }

    /** Marks the cone invalid, for example when there is no camera this frame. */
    public void clear() {
        this.valid = false;
    }

    public boolean isValid() {
        return this.valid;
    }

    /**
     * Returns true when the offset from the camera lies outside the view pyramid, widened by
     * {@code fovRatio}. A non-positive ratio or an invalid cone never culls.
     */
    public boolean isOutside(double dx, double dy, double dz, double fovRatio) {
        if (!this.valid || !(fovRatio > 0.0)) {
            return false;
        }

        double forward = dx * this.forwardX + dy * this.forwardY + dz * this.forwardZ;
        if (forward < 0.0) {
            return true;
        }
        if (forward == 0.0) {
            // The camera position itself is never culled, but a direction exactly perpendicular
            // to the view axis is outside the pyramid.
            return dx != 0.0 || dy != 0.0 || dz != 0.0;
        }

        double horizontal = dx * this.rightX + dy * this.rightY + dz * this.rightZ;
        if (Math.abs(horizontal) > forward * this.tanHalfFovX * fovRatio) {
            return true;
        }
        double vertical = dx * this.upX + dy * this.upY + dz * this.upZ;
        return Math.abs(vertical) > forward * this.tanHalfFovY * fovRatio;
    }

    /**
     * Returns normalized screen-space eccentricity: 0 at the center of the view, 1 at the nearest
     * screen edge, and {@link Double#POSITIVE_INFINITY} behind or exactly beside the camera.
     */
    public double eccentricity(double dx, double dy, double dz) {
        if (!this.valid) {
            return 0.0;
        }

        double forward = dx * this.forwardX + dy * this.forwardY + dz * this.forwardZ;
        if (forward <= 1.0E-9) {
            return dx == 0.0 && dy == 0.0 && dz == 0.0 ? 0.0 : Double.POSITIVE_INFINITY;
        }

        double horizontal = Math.abs(dx * this.rightX + dy * this.rightY + dz * this.rightZ)
                / (forward * this.tanHalfFovX);
        double vertical = Math.abs(dx * this.upX + dy * this.upY + dz * this.upZ)
                / (forward * this.tanHalfFovY);
        return Math.max(horizontal, vertical);
    }
}

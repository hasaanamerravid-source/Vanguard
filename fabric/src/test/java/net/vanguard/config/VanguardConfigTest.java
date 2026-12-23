package net.vanguard.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VanguardConfigTest {
    @Test
    void entityMaxDistanceIsClampedAndNonFiniteValuesFallBackToOff() {
        VanguardConfig config = new VanguardConfig();
        config.entityMaxDistance = 128.0;
        config.validate();
        assertEquals(128.0, config.entityMaxDistance, 0.0);

        config.entityMaxDistance = -10.0;
        config.validate();
        assertEquals(0.0, config.entityMaxDistance, 0.0);

        config.entityMaxDistance = 10_000.0;
        config.validate();
        assertEquals(512.0, config.entityMaxDistance, 0.0);

        config.entityMaxDistance = Double.NaN;
        config.validate();
        assertEquals(0.0, config.entityMaxDistance, 0.0);
    }

    @Test
    void distanceRangesStayOrdered() {
        VanguardConfig config = new VanguardConfig();
        config.occlusionMinDistance = 32.0;
        config.occlusionMaxDistance = 16.0;
        config.lodNearDistance = 100.0;
        config.lodFarDistance = 10.0;
        config.validate();

        assertTrue(config.occlusionMaxDistance > config.occlusionMinDistance);
        assertTrue(config.lodFarDistance >= config.lodNearDistance);
    }

    @Test
    void resetToDefaultsRestoresEveryNewField() {
        VanguardConfig config = new VanguardConfig();
        config.enabled = false;
        config.entityMaxDistance = 96.0;
        config.entityRenderDistance = 0.5;
        config.particleMaxDistance = 32.0;
        config.validate();
        config.resetToDefaults();

        VanguardConfig defaults = new VanguardConfig();
        assertEquals(defaults.enabled, config.enabled);
        assertTrue(config.enabled);
        assertEquals(defaults.entityMaxDistance, config.entityMaxDistance, 0.0);
        assertEquals(0.0, config.entityMaxDistance, 0.0);
        assertEquals(defaults.entityRenderDistance, config.entityRenderDistance, 0.0);
        assertEquals(defaults.particleMaxDistance, config.particleMaxDistance, 0.0);
        assertFalse(config.particleMaxDistance > 0.0);
    }
}

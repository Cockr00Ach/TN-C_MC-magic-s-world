package com.tnc.tnc.mount;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TrailAbilityTest {
    @Test void noAirOrWaterRefresh() {
        for (var a : TrailAbility.values()) {
            assertFalse(a.available(false, false, true, true));
            assertFalse(a.available(true, true, true, true));
            assertTrue(a.available(true, false, true, true));
        }
        assertFalse(TrailAbility.RAINBOW.available(true, false, false, true));
        assertFalse(TrailAbility.FROST.available(true, false, true, false));
    }

    @Test void boundedClockAndReload() {
        for (var a : TrailAbility.values()) {
            int active = 0;
            for (int t = a.cooldown; t > 0; t--) {
                if (a.active(t)) active++;
                assertTrue(a.meter(t) >= 0 && a.meter(t) <= 1);
            }
            assertEquals(a.duration, active);
            assertFalse(a.active(a.restore(Integer.MAX_VALUE)));
            assertEquals(0, a.restore(-1));
            assertEquals(12, a.restore(12));
        }
    }

    @Test void boostCannotExceedTheOriginalUnicornCapOrPersistAfterStopping() {
        var a = TrailAbility.RAINBOW;
        assertEquals(2.5f, a.movement(120, 20, false, false));
        assertEquals(1.5f, a.movement(116, 0, false, false));
        assertEquals(MountMotion.unicornSpeedMultiplier(30), a.movement(88, 30, false, false));
    }

    @Test void terrainAndHeadroomGateTheSpecialties() {
        var g = TrailAbility.CRAG;
        assertEquals(1f, g.jump(100, false));
        assertEquals(1.18f, g.jump(100, true));
        assertEquals(1f, g.jump(56, true));
        var w = TrailAbility.FROST;
        assertEquals(1.7f, w.movement(95, 0, false, false));
        assertEquals(2.04f, w.movement(95, 0, true, false));
        assertTrue(w.movement(95, 0, true, true) < 1);
    }

    @Test void heldAbilityIsNotRepeatedAndDroppedBrakePacketExpires() {
        var input = new TrailAbility.Input();
        input.receive(VoyageMotion.ABILITY);
        assertTrue(input.consumePress());
        input.receive(VoyageMotion.ABILITY);
        assertFalse(input.consumePress());
        input.receive(VoyageMotion.DOWN);
        for(int i=0; i<8; i++) { assertTrue(input.brake()); input.tick(); }
        assertFalse(input.brake());
        input.receive(VoyageMotion.ABILITY);
        input.clear();
        assertFalse(input.consumePress());
    }
}

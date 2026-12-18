package com.tnc.tnc.warrior.forge;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForgeSpiritTest {
    @Test void onePearlSurvivesCoolingAndQuenching() {
        for (var kind : ForgeSpirit.values()) {
            var s = new ForgeSession(ForgePattern.JIAN);
            s.handForged = true;
            s.heat = ForgeSession.FULL_RED-1;
            assertTrue(s.infuse(kind));
            s = ForgeJobData.load(ForgeJobData.save(s));
            assertFalse(s.infuse(ForgeSpirit.TIGER));
            assertTrue(s.takeFromFire());
            s.stage = ForgeSession.Stage.ASSEMBLY;
            s.quenched = true;
            assertTrue(s.beginQuenchReheat());
            assertFalse(s.canInfuse());
            assertSame(kind, ForgeJobData.load(ForgeJobData.save(s)).spirit);
        }
    }

    @Test void firstRedClosesPermanentlyEvenIfHeatFalls() {
        var s = new ForgeSession(ForgePattern.JIAN);
        s.handForged = true;
        s.heat = ForgeSession.FULL_RED-140;
        assertTrue(s.pump());
        assertEquals(ForgeSession.FULL_RED,s.heat);
        assertFalse(s.canInfuse());
        s.tick();
        assertTrue(s.heat < ForgeSession.FULL_RED);
        assertFalse(ForgeJobData.load(ForgeJobData.save(s)).infuse(ForgeSpirit.FOX));
    }

    @Test void oldAndUnknownTagsHaveNoSpirit() {
        var tag = ForgeJobData.save(new ForgeSession(ForgePattern.JIAN));
        assertNull(ForgeJobData.load(tag).spirit);
        tag.putString("Spirit","unknown");
        assertNull(ForgeJobData.load(tag).spirit);
    }
}

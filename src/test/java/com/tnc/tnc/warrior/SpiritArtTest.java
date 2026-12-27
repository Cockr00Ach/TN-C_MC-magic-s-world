package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.forge.ForgeSpirit;
import java.util.EnumSet;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpiritArtTest {
    @Test void playerHitsDoNotSpendTheProcAndSelfEffectsOnlyTriggerOncePerFlight() {
        var self=EnumSet.of(ForgeSpirit.CRANE,ForgeSpirit.TORTOISE,ForgeSpirit.TIGER,ForgeSpirit.FOX,ForgeSpirit.STAG);
        var descriptions=new HashSet<String>();
        for (var spirit:ForgeSpirit.values()) {
            assertTrue(descriptions.add(SpiritArt.description(spirit)),spirit.name());
            var flight=new SpiritArt(spirit);
            assertFalse(flight.activate(true));
            assertTrue(flight.activate(false));
            for(int i=0;i<10;i++) {
                assertEquals(!self.contains(spirit),flight.activate(false),spirit.name());
                assertFalse(flight.activate(true));
            }
            assertTrue(new SpiritArt(spirit).activate(false));
        }
    }
}

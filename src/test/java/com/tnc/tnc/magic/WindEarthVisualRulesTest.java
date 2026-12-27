package com.tnc.tnc.magic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WindEarthVisualRulesTest {
    @Test void everyWindAndEarthChainTierHasADistinctPresentation() {
        int count=0;
        for(var entry:SpellCatalog.all())if((entry.element()==Element.WIND||entry.element()==Element.EARTH)&&entry.chain()!=SpellCatalog.Chain.WIND_BALL&&entry.chain()!=SpellCatalog.Chain.WIND_WEAPON) {
            var spec=WindEarthVisualRules.find(entry.id().getPath());
            assertNotNull(spec,entry.displayName());
            if (entry.chain() == SpellCatalog.Chain.EARTH_SHOT) {
                // The new book combines the old shot and terrain chains. Both effects still have their own rendering.
                assertTrue(spec.kind()==WindEarthVisualRules.EARTH_SHOT || spec.kind()==WindEarthVisualRules.EARTH_MOVE);
            } else {
                assertEquals(entry.tier(),spec.tier());
                int kind=switch(entry.chain()) {
                    case FLIGHT -> WindEarthVisualRules.WIND_FLIGHT;
                    case GALE -> WindEarthVisualRules.WIND_GALE;
                    case EARTH_MOVE -> WindEarthVisualRules.EARTH_MOVE;
                    case EARTH_MUD -> WindEarthVisualRules.EARTH_MUD;
                    case EARTH_RING -> WindEarthVisualRules.EARTH_RING;
                    case EARTH_SOUL -> WindEarthVisualRules.EARTH_SOUL;
                    default -> throw new AssertionError("Unexpected chain: " + entry.chain());
                };
                assertEquals(kind,spec.kind());
            }
            assertTrue(spec.radius()>0 && spec.life()>0);
            count++;
        }
        assertEquals(35,count);assertEquals(count,WindEarthVisualRules.all().size());
        assertNull(WindEarthVisualRules.find("night_hand"));
    }
    @Test void allTierCloudsKeepTheirActualGameplayFootprintAndLifetime() {
        String[] mud={"mud","pit","mire","earth_flow","earth_core_burst"};
        double[] radii={8,9,11,13,16};
        for (int i=0;i<mud.length;i++) {
            var spec=WindEarthVisualRules.find(mud[i]);
            assertEquals(radii[i],spec.radius());
            assertFalse(spec.followsOwner());
            assertEquals(245,spec.life());
        }
        assertEquals(4,WindEarthVisualRules.find("earth_stir").radius());
        assertEquals(7,WindEarthVisualRules.find("earth_rift").radius());
        assertEquals(9,WindEarthVisualRules.find("star_quake").radius());
    }
    @Test void aCompleteFieldHasReadableHoldAndSmoothArrivalAndDeparture() {
        assertEquals(0,WindEarthVisualRules.envelope(0,240));
        assertEquals(1,WindEarthVisualRules.envelope(8,240));
        assertEquals(1,WindEarthVisualRules.envelope(200,240));
        assertEquals(0,WindEarthVisualRules.envelope(240,240));
        float last=0;
        for(int i=0;i<=80;i++){float value=WindEarthVisualRules.envelope(i/10.0,240);assertTrue(value>=last);last=value;}
    }
    @Test void windLordReadsAsALeaderWithSmallerEscorts() {
        assertTrue(WindEarthVisualRules.spiritScale(5,0)>WindEarthVisualRules.spiritScale(5,1));
        assertEquals(1,WindEarthVisualRules.spiritScale(4,0));
    }
}

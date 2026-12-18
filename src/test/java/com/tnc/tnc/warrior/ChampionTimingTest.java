package com.tnc.tnc.warrior;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChampionTimingTest {
    @Test void signalOnlyPrecedesContact(){
        assertEquals(0,ChampionTiming.flash(11));
        assertEquals(1,ChampionTiming.flash(7));
        assertEquals(0,ChampionTiming.flash(0));
        assertEquals(0,ChampionTiming.flash(-1));
    }

    @Test void reactionsHaveTimeToRecover(){
        assertEquals(0,ChampionTiming.kneel(0));
        assertEquals(1,ChampionTiming.kneel(4));
        assertEquals(0,ChampionTiming.kneel(ChampionTiming.KNEEL));
        assertTrue(ChampionTiming.BRACE_GAP>ChampionTiming.KNEEL);
        assertEquals(1,ChampionTiming.taunt(12));
        assertEquals(0,ChampionTiming.taunt(ChampionTiming.TAUNT));
        assertTrue(ChampionTiming.TAUNT_GAP>ChampionTiming.TAUNT);
    }

    @Test void everyWeaponReturnsToGripBeforeImpact(){
        for(var branch:WarriorWeaponRanks.Branch.values())for(int wave=1;wave<=2;wave++){
            float max=0;
            for(int i=0;i<=100;i++){
                float angle=ChampionTiming.flourish(branch,wave,i*.01);
                max=Math.max(max,Math.abs(angle));
                if(i==0 || i>=72)assertEquals(0,angle%360,.01,branch.name());
            }
            assertTrue(max>=35);
        }
    }
}

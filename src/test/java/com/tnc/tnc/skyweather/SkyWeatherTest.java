package com.tnc.tnc.skyweather;

import java.util.HashSet;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SkyWeatherTest {
    @Test void twelveDistinctPhasesAndYearRollover(){
        var colors=new HashSet<Integer>();
        for(int i=0;i<96;i++){
            var phase=SkyPhase.at(i);
            assertSame(SkyPhase.ALL[i/8],phase);
            assertEquals(i>=72,phase.winter());
            colors.add(SkyPhase.tint(0x589877,phase.leaves));
        }
        assertEquals(12,colors.size());
        assertSame(SkyPhase.EARLY_SPRING,SkyPhase.at(96));
        assertSame(SkyPhase.LATE_WINTER,SkyPhase.at(-1));
    }

    @Test void increasingCadenceAndExpiry(){
        int prior=0;
        for(int mode=1;mode<=3;mode++){
            Storm storm=new Storm();
            Random random=new Random(28);
            storm.start(mode,12000,true);
            int hits=0;
            for(int tick=0;tick<12000;tick++){
                storm.advance(random,false,false,false);
                if(storm.strike(random))hits++;
            }
            assertTrue(hits>prior);
            assertEquals(0,storm.mode);
            assertFalse(storm.strike(random));
            prior=hits;
        }
    }

    @Test void winterOnlyBlizzardAndStop(){
        var random=new Random(55);
        var storm=new Storm();
        for(int i=0;i<20000;i++) storm.advance(random,false,false,true);
        assertEquals(0,storm.mode);
        for(int i=0;i<20000 && storm.mode==0;i++)storm.advance(random,true,false,true);
        assertEquals(Storm.BLIZZARD,storm.mode);
        assertFalse(storm.strike(random));
        storm.advance(random,false,false,true);
        assertEquals(0,storm.mode);
        storm.start(3,2400,true);
        assertTrue(storm.strike(random));
        storm.start(0,0,true);
        assertFalse(storm.strike(random));
    }
}

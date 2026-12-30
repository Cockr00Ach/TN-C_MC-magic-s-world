package com.tnc.tnc.tribe;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;
import static com.tnc.tnc.tribe.ArcheryRules.*;
import static com.tnc.tnc.tribe.TribeRules.*;
import static com.tnc.tnc.tribe.TribeRules.Gift.*;

class TribeChallengeTest {
    @Test void allFiveStationsFaceDistinctTargetsAtIncreasingRanges(){
        var distances=new HashSet<Integer>();
        for(int shot=0;shot<SHOTS;shot++){
            assertEquals(8+3*shot,distance(shot));
            assertTrue(distances.add(distance(shot)));
            assertEquals(10,rings(shot,4.5,targetZ(shot)+.5));
        }
    }
    @Test void everyAuthoredFaceHasTwentyOneBlocksAndFiveSupports(){
        int count=0;
        for(int y=-3;y<=2;y++)for(int z=-2;z<=2;z++){
            if(part(z,y)!=null)count++;
            assertEquals(part(z,y),part(-z,y));
        }
        assertEquals(26,count);
        assertNull(part(2,2));
        assertEquals(Part.POST,part(0,-3));
        assertEquals(Part.HAY,part(-2,-3));
        assertEquals(Part.HEART,part(0,0));
        assertEquals(Part.GOLD,part(0,2));
        assertEquals(Part.RED,part(2,-1));
    }
    @Test void easyHasAVisibleReactionWindowAndDoesNotDodge(){
        var e=Difficulty.EASY;var h=Difficulty.HARD;
        assertTrue(e.speed<h.speed&&e.lead<h.lead&&e.bolt<h.bolt);
        assertTrue(e.reload>h.reload&&e.warning>h.warning);
        assertFalse(e.dodges);assertTrue(h.dodges);
    }
    @Test void onlyAnUnclaimedHardVictoryAllowsClaiming(){
        for(int f=0;f<16;f++){
            assertEquals((f&HARD_VICTORY)!=0&&!RIDERS.earned(f),claimable(f));
            assertFalse(claimable(f|RIDERS.bit));
            assertEquals(FOREST.earned(f),FOREST.earned(f|RIDERS.bit));
            assertEquals(SEA.earned(f),SEA.earned(f|HARD_VICTORY));
        }
    }
    @Test void repeatedRescuesOrSaplingsCannotCountAsDistinct(){
        for(int mask=0;mask<7;mask++)assertFalse(complete(mask|mask));
        assertTrue(complete(4|2|1));
    }
    @Test void everyPatrolHasFourDifferentStones(){
        for(int first=0;first<4;first++)for(int dir:new int[]{1,-1}){
            var seen=new HashSet<Integer>();
            for(int i=0;i<4;i++)assertTrue(seen.add(patrolPost(first,dir,i,4)));
            assertEquals(first,patrolPost(first,dir,4,4));
        }
    }
    @Test void naturalRecoveryIsExactlyFiftyPercentFasterOverEachCycle(){
        for(int interval:new int[]{10,80}){
            int elapsed=0;
            for(int phase=0;phase<3;phase++)elapsed+=healInterval(interval,phase);
            assertEquals(interval*2,elapsed);
        }
    }
}

package com.tnc.tnc.tribe;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.tnc.tnc.tribe.ArcheryRules.*;

class ArcheryRulesTest {
    @Test void fiveCentresAreScoredOnTheFaceOfTheRightTarget(){
        for(int i=0;i<5;i++){
            assertEquals(10,rings(i,4.5,-11.5+i*6));
            assertEquals(0,rings(i,4.5,-11.5+((i+1)%5)*6));
        }
    }
    @Test void impactRadiusScalesAcrossAndDownTheFace(){
        for(int r=0;r<=10;r++){
            assertEquals(10-r,rings(2,4.5-r*.25,.5));
            assertEquals(10-r,rings(2,4.5,.5+r*.25));
        }
        assertEquals(0,rings(2,6.5,2.5));
    }
    @Test void missesConsumeArrowsAndCannotBeReplayed(){
        Round r=new Round();
        assertEquals(0,r.record(0,7));
        for(int i=0;i<3;i++)assertEquals(0,r.record(10,7));
        assertEquals(1,r.record(6,7));
        assertEquals(36,r.points);
        assertThrows(IllegalStateException.class,()->r.record(10,0));
    }
    @Test void tieDoesNotWin(){
        Round r=new Round();
        for(int i=0;i<4;i++)assertEquals(0,r.record(8,8));
        assertEquals(-1,r.record(8,8));
    }
    @Test void crossingAnyEdgeLosesInBothArenas(){
        for(int w:new int[]{8,15})for(int sign:new int[]{-1,1}){
            assertTrue(inField(sign*w,15*sign,w));
            assertFalse(inField(sign*(w+.01),0,w));
            assertFalse(inField(0,15.01*sign,w));
        }
    }
    @Test void aLastArrowDoesNotOverrideLeavingOrSwitchingMounts(){
        assertEquals(-1,result(5,4,true,false,100));
        assertEquals(-1,result(5,4,false,true,100));
        assertEquals(1,result(5,4,true,true,100));
        assertEquals(-1,result(4,5,true,true,100));
        assertEquals(0,result(4,4,true,true,READY+LIMIT-1));
        assertEquals(-1,result(4,4,true,true,READY+LIMIT));
    }
}

package com.tnc.tnc.dark;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SoulRulesTest {
    @Test void battleSoulsOutrankEvenHighRankPassiveBodies(){
        var passive=new SoulRules.Candidate("animal",4,false,40);
        var weak=new SoulRules.Candidate("weak",2,true,3);
        var strong=new SoulRules.Candidate("strong",1,true,9);
        var near=new SoulRules.Candidate("near",1,true,8);
        var all=java.util.List.of(strong,passive,weak,near);
        assertSame(strong,SoulRules.select(all,5000,true,n->0));
        assertSame(strong,SoulRules.select(all,5000,false,n->n-1));
        assertSame(near,SoulRules.select(all,5000,false,n->0));
    }
    @Test void protectsOtherSlotsAndStillSummonsAnimals(){
        var cheap=new SoulRules.Candidate("cow",1,false,0);
        var elite=new SoulRules.Candidate("elite",3,true,15);
        var all=java.util.List.of(cheap,elite);
        assertSame(cheap,SoulRules.select(all,SoulRules.budget(299,3,25),true,n->0));
        assertSame(elite,SoulRules.select(all,SoulRules.budget(300,3,25),true,n->0));
        assertSame(cheap,SoulRules.select(all,25,false,n->0));
    }
    @Test void lockRequiresBothTimeAndFreshKills() {
        assertFalse(SoulRules.recovered(599,600,25,1));
        assertFalse(SoulRules.recovered(601,600,24,1));
        assertTrue(SoulRules.recovered(600,600,25,1));
        for(int tier=1;tier<=5;tier++) {
            int count=SoulRules.count(tier);
            for(int i=0;i<count;i++)assertFalse(SoulRules.wiped(count,i));
            assertTrue(SoulRules.wiped(count,count));
        }
        assertFalse(SoulRules.wiped(0,0));
    }
    @Test void costAndRecovery(){
        int[] values={5,20,50,250,1000};
        for(int t=1;t<=5;t++){
            assertEquals(values[t-1],SoulRules.value(t));
            assertEquals(values[t-1]*5,SoulRules.cost(t));
            assertTrue(SoulRules.capacity(t)>=SoulRules.count(t)*SoulRules.cost(t));
            assertFalse(SoulRules.recovered(900,600,SoulRules.required(t)-1,t));
            assertTrue(SoulRules.recovered(600,600,SoulRules.required(t),t));
        }
        assertEquals(125,SoulRules.count(1)*SoulRules.cost(1));
        assertEquals(25,SoulRules.budget(125,5,25));
        assertEquals(4999,SoulRules.budget(5024,2,25));
    }
    @Test void rosterAndBloodShares() {
        int[] expected={5,3,3,2,2};
        for(int t=1;t<=5;t++) {
            int n=SoulRules.count(t);
            assertEquals(expected[t-1],n);
            assertEquals(30-30/n,SoulRules.health(30,n,1));
            assertEquals(2f,SoulRules.health(30,n,n));
        }
    }
    @Test void expirationAndDeath() {
        assertEquals(30f,SoulRules.health(30,3,0));
        assertEquals(20f,SoulRules.health(30,3,1));
        assertEquals(10f,SoulRules.health(30,3,2));
        for(int n=1;n<=3;n++) assertEquals(2f,SoulRules.health(30,n,n));
    }
    @Test void thresholdsAndPool() {
        assertEquals(15f,SoulRules.threshold(100,1000));
        assertEquals(1,SoulRules.rank(20,false,false));
        assertEquals(4,SoulRules.rank(200,true,false));
        assertEquals(5,SoulRules.rank(200,true,true));
        for(int i=1;i<5;i++)assertTrue(SoulRules.weight(i+1)>SoulRules.weight(i));
    }
}

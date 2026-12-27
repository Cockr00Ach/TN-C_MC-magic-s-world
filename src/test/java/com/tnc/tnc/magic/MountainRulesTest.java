package com.tnc.tnc.magic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MountainRulesTest {
    @Test void regenerationRespectsShieldCap() {
        assertEquals(0f,MountainRules.renew(0,5,0));
        assertEquals(1f,MountainRules.renew(0,1,1));
        assertEquals(4f,MountainRules.renew(3,1,5));
        assertEquals(32f,MountainRules.renew(31,5,5));
        assertEquals(38f,MountainRules.renew(38,5,5));
    }
    @Test void synergyAndBossCaps() {
        for(int t=1;t<=5;t++) {
            for(int s=1;s<=5;s++) {
                assertTrue(MountainRules.bonus(t,s,20,false)>MountainRules.bonus(t,s-1,20,false));
                assertTrue(MountainRules.recovery(t,s)>MountainRules.recovery(t,s-1));
                assertTrue(MountainRules.bonus(t,s,100000,true)<MountainRules.bonus(t,s,100000,false));
                assertEquals(MountainRules.bonus(t,s,100000,true),MountainRules.bonus(t,s,1000000,true));
            }
        }
        assertEquals(1f,MountainRules.recovery(1,0));
        assertEquals(5f,MountainRules.recovery(5,5));
    }
}

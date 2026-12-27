package com.tnc.tnc.magic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MaulRulesTest {
    @Test void chainResets(){
        assertEquals(1,MaulRules.step(0,0));
        assertEquals(2,MaulRules.step(1,0));
        assertEquals(3,MaulRules.step(2,20));
        assertEquals(1,MaulRules.step(3,0));
        assertEquals(1,MaulRules.step(2,21));
    }
    @Test void impactScales(){
        for(int t=1;t<=5;t++){
            assertTrue(MaulRules.damage(t,1)>0);
            assertTrue(MaulRules.damage(t,3)>MaulRules.damage(t,2));
            assertTrue(MaulRules.damage(t,2)>MaulRules.damage(t,1));
        }
        for(int i=1;i<=3;i++)assertTrue(MaulRules.delay(i)>=10);
    }
}

package com.tnc.tnc.magic.thunderseal;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.tnc.tnc.magic.thunderseal.ThunderSealRules.*;

class SealLayoutTest {
    @Test void latticeIsConnectedWithNoCoincidentNodes() {
        for(int tier=1;tier<=5;tier++) {
            int edges=0;
            for(int i=0;i<count(tier);i++) {
                boolean connected=i==0;
                double r=nodeRadius(tier,i);
                assertTrue(r<=radius(tier));
                for(int j=0;j<i;j++) {
                    assertEquals(link(tier,i,j),link(tier,j,i));
                    if(link(tier,i,j)){edges++;connected=true;}
                    double s=nodeRadius(tier,j);
                    assertTrue(r*r+s*s-2*r*s*Math.cos(angle(tier,i)-angle(tier,j))>1);
                }
                assertTrue(connected);
            }
            assertEquals(new int[]{0,0,1,3,12,15}[tier],edges);
        }
        assertEquals(4,nodeRadius(5,8));
    }
}

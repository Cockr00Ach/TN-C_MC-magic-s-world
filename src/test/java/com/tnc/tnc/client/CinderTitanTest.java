package com.tnc.tnc.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.tnc.tnc.magic.fire.TitanTiming.*;

class CinderTitanTest {
    @Test void scaleAndImpacts(){
        assertEquals(16.2,grip(GIANT_BREATH),1e-5);
        for(int tick:new int[]{25,43,56}){
            assertTrue(shake(tick,5)>1);
            assertTrue(shake(tick,5)>shake(tick,40));
            assertEquals(0,shake(tick,64));
        }
        assertEquals(0,shake(7,5));
        assertEquals(0,shake(GIANT_GRAB,5));
    }
    @Test void phasesAndGeometry(){
        assertEquals(0,lift(GIANT_GRAB));
        assertEquals(1,lift(GIANT_BREATH));
        for(int age=0;age<179;age++){
            int[] count={0};
            var titan=new CinderTitan(age,(a,b,c,d,rgb,alpha)->{
                assertTrue(Double.isFinite(a.lengthSqr()+b.lengthSqr()+c.lengthSqr()+d.lengthSqr()));
                assertTrue(alpha>=0&&alpha<=1);
                count[0]++;
            });
            titan.body();
            if(age>=GIANT_END)assertEquals(0,count[0]);
            titan.fire();
            if(age==119)assertTrue(count[0]>10000);
            titan.radiance((p,w,h,c,a)->{
                assertTrue(Double.isFinite(p.lengthSqr())&&w>0&&h>0&&a>=0&&a<=1);
                count[0]+=16;
            });
            assertTrue(count[0]<14000);
        }
    }
}

package com.tnc.tnc.warrior.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StaffFlowerTest {
    @Test void bothDirectionsKeepAContinuousGripAndFinishOnWholeTurns(){
        for(boolean idle:new boolean[]{true,false}){
            int end=idle?StaffFlower.LONG:StaffFlower.SHORT;
            float min=0,max=0,pass=0;
            var prev=StaffFlower.REST;
            for(int i=0;i<end;i++){
                var f=StaffFlower.sample(i,idle,0);
                assertEquals(-f.spin(),StaffFlower.sample(i,idle,1).spin(),.001);
                assertTrue(Math.abs(f.spin()-prev.spin())<90);
                assertTrue(f.release()>=f.pass());
                min=Math.min(min,f.bank());
                max=Math.max(max,f.bank());
                pass=Math.max(pass,f.pass());
                prev=f;
            }
            assertEquals(idle?1800:1080,prev.spin(),.001);
            assertTrue(min < -35 && max > 35);
            assertEquals(1,pass,.001);
            assertEquals(0,prev.blend(StaffFlower.REST,.5f).spin(),.001);
            assertSame(StaffFlower.REST,StaffFlower.sample(end,idle,0));
        }
    }
}

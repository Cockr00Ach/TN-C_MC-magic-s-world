package com.tnc.tnc.light;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WingWardTest {
    @Test void windows(){
        for(int t=4;t<=5;t++){
            var w=new WingWard();
            int seconds=t==4?18:20, immune=t==4?60:100;
            w.refresh(100,t,seconds);
            assertTrue(w.immune(100+immune-1));
            assertFalse(w.immune(100+immune));
            assertEquals(t==4?.20f:.15f,w.factor(100+immune));
            assertEquals(0,w.heal(119));
            assertEquals(t==4?2:4,w.heal(120));
            assertEquals(0,w.heal(120));
            assertEquals(1f,w.factor(100+seconds*20));
            assertEquals(0,w.heal(100+seconds*20));
        }
    }
    @Test void overlap(){
        var w=new WingWard();
        w.refresh(100,5,20);
        w.refresh(110,4,18);
        assertTrue(w.immune(199));
        assertEquals(4,w.heal(120));
        w.refresh(400,4,18);
        assertEquals(5,w.tier(499));
        assertEquals(4,w.tier(500));
        assertEquals(0,w.tier(760));
    }
}

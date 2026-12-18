package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorWeaponRanks;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HandlingStyleTest {
    @Test void catalogueHasDistinctDrawsAndReturnsToGuard(){
        var draws=new HashSet<HandlingStyle.Frame>();
        for(var entry:WarriorWeaponRanks.catalogue()){
            var style=HandlingStyle.select(entry.id(),entry.branch());
            draws.add(style.sample(0,0,100,100,0,0,0,0));
            var f=style.sample(100,50,100,100,0,0,0,0);
            for(float component:new float[]{f.pitch(),f.yaw(),f.roll(),f.lift(),f.reach(),f.inward(),f.brace()})
                assertEquals(0,component,.0001f,entry.id());
        }
        assertEquals(HandlingStyle.values().length,draws.size());
    }

    @Test void spinsEndOnFullTurnsAndNeverSkipHalfATurn(){
        for(var s:HandlingStyle.values())for(int variant=0;variant<4;variant++){
            assertEquals(0,s.spin(0,variant),.001f);
            for(int i=1;i<40;i++)
                assertTrue(Math.abs(s.spin(i,variant)-s.spin(i-1,variant))<180,s.name());
            assertEquals(0,s.spin(40,variant)%360,.001f);
        }
        assertEquals(360,HandlingStyle.JIAN.spin(24,2),.01);
        assertEquals(-1080,HandlingStyle.SABRE.spin(25,3),.01);
        assertEquals(360,HandlingStyle.LANCE.spin(15,0),.01);
        assertEquals(0,HandlingStyle.LANCE.spin(24,0),.01);
        assertEquals(360,HandlingStyle.JIAN.spin(9,0),.01);
        assertEquals(-360,HandlingStyle.JIAN.spin(9,1),.01);
    }
}

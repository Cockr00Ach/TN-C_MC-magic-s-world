package com.tnc.tnc.warrior.client;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorComboGuardTest {
    @Test void shortTapThenCameraSwitch() {
        for(int k:new int[]{1,2}) {
            var g=new WarriorComboGuard();
            assertEquals(k,g.event(k==1,k==2,true,false,true));
            assertEquals(k,g.event(k==1,k==2,false,true,false));
            assertEquals(k,g.beforeVanilla(false));
            assertEquals(0,g.beforeVanilla(false));
        }
    }
    @Test void heldThroughRepeatAndRelease() {
        var g=new WarriorComboGuard();
        g.event(true,false,true,false,true);
        assertEquals(3,g.beforeVanilla(true));
        assertEquals(1,g.event(true,false,false,false,false));
        assertEquals(1,g.beforeVanilla(false));
        assertEquals(1,g.beforeVanilla(false));
        g.event(true,false,false,true,false);
        assertEquals(1,g.beforeVanilla(false));
        assertEquals(0,g.beforeVanilla(false));
    }
    @Test void nonCombatAndLogoutDoNotStealKeys() {
        var g=new WarriorComboGuard();
        assertEquals(0,g.event(false,true,true,false,false));
        assertEquals(0,g.beforeVanilla(false));
        assertEquals(3,g.event(true,true,true,false,true));
        g.clear();
        assertEquals(0,g.beforeVanilla(false));
    }
}

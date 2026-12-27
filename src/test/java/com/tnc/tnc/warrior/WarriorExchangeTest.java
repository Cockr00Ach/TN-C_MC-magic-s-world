package com.tnc.tnc.warrior;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.EnumSet;

class WarriorExchangeTest {
    @Test void perfectDoesNotIncludeReleaseGraceOrFutureInputs(){
        assertFalse(WarriorExchange.precise(-1));
        assertTrue(WarriorExchange.precise(0));
        assertTrue(WarriorExchange.precise(5));
        assertFalse(WarriorExchange.precise(6));
        assertFalse(WarriorExchange.precise(Long.MAX_VALUE));
    }
    @Test void finisherThresholdIsRelativeAndCapped(){
        assertTrue(WarriorExchange.vulnerable(3,20));
        assertFalse(WarriorExchange.vulnerable(4,20));
        assertFalse(WarriorExchange.vulnerable(16,500));
        assertFalse(WarriorExchange.vulnerable(0,20));
        var moves=EnumSet.noneOf(WarriorAnimation.class);
        for(var b:WarriorWeaponRanks.Branch.values())assertTrue(moves.add(WarriorExchange.finish(b)));
    }
    @Test void releaseAlwaysAdvancesAndDoesNotOvershoot(){
        var front=new net.minecraft.world.phys.Vec3(0,0,1);
        for(var kind:WarriorLineMotifs.Motif.values()){
            double z=WarriorSpiritFlight.path(kind,front,WarriorSpiritFlight.WINDUP).z;
            for(int i=WarriorSpiritFlight.WINDUP+1;i<=WarriorSpiritFlight.LIFE;i++){
                double next=WarriorSpiritFlight.path(kind,front,i).z;
                assertTrue(next>z,kind.name());
                z=next;
            }
        }
    }
}

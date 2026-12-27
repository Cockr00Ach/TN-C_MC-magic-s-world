package com.tnc.tnc.warrior;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorFootworkTest {
    @Test void advancedChainsConnectBeforeRecoveryAndReturnFacingForward(){
        for(var branch:WarriorWeaponRanks.Branch.values()){
            for(int slot=0;slot<3;slot++)assertNull(WarriorFootwork.of(branch,slot));
            for(int slot=3;slot<=6;slot++){
                var move=WarriorFootwork.of(branch,slot);
                assertNotNull(move);
                assertEquals(0,move.rotation(0),.001);
                assertEquals(0,move.rotation(1)%360,.001);
                var family=switch(branch){
                    case HALBERD->WarriorWeaponFamily.SPEAR;
                    case SCYTHE->WarriorWeaponFamily.GREATSWORD;
                    default->WarriorWeaponFamily.valueOf(branch.name());
                };
                var skill=WarriorCombos.bySlot(family,slot);
                if(skill!=null)assertTrue(move.contact<skill.animation().durationTicks(),skill.id());
            }
        }
    }
}

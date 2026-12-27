package com.tnc.tnc.warrior;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorThreeAttackTest {
    @Test void bowReservesAttackForStrideAndKeepsTwoChargePatterns(){
        for(var move:WarriorMove.values()){
            assertEquals(move!=WarriorMove.HORIZONTAL,BowChargeRules.accepts(WarriorWeaponFamily.BOW,move));
            for(var family:WarriorWeaponFamily.values())if(family.melee())
                assertEquals(move==WarriorMove.HORIZONTAL,BowChargeRules.accepts(family,move));
        }
        assertEquals(1,BowChargeRules.arrows(WarriorMove.LEFT));
        assertEquals(3,BowChargeRules.arrows(WarriorMove.RIGHT));
        assertNotEquals(BowChargeRules.name(WarriorMove.LEFT),BowChargeRules.name(WarriorMove.RIGHT));
    }
}

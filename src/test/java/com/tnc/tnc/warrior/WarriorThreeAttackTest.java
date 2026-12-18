package com.tnc.tnc.warrior;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorThreeAttackTest {
    @Test void eachBowDirectionHasAChargeAndSeparateProjectilePattern(){
        for(var move:WarriorMove.values()){
            assertTrue(BowChargeRules.accepts(WarriorWeaponFamily.BOW,move));
            for(var family:WarriorWeaponFamily.values())if(family.melee())
                assertEquals(move==WarriorMove.HORIZONTAL,BowChargeRules.accepts(family,move));
        }
        assertEquals(1,BowChargeRules.arrows(WarriorMove.LEFT));
        assertEquals(3,BowChargeRules.arrows(WarriorMove.RIGHT));
        assertEquals(1,BowChargeRules.arrows(WarriorMove.HORIZONTAL));
        assertNotEquals(BowChargeRules.name(WarriorMove.LEFT),BowChargeRules.name(WarriorMove.HORIZONTAL));
    }
}

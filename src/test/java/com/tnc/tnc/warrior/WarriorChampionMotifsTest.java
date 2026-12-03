package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorChampionMotifsTest {
    private static WeaponChampionCue cue(WeaponChampion.Strike strike, int waves, WarriorAnimation animation) {
        return new WeaponChampionCue(strike, Vec3.ZERO, new Vec3(20, 0, 20), new Vec3(0, 0, 1),
                100, 20, waves, 3, 360, animation);
    }

    @Test void progressionWeaponsAndMasterFinishersHaveContours() {
        int tested = 0;
        for (var entry : WarriorWeaponRanks.catalogue()) {
            if (entry.rank() < 2) continue;
            tested++;
            var skill = WarriorPerformance.forId(WarriorCombos.bySlot(
                    switch (entry.branch()) {
                        case HALBERD -> WarriorWeaponFamily.SPEAR;
                        case SCYTHE -> WarriorWeaponFamily.GREATSWORD;
                        default -> WarriorWeaponFamily.valueOf(entry.branch().name());
                    }, 0), "tnc:" + entry.id());
            assertNotNull(WarriorChampionMotifs.select(entry.branch(), entry.id(),
                    cue(WeaponChampion.Strike.COMBO_FINISH, 1, skill.animation())), entry.id());
            for (var strike : WeaponChampion.Strike.values()) {
                if (strike.isUltimate()) assertNotNull(WarriorChampionMotifs.select(entry.branch(), entry.id(),
                        cue(strike, 3, null)), entry.id());
            }
            assertNull(WarriorChampionMotifs.select(entry.branch(), entry.id(),
                    cue(WeaponChampion.Strike.SWORD, 2, WarriorAnimation.SLASH_LEFT)));
        }
        assertTrue(tested >= 28);
        assertEquals(Motif.GUAN_YU, WarriorChampionMotifs.select(WarriorWeaponRanks.Branch.GREATSWORD, "crescent_guandao",
                cue(WeaponChampion.Strike.MOON_DIVIDE, 1, null)));
        assertEquals(Motif.CRANE, WarriorChampionMotifs.select(WarriorWeaponRanks.Branch.SPEAR, "red_tassel_spear",
                cue(WeaponChampion.Strike.TURNING_THRUST, 1, null)));
        assertEquals(Motif.TORTOISE, WarriorChampionMotifs.select(WarriorWeaponRanks.Branch.HAMMER, "thunder_bronze_hammer",
                cue(WeaponChampion.Strike.SHELL_RESONANCE, 1, null)));
    }

    @Test void cancelledDeadFutureAndExpiredCuesCannotShow() {
        var cue = cue(WeaponChampion.Strike.COMBO_FINISH, 1, WarriorAnimation.HM_QUAKE);
        assertTrue(WarriorChampionMotifs.visible(cue, 100, true, 9));
        assertTrue(WarriorChampionMotifs.visible(cue, 119.99, true, 0));
        assertFalse(WarriorChampionMotifs.visible(cue, 99, true, 1));
        assertFalse(WarriorChampionMotifs.visible(cue, 120, true, 0));
        assertFalse(WarriorChampionMotifs.visible(cue, 105, true, 3));
        assertFalse(WarriorChampionMotifs.visible(cue, 105, false, 1));
        assertFalse(WarriorChampionMotifs.visible(null, 105, true, 1));
        assertNull(WarriorChampionMotifs.select(WarriorWeaponRanks.Branch.LONGSWORD, "han_iron_jian",
                cue(WeaponChampion.Strike.SWORD_GUARD, 1, null)));
    }

    @Test void impactContinuesTheWindupPoseAndDissolvesWithinItsServerWindow() {
        assertEquals(WarriorChampionMotifs.motion(1, false), WarriorChampionMotifs.motion(0, true));
        assertEquals(1, WarriorChampionMotifs.motion(1, true));
        assertEquals(0, WarriorChampionMotifs.opacity(0, false));
        assertTrue(WarriorChampionMotifs.opacity(0, true) > .5);
        assertEquals(0, WarriorChampionMotifs.opacity(1, true));
    }
}

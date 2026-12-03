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

    @Test void everyMastersActualWeaponChainHasAContour() {
        for (var style : WeaponChampion.values()) {
            var skill = WarriorPerformance.forId(WarriorCombos.bySlot(
                    switch (style.branch()) {
                        case HALBERD -> WarriorWeaponFamily.SPEAR;
                        case SCYTHE -> WarriorWeaponFamily.GREATSWORD;
                        default -> WarriorWeaponFamily.valueOf(style.branch().name());
                    }, 0), "tnc:" + style.weapon);
            assertNotNull(WarriorChampionMotifs.select(style, cue(WeaponChampion.Strike.COMBO_FINISH, 1, skill.animation())), style.name());
            assertNotNull(WarriorChampionMotifs.select(style, cue(style.ultimate(), 3, null)), style.name());
            assertNull(WarriorChampionMotifs.select(style, cue(WeaponChampion.Strike.SWORD, 2, WarriorAnimation.SLASH_LEFT)));
        }
        assertEquals(Motif.GUAN_YU, WarriorChampionMotifs.select(WeaponChampion.GREATSWORD_MASTER,
                cue(WeaponChampion.Strike.MOON_DIVIDE, 1, null)));
        assertEquals(Motif.CRANE, WarriorChampionMotifs.select(WeaponChampion.SPEAR_ELITE,
                cue(WeaponChampion.Strike.TURNING_THRUST, 1, null)));
        assertEquals(Motif.TORTOISE, WarriorChampionMotifs.select(WeaponChampion.HAMMER_LEGEND,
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
        assertNull(WarriorChampionMotifs.select(WeaponChampion.LONGSWORD,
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

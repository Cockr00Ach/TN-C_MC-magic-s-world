package com.tnc.tnc.warrior.forge;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForgeMaterialTest {
    private static ForgeSession shaping(ForgePattern pattern, ForgeMaterial material) {
        var s = new ForgeSession(pattern, material); s.heat = 750;
        assertTrue(s.takeFromFire()); return s;
    }
    private static ForgeSession shaped(ForgePattern pattern, ForgeMaterial material) {
        var s = shaping(pattern, material);
        for (int i = 0; i < 12; i++) {
            for (int tick = 0; tick < 28; tick++) s.tick();
            assertEquals(100, s.strike(pattern.zone(i), pattern.heavy(i) ? s.heavyThresholdTicks() : 3), .00001);
        }
        assertTrue(s.toQuench()); return s;
    }
    @Test void higherMaterialsRequireSteadierForceAndMorePreciseTimingWithoutExtraStrikes() {
        var base = new ForgeSession(ForgePattern.JIAN, ForgeMaterial.BASE);
        var spirit = new ForgeSession(ForgePattern.JIAN, ForgeMaterial.SPIRIT);
        var radiant = new ForgeSession(ForgePattern.JIAN, ForgeMaterial.RADIANT);
        assertTrue(base.heavyThresholdTicks() < spirit.heavyThresholdTicks());
        assertTrue(spirit.heavyThresholdTicks() < radiant.heavyThresholdTicks());
        assertTrue(base.rhythmToleranceTicks() > spirit.rhythmToleranceTicks());
        assertTrue(spirit.rhythmToleranceTicks() > radiant.rhythmToleranceTicks());
        assertTrue(base.quenchToleranceTicks() > spirit.quenchToleranceTicks());
        assertTrue(spirit.quenchToleranceTicks() > radiant.quenchToleranceTicks());
        for (var material : ForgeMaterial.values()) for (var pattern : ForgePattern.values()) {
            var s = shaped(pattern, material);
            assertEquals(12, s.strokes); assertEquals(100, s.hammerScore, .0001);
            assertTrue(s.finishQuench(80, pattern.pose())); assertTrue(s.assemble(20, true));
            assertEquals(ForgeQuality.PRIMORDIAL, s.quality());
        }
    }
    @Test void heavyThresholdIsExactForEachMaterialAndLightKnocksRemainAvailable() {
        for (var material : ForgeMaterial.values()) {
            var correct = shaping(ForgePattern.JIAN, material);
            var shortHold = shaping(ForgePattern.JIAN, material);
            assertEquals(100, correct.strike(correct.pattern.zone(0), correct.heavyThresholdTicks()), .0001);
            assertTrue(shortHold.strike(shortHold.pattern.zone(0), shortHold.heavyThresholdTicks() - 1) < 100);
            assertEquals(1, shortHold.strokes, "An imperfect strike still makes real progress");
        }
    }
    @Test void displayedRhythmWindowAndServerScoreUseTheSamePhaseIncludingLaterCycles() {
        for (var material : ForgeMaterial.values()) {
            for (int gap : new int[]{28, 84, 140}) {
                var s = shaping(ForgePattern.JIAN, material); s.strike(s.pattern.zone(0), s.heavyThresholdTicks());
                for (int tick = 0; tick < gap; tick++) s.tick();
                assertEquals(.5, s.rhythmCursor(0), .00001); assertTrue(s.rhythmReady(0));
                assertEquals(100, s.strike(s.pattern.zone(1), s.heavyThresholdTicks()), .00001);
            }
            var s = shaping(ForgePattern.JIAN, material); s.strike(s.pattern.zone(0), s.heavyThresholdTicks());
            for (int tick = 0; tick < 28 + s.rhythmToleranceTicks() + 1; tick++) s.tick();
            assertFalse(s.rhythmReady(0));
            assertTrue(s.strike(s.pattern.zone(1), s.heavyThresholdTicks()) < 100);
        }
    }
    @Test void quenchWindowBoundariesMatchVisibleReadyCueAndMaterialTolerance() {
        for (var material : ForgeMaterial.values()) {
            for (int sign : new int[]{-1, 1}) {
                var s = shaped(ForgePattern.JIAN, material);
                int exact = 80 + sign * s.quenchToleranceTicks();
                assertTrue(s.quenchReady(exact)); assertFalse(s.quenchReady(exact + sign));
                assertTrue(s.finishQuench(exact, s.pattern.pose())); assertEquals(100, s.quenchScore, .0001);
                var late = shaped(ForgePattern.JIAN, material);
                assertTrue(late.finishQuench(exact + sign, late.pattern.pose())); assertTrue(late.quenchScore < 100);
            }
        }
    }
    @Test void assistanceKeepsMaterialStrengthAndDivineEligibility() {
        var s = shaped(ForgePattern.JIAN, ForgeMaterial.RADIANT); s.slow = true;
        assertEquals(ForgeMaterial.RADIANT, s.material); assertEquals(16, s.heavyThresholdTicks());
        assertTrue(s.rhythmToleranceTicks() >= ForgeMaterial.BASE.rhythmTolerance);
        assertTrue(s.quenchToleranceTicks() >= 12);
        assertTrue(s.finishQuench(92, s.pattern.pose())); assertTrue(s.assemble(20, true));
        assertEquals(ForgeQuality.PRIMORDIAL, s.quality());
    }
    @Test void materialAndPartialWorkSurviveTransferAndOldWorkDefaultsToBase() {
        var s = shaping(ForgePattern.SPEAR, ForgeMaterial.RADIANT); s.strike(2, 3); s.slow = true;
        CompoundTag tag = ForgeJobData.save(s);
        var copy = ForgeJobData.load(tag);
        assertNotNull(copy); assertEquals(ForgeMaterial.RADIANT, copy.material);
        assertEquals(s.strikeTotal, copy.strikeTotal); assertArrayEquals(s.deviation, copy.deviation);
        assertEquals(1, copy.strokes); assertTrue(copy.slow);
        tag.remove("Material"); assertEquals(ForgeMaterial.BASE, ForgeJobData.load(tag).material);
        tag.putString("Material", "UNKNOWN_FUTURE_TIER"); assertEquals(ForgeMaterial.BASE, ForgeJobData.load(tag).material);
    }
    @Test void visibleLengthAndTargetCoordinatesStayConsistentForEveryPatternAndStage() {
        for (var pattern : ForgePattern.values()) for (int strokes = 0; strokes <= 12; strokes++) {
            assertTrue(pattern.workLength(strokes) > 0);
            for (int zone = 0; zone < 3; zone++) assertEquals(zone, pattern.zoneAt(pattern.zoneCenter(zone, strokes), strokes));
            assertEquals(-1, pattern.zoneAt(pattern.workStart(strokes) - .01, strokes));
            assertEquals(-1, pattern.zoneAt(pattern.workStart(strokes) + pattern.workLength(strokes) + .01, strokes));
            assertEquals(-1, pattern.zoneAt(Double.NaN, strokes));
        }
        for (int strokes = 0; strokes <= 12; strokes++) {
            assertTrue(ForgePattern.SPEAR.workLength(strokes) < ForgePattern.JIAN.workLength(strokes));
            assertTrue(ForgePattern.SPEAR.workLength(strokes) < ForgePattern.MACE.workLength(strokes));
        }
    }
    @Test void materialStrengthUsesAdditiveAttackAndMultiplicativeDurabilityBudgets() {
        assertEquals(1.30, 1 + ForgeMaterial.RADIANT.attack + ForgeQuality.PRIMORDIAL.attack, .00001);
        assertEquals(2.24, ForgeMaterial.RADIANT.durability * ForgeQuality.PRIMORDIAL.durability, .00001);
        assertEquals(0, ForgeMaterial.BASE.attack); assertEquals(1, ForgeMaterial.BASE.durability);
    }
}

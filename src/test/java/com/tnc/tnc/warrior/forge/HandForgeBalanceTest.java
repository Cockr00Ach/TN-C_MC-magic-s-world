package com.tnc.tnc.warrior.forge;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class HandForgeBalanceTest {
    private ForgeSession worked(boolean spread, int force) {
        var s = new ForgeSession(ForgePattern.JIAN);
        s.handForged = true;
        s.stage = ForgeSession.Stage.SHAPING;
        s.heat = 750;
        for (int i = 0; i < s.limit(); i++) {
            s.activeTicks += 10;
            assertTrue(s.strikeAt(spread ? (i % 8 + .5) / 8 : .98,force) >= 0);
        }
        return s;
    }

    @Test void earnedPointsMatchCoverageAndFinalHammerScoreAtEitherBudget() {
        for (int budget : new int[]{8,10}) {
            var s = new ForgeSession(ForgePattern.JIAN);
            s.handForged = true;
            s.stage = ForgeSession.Stage.SHAPING;
            s.heat = 750;
            s.budget = budget;
            double first = 0;
            for (int i=0; i<budget; i++) {
                double before = s.earnedHammerPoints();
                s.activeTicks += 10;
                s.strikeAt(.0625, s.heavyThresholdTicks());
                double delta = s.earnedHammerPoints() - before;
                assertEquals((i == 0 ? 10 : 0) + 20.0/budget,delta,1e-8);
                if (i == 0) first = delta;
                else assertTrue(delta < first);
            }
            assertEquals(s.shapeScore*.8 + s.hammerScore*.2,s.earnedHammerPoints(),1e-8);
        }
    }

    @Test void aimAndPressureHaveDifferentConsequences() {
        var full = worked(true,9);
        assertEquals(100, full.shapeScore);
        assertEquals(12.5, worked(false,9).shapeScore);
        assertTrue(worked(true,1).hammerScore < full.hammerScore);
        assertEquals(-1, full.strikeAt(.5,9));
        var copy = ForgeJobData.load(ForgeJobData.save(full));
        assertArrayEquals(full.worked,copy.worked);
        assertEquals(full.shapeScore,copy.shapeScore);
        assertEquals(8,copy.budget);
    }

    @Test void oneCentralHitIsLocalAndTheFineHammerCanRepairTwoImpreciseBlows() {
        var s = new ForgeSession(ForgePattern.SPEAR);
        s.handForged=true; s.stage=ForgeSession.Stage.SHAPING; s.heat=750; s.budget=ForgeSession.FINE_STRIKES;
        for(int i=0;i<8;i++) {
            s.activeTicks+=10;
            s.strikeAt((i+.5)/8,i<2 ? 1 : s.heavyThresholdTicks());
            if(i==0) assertArrayEquals(new int[]{45,0,0,0,0,0,0,0},s.worked);
        }
        assertEquals(86.25,s.shapeScore);
        for(int i=0;i<2;i++) { s.activeTicks+=10; s.strikeAt((i+.5)/8,s.heavyThresholdTicks()); }
        assertEquals(100,s.shapeScore);
        assertTrue(s.hammerScore<100);
        assertTrue(s.toQuench());
        assertEquals(10,ForgeJobData.load(ForgeJobData.save(s)).budget);
    }

    @Test void coldIdleNeedsPumpingAndPredictionMatchesAllTicksUntilTheNextSample() {
        var s = new ForgeSession(ForgePattern.JIAN); s.handForged=true;
        for(int i=0;i<120;i++)s.tick();
        assertEquals(ForgeSession.HEARTH_REST_HEAT,s.heat);
        assertTrue(s.fireCursor()<.03f);
        var cold=ForgeJobData.load(ForgeJobData.save(s));
        assertTrue(cold.takeFromFire());
        assertEquals(0,cold.heatScore);
        assertEquals(100,cold.strikeAt(.5,cold.heavyThresholdTicks()));
        assertTrue(s.pump()); assertFalse(s.pump());
        assertEquals(420,s.heat);
        assertTrue(ForgeSession.fireSpeed(301)>80*ForgeSession.fireSpeed(300));
        assertTrue(ForgeSession.fireSpeed(750)>ForgeSession.fireSpeed(301));
        assertTrue(ForgeSession.fireSpeed(1000)>ForgeSession.fireSpeed(750));
        for (float phase : new float[]{.11f, .98f, 1.95f}) {
            s.firePhase=phase;
            var origin=ForgeJobData.load(ForgeJobData.save(s));
            for(int elapsed=1;elapsed<=ForgeSession.FIRE_SYNC_TICKS;elapsed++){
                s.tick(); assertEquals(s.fireCursor(),origin.fireCursor(elapsed),.00001);
            }
        }
        var mistimed=ForgeJobData.load(ForgeJobData.save(s));
        s.firePhase=.78f; mistimed.firePhase=.50f;
        assertTrue(s.takeFromFire()); assertTrue(mistimed.takeFromFire());
        assertEquals(100,s.heatScore);
        assertTrue(mistimed.heatScore < 60);
    }

    @Test void crownIsRareAndCannotReplaceCraftsmanship() {
        for (var pattern : ForgePattern.values()) for (var material : ForgeMaterial.values()) {
            var s = worked(true,9);
            s.pattern = pattern;
            s.material = material;
            int crowns = 0;
            for (int i = 0; i < 64; i++) {
                int bonus = s.bonusForRoll(i);
                if (bonus == s.bonusCap()) crowns++;
                assertTrue(bonus >= 0 && bonus <= s.bonusCap());
            }
            assertEquals(8,crowns);
            s.heatScore = s.quenchScore = 100;
            s.lastBonus = s.bonusCap()-1;
            assertEquals(ForgeQuality.MASTER,s.quality());
            s.lastBonus++;
            assertEquals(ForgeQuality.PRIMORDIAL,s.quality());
            s.hammerScore = 99;
            assertNotEquals(ForgeQuality.PRIMORDIAL,s.quality());
        }
    }
}

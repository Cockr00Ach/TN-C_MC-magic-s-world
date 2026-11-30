package com.tnc.tnc.warrior.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class ForgeBathMotionTest {
    @Test void eachWetTipCrossesTheSurfaceOnceAndDryTipsStaySilent() {
        for (ForgePattern pattern : ForgePattern.values()) {
            for (int pose = 0; pose < 4; pose++) {
                for (int water : new int[]{0, 1, 10}) {
                    for (int held : new int[]{0, 8, 16, 30, 80, 96}) {
                        int crossings = 0;
                        for (int age = 0; age <= ForgeBathMotion.LIFT_DURATION + 1; age++) {
                            if (ForgeBathMotion.tipLeavesWater(pattern, pose, 12, water, held, age)) crossings++;
                        }
                        boolean wet = ForgeBathMotion.touchesWater(pattern, pose, 12, water, held);
                        assertEquals(wet ? 1 : 0, crossings,
                                pattern + " pose=" + pose + " water=" + water + " held=" + held);
                    }
                }
            }
        }
    }
}

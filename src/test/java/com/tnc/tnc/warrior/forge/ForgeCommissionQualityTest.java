package com.tnc.tnc.warrior.forge;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForgeCommissionQualityTest {
    @Test void seededProductionSampleSpansAllPatternsAndMaterials() {
        var patterns = ForgePattern.values();
        var materials = ForgeMaterial.values();
        int[] expected = {12,22,35,50};
        int samples = 10_000;
        for (int talent = 0; talent < expected.length; talent++) {
            var random = RandomSource.create(20261202L + talent);
            int premium = 0;
            for (int i = 0; i < samples; i++) {
                var work = ForgeCommissionQuality.work(patterns[i%patterns.length],materials[i%materials.length],talent,random);
                assertEquals(ForgeSession.Stage.ASSEMBLY,work.stage);
                assertEquals(work.limit(),work.strokes);
                if (work.quality().ordinal() >= ForgeQuality.EPIC.ordinal()) premium++;
            }
            System.out.printf("Talent %d: %d premium crafts / %d%n",talent,premium,samples);
            assertEquals(expected[talent],100.0*premium/samples,2.0);
        }
        assertEquals(12,ForgeCommissionQuality.premiumPercent(-1));
        assertEquals(50,ForgeCommissionQuality.premiumPercent(4));
    }
}

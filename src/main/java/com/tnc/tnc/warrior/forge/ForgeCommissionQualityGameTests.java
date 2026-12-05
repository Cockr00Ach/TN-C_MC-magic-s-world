package com.tnc.tnc.warrior.forge;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class ForgeCommissionQualityGameTests {
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void everyPercentileProducesThePromisedQualityBandOnTheSealedItem(GameTestHelper helper) {
        var smith = com.tnc.tnc.adventure.AdventureGameTests.player(helper);
        var worker = new ArmorStand(helper.getLevel(),0,0,0);
        int[] rates = {12,22,35,50};
        for (int talent = 0; talent < rates.length; talent++) {
            worker.getPersistentData().putInt("TncForgeTalent",talent);
            int premium = 0;
            for (int roll = 0; roll < 100; roll++) {
                final int percentile = roll;
                var random = new LegacyRandomSource(691L*roll+talent) {
                    @Override public int nextInt(int bound) {
                        return bound == 100 ? percentile : super.nextInt(bound);
                    }
                };
                var pattern = ForgePattern.values()[roll % ForgePattern.values().length];
                var design = ForgeWeaponCatalog.find(WarriorForgeContent.id(pattern.item));
                var product = ForgeCommission.createProduct(design,ForgeMaterial.values()[roll % 3],smith,worker,random);
                var quality = ForgeWeaponData.quality(product);
                var work = ForgeJobData.load(product.getTag().getCompound(ForgeWeaponData.KEY));
                boolean inBand = quality.ordinal() >= ForgeQuality.EPIC.ordinal();
                helper.assertTrue(work.quality() == quality && inBand == (roll < rates[talent]),
                        "Talent " + talent + " percentile " + roll + " sealed an unexpected grade " + quality);
                if (inBand) premium++;
            }
            helper.assertTrue(premium == rates[talent],"Exact premium count for talent " + talent);
        }
        smith.discard();
        helper.succeed();
    }
}

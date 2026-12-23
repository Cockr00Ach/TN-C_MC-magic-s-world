package com.tnc.tnc.world.yan;

import com.tnc.tnc.journey.JourneyData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tncyan")
@PrefixGameTestTemplate(false)
public final class YanPrologueGameTests {
    @GameTest(template="empty", timeoutTicks=100, batch="yan_prologue")
    public static void basinAndFiveThresholds(GameTestHelper test){
        for(int x=-44;x<=44;x++)for(int z=-44;z<=44;z++){
            if(x*x+z*z>44*44)continue;
            test.assertTrue(YanOpeningAltar.height(x,z)==67,"Flat basin");
            test.assertTrue(YanOpeningAltar.block(x,68,z).isAir(),"Unobstructed duel");
        }
        test.assertTrue(DuelRules.INITIAL_HP-DuelRules.FUSION_HP==80 && DuelRules.allowedDamage(70,DuelRules.DAMAGE_PER_CAST)==10,
            "Repeated casts can trigger fusion, but one cast cannot");
        test.assertTrue(YanPrologueSpells.SPELLS.stream().map(id->id.getPath()).toList().equals(
            java.util.List.of("rainfall","solar_judgment","lightning_storm","giant_gale","earth_god_spear")),"Wand order");
        for(int i=2;i<=5;i++){
            test.assertTrue(DuelRules.impact(i,DuelRules.floor(i)+1)==DuelRules.floor(i),"Cannot skip phase");
        }
        test.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 120, batch = "yan_prologue")
    public static void temporaryKitRestoresInventoryAndVitals(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(YanPrologue.WORLD);
        var player = FakePlayerFactory.getMinecraft(level);
        player.getInventory().clearContent();
        player.getInventory().setItem(6, new ItemStack(Items.AMETHYST_SHARD, 3));
        player.getInventory().selected = 6;
        var stone = com.tnc.tnc.magic.MagicStone.getOrNull(player);
        stone.setMaxMana(210);
        stone.setMana(73);
        var knowledge = java.util.Set.copyOf(stone.getLearned());
        player.setHealth(9);
        player.getFoodData().setFoodLevel(14);
        YanPrologue.equip(player);
        test.assertTrue(YanPrologueSpells.isWand(player.getMainHandItem()), "Prologue wand is in the main hand");
        test.assertTrue(stone.getMaxMana() == 1000 && stone.getMana() == 1000, "Prologue has a full 1000 mana");
        test.assertTrue(Math.abs(player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) - 1) < .001,
                "Prologue has 100 percent knockback resistance");
        player.setHealth(10);
        YanPrologue.healPulse(player);
        test.assertTrue(player.getHealth() == 12, "A recovery pulse restores two health points");
        test.assertTrue(stone.getLearned().equals(knowledge), "The wand does not teach the spells");
        test.assertTrue(player.getInventory().getItem(6).isEmpty(), "Original inventory is held separately");
        YanPrologue.recoverKit(player, JourneyData.get(player.server).player(player.getUUID()));
        test.assertTrue(player.getInventory().getItem(6).getCount() == 3 && player.getInventory().selected == 6,
                "Inventory and selected slot return");
        test.assertTrue(stone.getMaxMana() == 210 && stone.getMana() == 73
                && player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 0, "The original mana and knockback resistance return");
        test.assertTrue(player.getInventory().getItem(4).isEmpty() && player.getHealth() == 9
                && player.getFoodData().getFoodLevel() == 14, "Kit and encounter health do not follow the player");
        test.succeed();
    }

}

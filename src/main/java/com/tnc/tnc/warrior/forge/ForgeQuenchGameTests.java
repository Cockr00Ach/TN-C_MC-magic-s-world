package com.tnc.tnc.warrior.forge;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class ForgeQuenchGameTests {
    @GameTest(template = "building_test_empty", timeoutTicks = 40)
    public static void bowGetsRealQuenchMarksInAllThreeBands(GameTestHelper h) {
        var bow = ForgeWeaponCatalog.find(net.minecraft.resources.ResourceLocation.parse("minecraft:bow"));
        h.assertTrue(bow != null, "Registered bow design");
        var wielder = h.spawn(EntityType.HUSK, new BlockPos(2, 4, 3));
        wielder.setNoAi(true);
        var effects = Map.of("forge_lightfoot", Attributes.MOVEMENT_SPEED,
                "forge_steady_grip", Attributes.KNOCKBACK_RESISTANCE, "forge_handguard", Attributes.ARMOR);
        for (int trial = 0; trial < 4; trial++) {
            var session = new ForgeSession(bow.pattern());
            session.handForged = true;
            session.selectWeapon(bow.id());
            session.stage = ForgeSession.Stage.QUENCHING;
            int ticks = trial == 0 ? 40 : trial == 1 ? 86 : 80;
            h.assertTrue(session.finishQuench(ticks, session.pattern.pose()), "Release work at tested waterline");
            var billet = new ItemStack(WarriorForgeContent.BILLET);
            // The first nextInt(4) chooses two marks with seed 0 and three with 4096.
            ForgeWeaponData.rollEnchantments(billet, session, RandomSource.create(trial == 3 ? 4096L : 0L));
            var forgedBow = bow.newStack();
            ForgeWeaponData.finish(forgedBow, billet, session);
            var marks = EnchantmentHelper.getEnchantments(forgedBow);
            int expectedCount = trial < 2 ? 1 : trial;
            h.assertTrue(marks.size() == expectedCount && session.enchantCount == expectedCount,
                    "White, gold, and both precise rolls must deliver the full count on a forged bow");
            for (var entry : marks.entrySet()) {
                int level = entry.getValue();
                h.assertTrue(level >= 1 && level <= entry.getKey().getMaxLevel(), "Valid native bow enchantment level");
            }
            // Check the workshop marks on a permitted item independently from the random native pool.
            var base = new java.util.HashMap<Attribute, Double>();
            var expected = new java.util.HashMap<Attribute, Double>();
            for (Attribute attr : effects.values()) base.put(attr, wielder.getAttributeValue(attr));
            for (var mark : ForgeQuenchEnchantment.ALL) {
                if (!marks.containsKey(mark)) forgedBow.enchant(mark,1);
                int rank = EnchantmentHelper.getTagEnchantmentLevel(mark, forgedBow);
                h.assertTrue(!mark.isTradeable() && !mark.isDiscoverable() && !mark.isAllowedOnBooks()
                        && !mark.canApplyAtEnchantingTable(forgedBow), "Workshop-only mark");
                var path = ForgeRegistries.ENCHANTMENTS.getKey(mark).getPath();
                var attr = effects.get(path);
                expected.put(attr, base.get(attr) + rank * switch (path) {
                    case "forge_lightfoot" -> .01 * base.get(attr);
                    case "forge_steady_grip" -> .02;
                    case "forge_handguard" -> .5;
                    default -> throw new AssertionError("Unexpected enchantment " + path);
                });
            }
            wielder.setItemSlot(EquipmentSlot.OFFHAND, forgedBow);
            wielder.tick();
            for (Attribute attr : effects.values()) h.assertTrue(Math.abs(wielder.getAttributeValue(attr) - base.get(attr)) < 1e-6,
                    "Offhand marks must not grant stats");
            wielder.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            wielder.setItemSlot(EquipmentSlot.MAINHAND, forgedBow);
            wielder.tick();
            for (Attribute attr : effects.values()) h.assertTrue(Math.abs(wielder.getAttributeValue(attr)
                    - expected.getOrDefault(attr, base.get(attr))) < 1e-6, "Main-hand mark must change the equipped attribute");
            var uncrafted = forgedBow.copy();
            uncrafted.getOrCreateTag().remove(ForgeWeaponData.KEY);
            wielder.setItemSlot(EquipmentSlot.MAINHAND, uncrafted);
            wielder.tick();
            for (Attribute attr : effects.values()) h.assertTrue(Math.abs(wielder.getAttributeValue(attr) - base.get(attr)) < 1e-6,
                    "Enchantment on an uncrafted main-hand item must not grant stats");
        }
        h.succeed();
    }
}

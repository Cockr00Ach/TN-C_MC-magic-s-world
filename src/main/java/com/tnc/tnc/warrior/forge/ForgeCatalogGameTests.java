package com.tnc.tnc.warrior.forge;

import com.mojang.logging.LogUtils;
import com.tnc.tnc.adventure.ElementWands;
import com.tnc.tnc.warrior.WarriorWeaponRanks;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class ForgeCatalogGameTests {
    private ForgeCatalogGameTests() {}

    @GameTest(template = "building_test_empty", timeoutTicks = 30)
    public static void registeredWeaponsProduceTheirOwnDefaultStacks(GameTestHelper h) {
        Set<ResourceLocation> expected = new HashSet<>();
        for (var rank : WarriorWeaponRanks.catalogue()) {
            if (!com.tnc.tnc.warrior.BossRelicWeapons.isBossOnly(rank.id()))
                expected.add(ResourceLocation.fromNamespaceAndPath("tnc", rank.id()));
        }
        add(expected, "tnc", "bronze_halberd", "bronze_dao", "bronze_dagger");
        h.assertTrue(expected.size() == 51, "Expected the full TN-C warrior roster");
        add(expected, "tnc", "wind_relic_spear", "wind_relic_sword", "living_fish_sword", "rune_crossbow");
        for (var material : List.of("wooden", "stone", "iron", "golden", "diamond", "netherite")) {
            add(expected, "minecraft", material + "_sword", material + "_axe");
        }
        add(expected, "minecraft", "bow", "crossbow", "trident");
        for (var path : List.of("liemo_dagger", "oath_sword", "paladin_sword", "battle_axe", "phoenix_god_bow")) {
            var id = ResourceLocation.fromNamespaceAndPath("ysjx_weapons", path);
            if (ForgeRegistries.ITEMS.containsKey(id)) expected.add(id);
        }
        var actual = new HashSet<ResourceLocation>();
        for (var entry : ForgeWeaponCatalog.ordered()) {
            h.assertTrue(actual.add(entry.id()), "Duplicate design " + entry.id());
            h.assertTrue(ForgeWeaponCatalog.find(entry.id()) == entry, "Design lookup mismatch " + entry.id());
            var product = entry.newStack();
            h.assertTrue(product.is(entry.item()) && product.getCount() == 1, "Wrong finished stack " + entry.id());
        }
        h.assertTrue(actual.equals(expected), "Expected exactly the authored and vanilla smithy designs");
        for (var design : ElementWands.ALL) {
            h.assertTrue(ForgeWeaponCatalog.find(ResourceLocation.fromNamespaceAndPath("tnc", design.id())) == null,
                    "Element wand admitted " + design.id());
        }
        for (var id : List.of("tnc:magic_wand", "tnc:zero_spellgun", "tnc:mech_spellgun", "tnc:metal_fish_sword",
                "tnc:warrior_forge_hammer", "tnc:warrior_sword_grip", "minecraft:iron_pickaxe", "minecraft:shield",
                "ysjx_weapons:earth_staff", "ysjx_weapons:tulong_shield", "iceandfire:tide_trident", "alexscaves:shot_gum")) {
            h.assertTrue(ForgeWeaponCatalog.find(ResourceLocation.parse(id)) == null, "Out-of-scope design " + id);
        }
        for (var group : ForgeWeaponCatalog.Group.values()) {
            var weapons = ForgeWeaponCatalog.ordered().stream().filter(e -> e.group() == group).map(e -> e.id().toString()).toList();
            h.assertTrue(!weapons.isEmpty(), "Missing category " + group);
            LogUtils.getLogger().info("[TN-C Forge] {} weapons in {}: {}", weapons.size(), group, String.join(", ", weapons));
        }
        h.succeed();
    }

    @GameTest(template = "building_test_empty", timeoutTicks = 30)
    public static void handAndCommissionRejectItemsFromOtherModules(GameTestHelper h) {
        var smith = com.tnc.tnc.adventure.AdventureGameTests.player(h);
        var relative = new net.minecraft.core.BlockPos(2,2,2);
        h.setBlock(relative,WarriorForgeContent.HEARTH);
        var pos = h.absolutePos(relative);
        smith.setPos(net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0,0,1));
        var hearth = (WarriorForgeEntity)h.getLevel().getBlockEntity(pos);
        var worker = new net.minecraft.world.entity.decoration.ArmorStand(h.getLevel(),0,0,0);
        var startingDesign = WarriorForgeEntity.getCommissionDesign(smith);
        for (String name : List.of("tnc:fire_wand_1", "tnc:zero_spellgun", "minecraft:diamond_pickaxe",
                "soulsweapons:hunter_cannon", "iceandfire:tide_trident")) {
            var id = ResourceLocation.parse(name);
            h.assertTrue(!hearth.selectDesign(smith,id), "Rejected by server-side hearth: " + id);
            var attempted = new ForgeWeaponCatalog.Entry(id,net.minecraft.world.item.Items.IRON_SWORD,ForgeWeaponCatalog.Group.JIAN);
            h.assertTrue(ForgeCommission.createProduct(attempted,ForgeMaterial.BASE,smith,worker,smith.getRandom()).isEmpty(),
                    "Rejected by server-side worker: " + id);
        }
        h.assertTrue(startingDesign.equals(WarriorForgeEntity.getCommissionDesign(smith)), "Refused designs never replace a valid selection");
        smith.discard();
        h.succeed();
    }

    private static void add(Set<ResourceLocation> expected, String namespace, String... paths) {
        for (String path : paths) expected.add(ResourceLocation.fromNamespaceAndPath(namespace, path));
    }
}

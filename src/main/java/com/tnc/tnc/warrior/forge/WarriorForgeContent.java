package com.tnc.tnc.warrior.forge;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

/** Independent smithing stations: no registrations or recipe changes in the magic forge. */
@Mod.EventBusSubscriber(modid = "tnc", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WarriorForgeContent {
    public static SimpleParticleType HOT_SCALE, STEAM;
    public static SoundEvent LIGHT_STRIKE, HEAVY_STRIKE;
    public static Block BLANK_BENCH;
    public static Block HEARTH, ANVIL, BATH, BELLOWS, PRESS;
    public static DwarfWorkbenchBlock DWARF_WORKBENCH;
    public static BlockEntityType<DwarfWorkbenchEntity> DWARF_WORKBENCH_ENTITY;
    /** 氏族道具（2026-11-25）：工坊周围的矿堆、煤堆、酒桶，纯装饰，没有方块实体。 */
    public static Block ORE_HEAP, COAL_HEAP, ALE_BARREL;
    public static Block WARRIOR_GUILD_BOARD;
    /** 氏族旗：薄板 + 旗杆，可穿过（不挡路），只做识别与氛围。 */
    public static Block CLAN_BANNER;
    public static final Item[] CORES = new Item[6];
    public static Item BLUEPRINT;
    public static Item HAMMER, FINE_HAMMER, BILLET, SWORD_GRIP, LONG_GRIP, MACE_GRIP;
    public static BlockEntityType<WarriorForgeEntity> ENTITY;
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("tnc", path); }

    @SubscribeEvent public static void register(RegisterEvent e) {
        e.register(Registries.PARTICLE_TYPE, h -> {
            h.register(id("forge_hot_scale"), HOT_SCALE = new SimpleParticleType(false));
            h.register(id("forge_steam"), STEAM = new SimpleParticleType(false));
        });
        e.register(Registries.SOUND_EVENT, h -> {
            h.register(id("workshop.light_strike"), LIGHT_STRIKE = SoundEvent.createVariableRangeEvent(id("workshop.light_strike")));
            h.register(id("workshop.heavy_strike"), HEAVY_STRIKE = SoundEvent.createVariableRangeEvent(id("workshop.heavy_strike")));
        });
        e.register(Registries.BLOCK, h -> {
            h.register(id("blank_bench"), BLANK_BENCH = new BlankBenchBlock());
            h.register(id("dwarf_workbench"), DWARF_WORKBENCH = new DwarfWorkbenchBlock());
            h.register(id("warrior_hearth"), HEARTH = new WarriorForgeBlock(WarriorForgeBlock.Kind.HEARTH));
            h.register(id("warrior_anvil"), ANVIL = new WarriorForgeBlock(WarriorForgeBlock.Kind.ANVIL));
            h.register(id("warrior_quench_bath"), BATH = new WarriorForgeBlock(WarriorForgeBlock.Kind.BATH));
            h.register(id("forge_bellows"), BELLOWS = new WarriorForgeBlock(WarriorForgeBlock.Kind.BELLOWS));
            h.register(id("forge_assembly_stand"), PRESS = new WarriorForgeBlock(WarriorForgeBlock.Kind.PRESS));
            h.register(id("dwarf_ore_heap"), ORE_HEAP = heap(net.minecraft.world.level.block.SoundType.STONE, 2.0F, 9));
            h.register(id("dwarf_coal_heap"), COAL_HEAP = heap(net.minecraft.world.level.block.SoundType.STONE, 1.6F, 8));
            h.register(id("dwarf_ale_barrel"), ALE_BARREL = barrel(net.minecraft.world.level.block.SoundType.WOOD, 1.4F));
            h.register(id("clan_banner"), CLAN_BANNER = banner());
            h.register(id("warrior_guild_board"), WARRIOR_GUILD_BOARD = new WarriorGuildBoardBlock());
        });
        e.register(Registries.RECIPE_SERIALIZER,h -> h.register(id("blueprint_shapeless"),BlueprintRecipe.SERIALIZER));
        e.register(Registries.ITEM, h -> {
            h.register(id("weapon_blueprint"),BLUEPRINT=new WeaponBlueprintItem());
            h.register(id("blank_bench"), new BlockItem(BLANK_BENCH, new Item.Properties()));
            h.register(id("dwarf_workbench"), new BlockItem(DWARF_WORKBENCH, new Item.Properties()));
            h.register(id("forge_bellows"), new BlockItem(BELLOWS, new Item.Properties()));
            h.register(id("forge_assembly_stand"), new BlockItem(PRESS, new Item.Properties()));
            h.register(id("fine_forge_hammer"), FINE_HAMMER = new ForgeHammerItem());
            h.register(id("warrior_hearth"), new BlockItem(HEARTH, new Item.Properties()));
            h.register(id("warrior_anvil"), new BlockItem(ANVIL, new Item.Properties()));
            h.register(id("warrior_quench_bath"), new BlockItem(BATH, new Item.Properties()));
            h.register(id("dwarf_ore_heap"), new BlockItem(ORE_HEAP, new Item.Properties()));
            h.register(id("dwarf_coal_heap"), new BlockItem(COAL_HEAP, new Item.Properties()));
            h.register(id("dwarf_ale_barrel"), new BlockItem(ALE_BARREL, new Item.Properties()));
            h.register(id("clan_banner"), new BlockItem(CLAN_BANNER, new Item.Properties()));
            h.register(id("warrior_guild_board"), new BlockItem(WARRIOR_GUILD_BOARD, new Item.Properties()));
            h.register(id("warrior_forge_hammer"), HAMMER = new ForgeHammerItem());
            for (int rank = 1; rank < CORES.length; rank++) {
                CORES[rank] = new Item(new Item.Properties());
                h.register(id("weapon_blank_" + rank), CORES[rank]);
            }
            for (var spirit : ForgeSpirit.values()) {
                h.register(id("spirit_shard_"+spirit.id), spirit.shard=new Item(new Item.Properties()));
                h.register(id("spirit_pearl_"+spirit.id), spirit.pearl=new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
            }
            h.register(id("warrior_forge_billet"), BILLET = new Item(new Item.Properties().stacksTo(1)));
            h.register(id("warrior_sword_grip"), SWORD_GRIP = new Item(new Item.Properties()));
            h.register(id("warrior_long_grip"), LONG_GRIP = new Item(new Item.Properties()));
            h.register(id("warrior_mace_grip"), MACE_GRIP = new Item(new Item.Properties()));
        });
        e.register(Registries.BLOCK_ENTITY_TYPE, h -> {
            DWARF_WORKBENCH_ENTITY = BlockEntityType.Builder.of(DwarfWorkbenchEntity::new,DWARF_WORKBENCH).build(null);
            h.register(id("dwarf_workbench"),DWARF_WORKBENCH_ENTITY);
            ENTITY = BlockEntityType.Builder.of(WarriorForgeEntity::new, HEARTH, ANVIL, BATH, BELLOWS, PRESS).build(null);
            h.register(id("warrior_workbench"), ENTITY);
        });
    }
    /** 小丘一样的堆（矿堆/煤堆）：1..15 的底、高度按像素给，走进会踩上去。 */
    private static Block heap(net.minecraft.world.level.block.SoundType sound, float hardness, int heightPx) {
        double top = heightPx / 16.0;
        return new ClanPropBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                .sound(sound).strength(hardness),
                net.minecraft.world.phys.shapes.Shapes.box(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, top, 15 / 16.0),
                "石砧氏族的料堆：铁是从山脊一层层凿下来的，烧之前先在这里分堆。");
    }

    /** 氏族旗：薄板 + 旗杆，不挡路（noCollission），只有一点选取体积。 */
    private static Block banner() {
        return new ClanPropBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                .sound(net.minecraft.world.level.block.SoundType.WOOD).strength(1.0F)
                .noCollission(),
                net.minecraft.world.phys.shapes.Shapes.box(2 / 16.0, 0, 6 / 16.0, 10 / 16.0, 1.0, 10 / 16.0),
                "石砧氏族——砧在，族就在。谁把第一块砧凿出来的，岛上没人说得清。");
    }

    /** 酒桶：12×13×12 的桶身，桶沿比桶身宽一点。 */
    private static Block barrel(net.minecraft.world.level.block.SoundType sound, float hardness) {
        return new ClanPropBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                .sound(sound).strength(hardness),
                net.minecraft.world.phys.shapes.Shapes.box(2 / 16.0, 0, 2 / 16.0, 14 / 16.0, 13 / 16.0, 14 / 16.0),
                "矮人的酒不烈，但是量大。一桶够工坊干一个通宵。");
    }

    @SubscribeEvent public static void creative(net.minecraftforge.event.BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey().equals(com.tnc.tnc.TNMod.TNC_TAB.getKey())) {
            e.accept(BLANK_BENCH); e.accept(DWARF_WORKBENCH); e.accept(HEARTH); e.accept(ANVIL); e.accept(BATH); e.accept(HAMMER); e.accept(FINE_HAMMER); e.accept(BELLOWS); e.accept(PRESS);
            for (int rank = 1; rank < CORES.length; rank++) e.accept(CORES[rank]);
            for (var spirit : ForgeSpirit.values()) { e.accept(spirit.shard); e.accept(spirit.pearl); }
            e.accept(SWORD_GRIP); e.accept(LONG_GRIP); e.accept(MACE_GRIP);
            e.accept(ORE_HEAP); e.accept(COAL_HEAP); e.accept(ALE_BARREL); e.accept(CLAN_BANNER); e.accept(WARRIOR_GUILD_BOARD);
        }
    }
}

package com.tnc.tnc;

import com.mojang.logging.LogUtils;
import com.tnc.tnc.network.MagicStoneNetwork;
import com.tnc.tnc.world.SkyIslandEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(TNMod.MODID)
public class TNMod
{
    // Define mod id in a common place for everything to reference
    public static final String MODID = "tnc";
    // Directly reference a slf4j logger
    private static final Logger LOGGER = LogUtils.getLogger();

    // 三个注册器。所有 TN-C 的内容都通过它们注册到 Forge，命名空间统一是 "tnc"。
    // 注意：注册器必须在构造函数里挂到 mod 事件总线上才会生效（见下方 TNMod()）。
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);


    /**
     * 场景道具：4x2 赌博桌（可放置 ✓）。
     *
     * <p>⚠️ 2026-10-10 搬到 {@code casino/machine/TNGambleTableBlock} ✓：它原来是纯方块、
     * 几何走 {@code models/block/gamble_table.json} ✗，而那份模型 extents 是 {@code 0..64}
     * ⇒ 被加载器拒绝 ⇒ <b>这张桌子在游戏里从来没显示过</b> ✗。
     * 现在改成"方块实体 + 代码自绘"，和老虎机/转盘桌同一套 ✓。
     * <b>id 保持 {@code tnc:gamble_table} 不变</b> ✓（存档里已经放下的桌子靠它 ✓）。
     */
    public static final RegistryObject<Block> GAMBLE_TABLE =
            BLOCKS.register("gamble_table", com.tnc.tnc.casino.machine.TNGambleTableBlock::new);
    public static final RegistryObject<Block> MANA_ROOT =
            BLOCKS.register("mana_root", com.tnc.tnc.life.ManaRoot.RootBlock::new);
    public static final RegistryObject<com.tnc.tnc.skyacademy.WindChimePillar> WIND_CHIME_PILLAR =
            BLOCKS.register("wind_chime_pillar", com.tnc.tnc.skyacademy.WindChimePillar::new);
    /** 演武终端：天空岛演武场正中的那台机器（场景方块，不给拆）。 */
    public static final RegistryObject<Block> PRACTICE_TERMINAL =
            BLOCKS.register("practice_terminal", com.tnc.tnc.warrior.PracticeTerminalBlock::new);
    public static final RegistryObject<Item> PRACTICE_TERMINAL_ITEM =
            ITEMS.register("practice_terminal", () -> new net.minecraft.world.item.BlockItem(
                    PRACTICE_TERMINAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> GAMBLE_TABLE_ITEM =
            ITEMS.register("gamble_table", () -> new net.minecraft.world.item.BlockItem(
                    GAMBLE_TABLE.get(), new Item.Properties()));
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // ------------------------------------------------------------------
    //  物品
    // ------------------------------------------------------------------

    // 战士的正式武器：重剑、锤、长枪、弓。
    public static final RegistryObject<Item> MANA_CRYSTAL_1 = ITEMS.register("mana_crystal_1", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MANA_CRYSTAL_2 = ITEMS.register("mana_crystal_2", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MANA_CRYSTAL_3 = ITEMS.register("mana_crystal_3", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MANA_CRYSTAL_4 = ITEMS.register("mana_crystal_4", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MANA_CRYSTAL_5 = ITEMS.register("mana_crystal_5", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MANA_CRYSTAL_6 = ITEMS.register("mana_crystal_6", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MANA_CRYSTAL_7 = ITEMS.register("mana_crystal_7", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GREATSWORD = ITEMS.register("greatsword",
            () -> new SwordItem(Tiers.IRON, 5, -3.0F, new Item.Properties().durability(900)));
    public static final RegistryObject<Item> HAMMER = ITEMS.register("hammer",
            () -> new SwordItem(Tiers.IRON, 4, -3.2F, new Item.Properties().durability(1100)));
    // 长枪：复用风系 boss 那把「风遗物长枪」的模型贴图（models/item/spear.json 只是父模型转发）
    public static final RegistryObject<Item> SPEAR = ITEMS.register("spear",
            () -> new SwordItem(Tiers.IRON, 4, -2.6F, new Item.Properties().durability(1000)));
    // 龙之剑：长剑家族的旗舰刀，连招收尾会唤出龙虚影；伤害和耐久比普通剑高一档
    public static final RegistryObject<Item> DRAGON_SWORD = ITEMS.register("dragon_sword",
            () -> new SwordItem(Tiers.IRON, 6, -2.5F, new Item.Properties().durability(1400)));
    public static final RegistryObject<Item> BOW = ITEMS.register("bow",
            () -> new com.tnc.tnc.warrior.WarriorOrnateBowItem(0,500));
    public static final RegistryObject<Item> MOON_BOW = ITEMS.register("moon_bow",
            () -> new com.tnc.tnc.warrior.WarriorOrnateBowItem(1,650));
    public static final RegistryObject<Item> STORM_BOW = ITEMS.register("storm_bow",
            () -> new com.tnc.tnc.warrior.WarriorOrnateBowItem(0,600));
    public static final RegistryObject<Item> EMBER_BOW = ITEMS.register("ember_bow",
            () -> new com.tnc.tnc.warrior.WarriorOrnateBowItem(2,800));
    public static final RegistryObject<Item> MOON_ARROW = ITEMS.register("moon_arrow",()->new com.tnc.tnc.warrior.WarriorArrowItem(1));
    public static final RegistryObject<Item> STORM_ARROW = ITEMS.register("storm_arrow",()->new com.tnc.tnc.warrior.WarriorArrowItem(0));
    public static final RegistryObject<Item> EMBER_ARROW = ITEMS.register("ember_arrow",()->new com.tnc.tnc.warrior.WarriorArrowItem(2));

    // ------------------------------------------------------------------
    //  扩展武器池（20261103）
    //  每一把都归属已有的四大家族（长剑/重剑/锤/长枪），
    //  所以直接能用现有连招，不需要新的动画和连招数据。
    //  属性上做出差异：太刀快、细剑更快但伤害低、
    //  斩马刀伤害高、巨镰慢但重、战锤最重、戟长且伤害高。
    // ------------------------------------------------------------------
    public static final RegistryObject<Item> FROST_KATANA = ITEMS.register("frost_katana",
            () -> new SwordItem(Tiers.IRON, 4, -2.0F, new Item.Properties().durability(800)));
    public static final RegistryObject<Item> STAR_RAPIER = ITEMS.register("star_rapier",
            () -> new SwordItem(Tiers.IRON, 2, -1.6F, new Item.Properties().durability(520)));
    public static final RegistryObject<Item> CRIMSON_WARBLADE = ITEMS.register("crimson_warblade",
            () -> new SwordItem(Tiers.IRON, 6, -3.0F, new Item.Properties().durability(1000)));
    public static final RegistryObject<Item> DOOM_SCYTHE = ITEMS.register("doom_scythe",
            () -> new SwordItem(Tiers.IRON, 5, -2.9F, new Item.Properties().durability(950)));
    public static final RegistryObject<Item> EARTHSHAKER_HAMMER = ITEMS.register("earthshaker_hammer",
            () -> new SwordItem(Tiers.IRON, 5, -3.2F, new Item.Properties().durability(1200)));
    /**
     * 石砧重锤 —— 天空岛石砧氏族的手艺（2026-11-25）。
     *
     * <p>比裂地战锤更沉更慢：伤害高一档、攻速更低、耐久更厚，属于"矮人自己锤出来"的那把重锤。
     * 归属战锤家族，所以自动吃到：刀光重心=中心重、丝线最疏、下砸扩散影那一圈。
     * 配方见 {@code data/tnc/recipes/stone_anvil_maul.json}（铁锭 + 石 + 锤柄）。
     */
    public static final RegistryObject<Item> STONE_ANVIL_MAUL = ITEMS.register("stone_anvil_maul",
            () -> new SwordItem(Tiers.IRON, 6, -3.5F, new Item.Properties().durability(1400)));
    public static final RegistryObject<Item> SKY_HALBERD = ITEMS.register("sky_halberd",
            () -> new SwordItem(Tiers.IRON, 5, -2.7F, new Item.Properties().durability(1100)));
    // Traditional silhouettes share the established combat families and input flow.
    public static final RegistryObject<Item> YUE_BRONZE_JIAN = ITEMS.register("yue_bronze_jian",
            () -> new SwordItem(Tiers.IRON, 4, -2.2F, new Item.Properties().durability(720)));
    public static final RegistryObject<Item> WILLOW_LEAF_DAO = ITEMS.register("willow_leaf_dao",
            () -> new SwordItem(Tiers.IRON, 4, -2.0F, new Item.Properties().durability(800)));
    public static final RegistryObject<Item> CRESCENT_GUANDAO = ITEMS.register("crescent_guandao",
            () -> new SwordItem(Tiers.IRON, 6, -3.0F, new Item.Properties().durability(1100)));
    public static final RegistryObject<Item> FANGTIAN_JI = ITEMS.register("fangtian_ji",
            () -> new SwordItem(Tiers.IRON, 5, -2.8F, new Item.Properties().durability(1100)));
    public static final RegistryObject<Item> RED_TASSEL_SPEAR = ITEMS.register("red_tassel_spear",
            () -> new SwordItem(Tiers.IRON, 4, -2.5F, new Item.Properties().durability(900)));
    public static final RegistryObject<Item> RING_POMMEL_DAO = ITEMS.register("ring_pommel_dao",
            () -> new SwordItem(Tiers.IRON, 4, -2.3F, new Item.Properties().durability(900)));
    public static final RegistryObject<Item> HAN_IRON_JIAN = ITEMS.register("han_iron_jian",
            () -> new SwordItem(Tiers.IRON, 4, -2.2F, new Item.Properties().durability(850)));
    public static final RegistryObject<Item> IRON_JIAN_MACE = ITEMS.register("iron_jian_mace",
            () -> new SwordItem(Tiers.IRON, 5, -2.8F, new Item.Properties().durability(1250)));
    public static final RegistryObject<Item> MONK_SPADE = ITEMS.register("monk_spade",
            () -> new SwordItem(Tiers.IRON, 5, -2.9F, new Item.Properties().durability(1000)));
    public static final RegistryObject<Item> QIMEI_STAFF = ITEMS.register("qimei_staff",
            () -> new SwordItem(Tiers.IRON, 2, -2.1F, new Item.Properties().durability(700)));
    public static final RegistryObject<Item> ASHWOOD_JIAN = warriorBlade("ashwood_jian", Tiers.WOOD, 2, -2.3F, 160);
    public static final RegistryObject<Item> CLOUDRIDGE_JIAN = warriorBlade("cloudridge_jian", Tiers.DIAMOND, 4, -2.2F, 1320);
    public static final RegistryObject<Item> IRONWOOD_MALLET = warriorBlade("ironwood_mallet", Tiers.IRON, 2, -3.2F, 360);
    public static final RegistryObject<Item> RING_FLANGE_HAMMER = warriorBlade("ring_flange_hammer", Tiers.DIAMOND, 5, -3.1F, 1520);
    public static final RegistryObject<Item> THUNDER_BRONZE_HAMMER = warriorBlade("thunder_bronze_hammer", Tiers.NETHERITE, 6, -3.2F, 1900);
    public static final RegistryObject<Item> MILITIA_SPEAR = warriorBlade("militia_spear", Tiers.IRON, 2, -2.7F, 420);
    public static final RegistryObject<Item> SILVER_HOOK_SPEAR = warriorBlade("silver_hook_spear", Tiers.DIAMOND, 4, -2.5F, 1350);
    public static final RegistryObject<Item> COILED_DRAGON_SPEAR = warriorBlade("coiled_dragon_spear", Tiers.NETHERITE, 5, -2.5F, 1750);
    public static final RegistryObject<Item> BRONZE_GE_HALBERD = warriorBlade("bronze_ge_halberd", Tiers.STONE, 3, -2.9F, 440);
    public static final RegistryObject<Item> SINGLE_CRESCENT_HALBERD = warriorBlade("single_crescent_halberd", Tiers.IRON, 4, -2.8F, 720);
    public static final RegistryObject<Item> BLACK_IRON_HALBERD = warriorBlade("black_iron_halberd", Tiers.DIAMOND, 4, -2.8F, 1450);
    public static final RegistryObject<Item> FIELD_SCYTHE = warriorBlade("field_scythe", Tiers.WOOD, 3, -3.0F, 300);
    public static final RegistryObject<Item> IRON_CRESCENT_SCYTHE = warriorBlade("iron_crescent_scythe", Tiers.IRON, 3, -2.9F, 640);
    public static final RegistryObject<Item> WHITE_BONE_SCYTHE = warriorBlade("white_bone_scythe", Tiers.DIAMOND, 4, -2.9F, 1350);
    public static final RegistryObject<Item> ECLIPSE_SCYTHE = warriorBlade("eclipse_scythe", Tiers.NETHERITE, 6, -2.9F, 1800);
    public static final RegistryObject<Item> LAMINATED_HORN_BOW = ITEMS.register("laminated_horn_bow",
            () -> new com.tnc.tnc.warrior.WarriorOrnateBowItem(0, 730));
    public static final RegistryObject<Item> MYTHIC_ZHULONG = warriorBlade("mythic_zhulong", Tiers.IRON, 6, -2.5F, 1400);
    public static final RegistryObject<Item> MYTHIC_SUMERU = warriorBlade("mythic_sumeru", Tiers.IRON, 6, -3.0F, 1000);
    public static final RegistryObject<Item> MYTHIC_THUNDER = warriorBlade("mythic_thunder", Tiers.IRON, 5, -3.2F, 1200);
    public static final RegistryObject<Item> MYTHIC_YINGLONG = warriorBlade("mythic_yinglong", Tiers.NETHERITE, 5, -2.5F, 1750);
    public static final RegistryObject<Item> MYTHIC_SOLAR_BOW = ITEMS.register("mythic_solar_bow",
            () -> new com.tnc.tnc.warrior.WarriorOrnateBowItem(2, 800));

    // 首领遗物武器：没有配方、没有图纸商店入口，只由对应首领的死亡掉落判定生成。
    public static final RegistryObject<Item> SKYFALL_EXECUTIONER = ITEMS.register("skyfall_executioner",
            () -> com.tnc.tnc.warrior.BossRelicWeapons.create("skyfall_executioner"));
    public static final RegistryObject<Item> LEVIATHAN_TIDE_SPEAR = ITEMS.register("leviathan_tide_spear",
            () -> com.tnc.tnc.warrior.BossRelicWeapons.create("leviathan_tide_spear"));
    public static final RegistryObject<Item> IGNIS_SOLAR_MAUL = ITEMS.register("ignis_solar_maul",
            () -> com.tnc.tnc.warrior.BossRelicWeapons.create("ignis_solar_maul"));
    public static final RegistryObject<Item> NETHERITE_CORE_HAMMER = ITEMS.register("netherite_core_hammer",
            () -> com.tnc.tnc.warrior.BossRelicWeapons.create("netherite_core_hammer"));
    public static final RegistryObject<Item> MALEDICTUS_BLOOD_DAO = ITEMS.register("maledictus_blood_dao",
            () -> com.tnc.tnc.warrior.BossRelicWeapons.create("maledictus_blood_dao"));
    public static final RegistryObject<Item> ANCIENT_REMNANT_BONE_SCYTHE = ITEMS.register("ancient_remnant_bone_scythe",
            () -> com.tnc.tnc.warrior.BossRelicWeapons.create("ancient_remnant_bone_scythe"));
    public static final RegistryObject<Item> ENDER_GUARDIAN_VOID_HALBERD = ITEMS.register("ender_guardian_void_halberd",
            () -> com.tnc.tnc.warrior.BossRelicWeapons.create("ender_guardian_void_halberd"));
    public static final RegistryObject<Item> FROSTGRAVE_WITHER_JIAN = ITEMS.register("frostgrave_wither_jian",
            () -> com.tnc.tnc.warrior.BossRelicWeapons.create("frostgrave_wither_jian"));

    private static RegistryObject<Item> warriorBlade(String id, net.minecraft.world.item.Tier material,
            int damage, float speed, int durability) {
        return ITEMS.register(id, () -> new SwordItem(material, damage, speed, new Item.Properties().durability(durability)));
    }
    public static final RegistryObject<Item> CRANE_WHISTLE = ITEMS.register("crane_whistle",
            com.tnc.tnc.skyacademy.WaterfallHermit.CraneWhistle::new);
    public static final RegistryObject<Item> CHAOS_SEAL = ITEMS.register("chaos_seal",
            com.tnc.tnc.magic.water.ChaosSilence.SealItem::new);

    /**
     * 魔法法杖 —— 施法的前提（手上有法杖才能按数字键放法术）。
     *
     * <p>物品的实际类型由 {@code SpellEngineBridge.createWandItem()} 决定：
     * <b>装了 SpellEngine 就是真正的法杖</b>（实现引擎的 {@code SpellBookItem}，
     * 否则引擎的法术快捷栏按 {@code instanceof SpellBookItem} 判定，根本不会取用它），
     * <b>没装引擎就退化成普通物品</b>，保证 mod 在任何环境都能正常加载。
     *
     * <p>"法杖能放哪些法术"完全由 SpellEngine 写在物品 NBT 里的 {@code SpellContainer} 表达，
     * 而那个容器由魔法石的"已解锁集合"单向同步（见 {@code SpellEngineBridge.ensureWand}）。
     */
    public static final RegistryObject<Item> WAND = ITEMS.register("magic_wand",
            com.tnc.tnc.magic.compat.SpellEngineBridge::createWandItem);
    // ---- 酒馆内饰五件套（TNPropBlock 共用，形状单位＝格）----
    public static final RegistryObject<Block> TAVERN_TABLE_2X1 = BLOCKS.register("tavern_table_2x1", () -> new com.tnc.tnc.prop.TNPropBlock(net.minecraft.world.phys.shapes.Shapes.box(0,0,0,2.0,1.0,1.0)));
    public static final RegistryObject<Item> TAVERN_TABLE_2X1_ITEM = ITEMS.register("tavern_table_2x1", () -> new net.minecraft.world.item.BlockItem(TAVERN_TABLE_2X1.get(), new Item.Properties()));
    public static final RegistryObject<Block> TAVERN_TABLE_ROUND = BLOCKS.register("tavern_table_round", () -> new com.tnc.tnc.prop.TNPropBlock(net.minecraft.world.phys.shapes.Shapes.box(0,0,0,1.0,1.0,1.0)));
    public static final RegistryObject<Item> TAVERN_TABLE_ROUND_ITEM = ITEMS.register("tavern_table_round", () -> new net.minecraft.world.item.BlockItem(TAVERN_TABLE_ROUND.get(), new Item.Properties()));
    public static final RegistryObject<Block> TAVERN_COUNTER = BLOCKS.register("tavern_counter", () -> new com.tnc.tnc.prop.TNPropBlock(net.minecraft.world.phys.shapes.Shapes.box(0,0,0,3.0,1.0,1.0)));
    public static final RegistryObject<Item> TAVERN_COUNTER_ITEM = ITEMS.register("tavern_counter", () -> new net.minecraft.world.item.BlockItem(TAVERN_COUNTER.get(), new Item.Properties()));
    public static final RegistryObject<Block> TAVERN_BOTTLE = BLOCKS.register("tavern_bottle", () -> new com.tnc.tnc.prop.TNPropBlock(net.minecraft.world.phys.shapes.Shapes.box(0.375,0,0.375,0.625,0.75,0.625)));
    public static final RegistryObject<Item> TAVERN_BOTTLE_ITEM = ITEMS.register("tavern_bottle", () -> new net.minecraft.world.item.BlockItem(TAVERN_BOTTLE.get(), new Item.Properties()));
    public static final RegistryObject<Block> TAVERN_LAMP = BLOCKS.register("tavern_lamp", () -> new com.tnc.tnc.prop.TNPropBlock(net.minecraft.world.phys.shapes.Shapes.box(0.25,0,0.25,0.75,0.6875,0.75), 12));
    public static final RegistryObject<Item> TAVERN_LAMP_ITEM = ITEMS.register("tavern_lamp", () -> new net.minecraft.world.item.BlockItem(TAVERN_LAMP.get(), new Item.Properties()));

    // ---- ★ 龙的"载体方块"（作者 2026-10-04："你把他当成block来使用好不好" ）----
    // 龙现在由原版 Display.BlockDisplay 来画（见 light/TNDragonDisplayEntity），
    // 而 BlockDisplay 走的是**原版的方块渲染管线**（renderSingleBlock）⇒ 必须有两个真的方块
    // 把两份方块模型挂上去：光龙一份、暗龙一份（同一个 geo、两张贴图）。
    // 它们**没有物品形态**、不进背包、不可合成，只是给 Display 用的壳子 ✓。
    public static final RegistryObject<Block> DRAGON_DISPLAY_LIGHT = BLOCKS.register("dragon_display_light",
            () -> new net.minecraft.world.level.block.Block(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> DRAGON_DISPLAY_DARK = BLOCKS.register("dragon_display_dark",
            () -> new net.minecraft.world.level.block.Block(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .noCollission().noOcclusion().instabreak()));

    /** 铁甲：99% 减伤（逻辑在 armor/TNIronArmorEvents ✓） */
    public static final RegistryObject<Item> TNC_IRON_ARMOR = ITEMS.register("tnc_iron_armor", com.tnc.tnc.armor.TNIronArmorItem::new);

    static { com.tnc.tnc.adventure.ElementWands.register(); com.tnc.tnc.equipment.MageGear.register(); }
    public static final RegistryObject<Item> HANDBOOK = ITEMS.register("adventure_handbook",
            com.tnc.tnc.adventure.AdventureEvents.HandbookItem::new);
    public static final RegistryObject<Item> MONEY_POUCH = ITEMS.register("money_pouch",com.tnc.tnc.life.LifeEvents.PouchItem::new);
    public static final RegistryObject<Item> FOOD_POUCH = ITEMS.register("food_pouch",com.tnc.tnc.life.LifeEvents.PouchItem::new);
    public static final RegistryObject<Item> FARM_FOCUS = ITEMS.register("farm_focus",com.tnc.tnc.life.FarmMagic.FocusItem::new);
    public static final RegistryObject<Item> BELLWOOL_FODDER = ITEMS.register("bellwool_fodder",
            com.tnc.tnc.life.BellwoolHusbandry.FodderItem::new);
    public static final RegistryObject<Item> RESONANT_FLEECE = ITEMS.register("resonant_fleece",
            com.tnc.tnc.life.BellwoolHusbandry.FleeceItem::new);
    public static final RegistryObject<Item> MANA_ROOT_SEED = ITEMS.register("mana_root_seed",
            () -> new net.minecraft.world.item.ItemNameBlockItem(MANA_ROOT.get(), new Item.Properties()));
    public static final RegistryObject<Item> MANA_ROOT_CORE = ITEMS.register("mana_root_core",
            com.tnc.tnc.life.ManaRoot.CoreItem::new);
    public static final RegistryObject<Item> COPPER_COIN = ITEMS.register("copper_coin",()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> SILVER_COIN = ITEMS.register("silver_coin",()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> GOLD_COIN = ITEMS.register("gold_coin",()->new Item(new Item.Properties()));
    public static final java.util.List<RegistryObject<Item>> DELICACIES = java.util.stream.IntStream.range(1,9)
            .mapToObj(i->ITEMS.<Item>register("boss_feast_"+i,com.tnc.tnc.life.LifeEvents.DelicacyItem::new)).toList();
    public static final java.util.List<RegistryObject<Item>> BOSS_INGREDIENTS = java.util.stream.IntStream.range(1,9)
            .mapToObj(i->ITEMS.<Item>register("boss_ingredient_"+i,()->new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)))).toList();
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU,MODID);
    public static final RegistryObject<net.minecraft.world.inventory.MenuType<com.tnc.tnc.life.TravelBagMenu>> TRAVEL_BAG_MENU =
            MENUS.register("travel_bag",()->new net.minecraft.world.inventory.MenuType<>(com.tnc.tnc.life.TravelBagMenu::new,net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));

    // ------------------------------------------------------------------
    //  创造模式标签页
    // ------------------------------------------------------------------

    // TN-C 专属标签页，排在原版「战斗」标签页之后。
    // 翻译键是 itemGroup.tnc.main，写在语言文件里。
    // 以后新增物品时，在这里 output.accept(...) 加一行即可出现在本标签页中。
    public static final RegistryObject<CreativeModeTab> TNC_TAB = CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> GREATSWORD.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                for (var weapon : com.tnc.tnc.warrior.WarriorWeaponRanks.catalogue()) {
                    if (com.tnc.tnc.warrior.BossRelicWeapons.isBossOnly(weapon.id())) continue;
                    var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, weapon.id());
                    var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(id);
                    if (item != null) output.accept(item);
                }
                output.accept(MOON_ARROW.get());output.accept(STORM_ARROW.get());output.accept(EMBER_ARROW.get());
                output.accept(TNC_IRON_ARMOR.get());
                // Legacy chaos_seal stays registered for save compatibility; learned magic replaces it.
                output.accept(WAND.get());
                com.tnc.tnc.adventure.ElementWands.ITEMS.values().forEach(i->output.accept(i.get()));
                com.tnc.tnc.equipment.MageGear.ITEMS.values().forEach(i->output.accept(i.get()));
                output.accept(com.tnc.tnc.equipment.MageGear.BROKEN_ROBE.get());output.accept(com.tnc.tnc.equipment.MageGear.BROKEN_HAT.get());
                output.accept(HANDBOOK.get());
                output.accept(MONEY_POUCH.get());output.accept(FOOD_POUCH.get());
                output.accept(FARM_FOCUS.get());
                output.accept(BELLWOOL_FODDER.get());output.accept(RESONANT_FLEECE.get());
                output.accept(MANA_ROOT_SEED.get());output.accept(MANA_ROOT_CORE.get());
                output.accept(COPPER_COIN.get());output.accept(SILVER_COIN.get());output.accept(GOLD_COIN.get());
                // ★ 赌博桌（4x2 场景道具）—— 一直注册着却**从来没进过创造页** ✗，
                //   所以连拿都拿不到（只能 /give）✓。2026-10-10 补上 ✓。
                output.accept(GAMBLE_TABLE_ITEM.get());
                DELICACIES.forEach(i->output.accept(i.get()));
                BOSS_INGREDIENTS.forEach(i->output.accept(i.get()));
                // 剧情道具「宝箱传说残卷」六卷（卷一拆成上下卷）—— 方便验收时直接拿 ✓
                output.accept(com.tnc.tnc.magic.TNScrolls.JUAN_1A.get());
                output.accept(com.tnc.tnc.magic.TNScrolls.JUAN_1B.get());
                output.accept(com.tnc.tnc.magic.TNScrolls.JUAN_3.get());
                output.accept(com.tnc.tnc.magic.TNScrolls.JUAN_4.get());
                output.accept(com.tnc.tnc.magic.TNScrolls.JUAN_5.get());
                output.accept(com.tnc.tnc.magic.TNScrolls.JUAN_6.get());
                // 剧情道具「一周目正史」五张记录纸（前情 + 主线四段）—— 同样是可右键阅读的 ✓
                output.accept(com.tnc.tnc.magic.TNRecords.QIANQING.get());
                output.accept(com.tnc.tnc.magic.TNRecords.PART_1.get());
                output.accept(com.tnc.tnc.magic.TNRecords.PART_2.get());
                output.accept(com.tnc.tnc.magic.TNRecords.PART_3.get());
                output.accept(com.tnc.tnc.magic.TNRecords.PART_4.get());
                // NPC 刷怪蛋（调试与放置用）—— 剧情 NPC 上线后由生成逻辑接管
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.SELF_SPAWN_EGG.get());
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.CAVA_SPAWN_EGG.get());
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.DWARF_BROM_SPAWN_EGG.get());
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.DWARF_KADI_SPAWN_EGG.get());
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.DWARF_ORN_SPAWN_EGG.get());
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.DWARF_TORVI_SPAWN_EGG.get());
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.DWARF_HARGIN_SPAWN_EGG.get());
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.HUAI_SPAWN_EGG.get());
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.ZHUANGQUERANG_SPAWN_EGG.get());
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.ZUOWANG_SPAWN_EGG.get());
                // BOSS 刷怪蛋（暗系巨人）—— 同样是验收用，正式上线走召唤/剧情
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.DARK_GIANT_SPAWN_EGG.get());
                // 黑魔法师（2026-11-07 ✓）—— 验收"通身黑暗"+ "法术和巨人同一套"都靠它
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.DARK_MAGE_SPAWN_EGG.get());
                output.accept(com.tnc.tnc.npc.TNNpcAttributes.WATER_LEVIATHAN_SPAWN_EGG.get());
            }).build());

    // ------------------------------------------------------------------
    //  初始化
    // ------------------------------------------------------------------

    public TNMod(FMLJavaModLoadingContext context)
    {
        IEventBus modEventBus = context.getModEventBus();
        com.tnc.tnc.life.routes.RouteContent.register(modEventBus);

        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // The ecology content registers plain block/item instances in RegisterEvent.
        // Attach those listeners from the mod constructor so registration happens
        // exactly once, before the block and item registries freeze.
        modEventBus.addListener(com.tnc.tnc.life.OriginalCrops.Registration::register);
        modEventBus.addListener(com.tnc.tnc.life.OriginalCrops.Registration::creative);
        modEventBus.addListener(com.tnc.tnc.life.HomewardFlower.Registration::register);
        modEventBus.addListener(com.tnc.tnc.life.HomewardFlower.Registration::creative);
        modEventBus.addListener(com.tnc.tnc.life.WarningMoss.Registration::register);
        modEventBus.addListener(com.tnc.tnc.life.WarningMoss.Registration::creative);
        modEventBus.addListener(com.tnc.tnc.life.UncommonMagicPlants::register);
        modEventBus.addListener(com.tnc.tnc.life.UncommonMagicPlants::creative);

        // 把三个注册器挂到 mod 事件总线上，否则上面注册的内容不会生效
        com.tnc.tnc.bronze.BronzeWeapons.register(modEventBus);
        com.tnc.tnc.mount.LandMounts.register(modEventBus);
        com.tnc.tnc.spirit.Spirits.register(modEventBus);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        MENUS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        com.tnc.tnc.world.stonecrest.TNStructures.register(modEventBus);
        // 我们自己的状态效果（雷速 / 极速雷风 / 环绕雷球 / 闪电登神）—— 法术 JSON 按 id 引用
        com.tnc.tnc.magic.TNEffects.register(modEventBus);
        // 剧情道具「宝箱传说残卷」六卷 —— 必须在注册事件之前挂上总线（原因见 TNScrolls）
        com.tnc.tnc.magic.TNScrolls.register(modEventBus);
        // 剧情道具「一周目正史」五张记录纸 —— 同上
        com.tnc.tnc.magic.TNRecords.register(modEventBus);
        // TN-C 自己的 NPC（第一个：A. Self 酒馆老板）。实体类型 + 属性表 + 刷怪蛋
        com.tnc.tnc.npc.TNNpcs.register(modEventBus);
        com.tnc.tnc.npc.TNNpcAttributes.register(modEventBus);
        // 法术召唤物/环绕物实体（环绕雷球）
        com.tnc.tnc.magic.TNOrbEntities.register(modEventBus);
        // 战士系统实体：演武场教官（GeckoLib 模型，按需召出）
        com.tnc.tnc.warrior.WarriorEntities.register(modEventBus);
        // ★ 地下城小怪 12 只 + 远程弹体（2026-10-20）——
        //   实体类型 / 属性表 / 刷怪蛋三样都在 DungeonMobRegistration 里。
        //   ⚠️ 这一行漏了 ⇒ DeferredRegister 没挂上总线 ⇒ 12 个实体**静默不存在** ✗
        com.tnc.tnc.dungeon.DungeonMobRegistration.register(modEventBus);
        com.tnc.tnc.dungeon.mirror.MirrorEntities.register(modEventBus);
        // 火山巨龟重踏火环的专用粒子类型（客户端自定义粒子，共享同一个环半径）。
        com.tnc.tnc.boss.fire.TortoiseParticles.register(modEventBus);

        // 赌场机器（老虎机）—— 方块 / 方块实体类型 / 物品三样都在 TNCasinoRegistry 里，
        // 它自己带 @Mod.EventBusSubscriber(MOD)，所以**必须**在这里强制把类加载一次 ✗：
        // Java 类懒加载 ⇒ 没有任何代码"提到"它时，那个类的静态 @SubscribeEvent 根本不会被扫到
        // ⇒ 注册事件不触发 ⇒ 方块/物品/方块实体**静默不存在**（jar 里有类、游戏里没有）。
        // 同一个坑本工程已经踩过：TNScrolls 的头注释记着"不能靠静态块" ✓。
        // 用 Class.forName 而不是引用某个字段：前者顺便把"类名写错"变成一条明确的启动期日志 ✓。
        try {
            Class.forName("com.tnc.tnc.casino.machine.TNCasinoRegistry");
        } catch (ClassNotFoundException e) {
            LOGGER.error("TN-C: casino registry class is missing - slot machine will not exist", e);
        }

        // Register ourselves for server and other game events we are interested in
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new SkyIslandEvents());
        // 固定 NPC：世界加载时补位 + 周期性自检（NPC 没了会自己回来）
        MinecraftForge.EVENT_BUS.register(new com.tnc.tnc.npc.NpcPlacementEvents());
        // /tnc npc ... —— 登记/查看/重放固定 NPC 的坐标
        MinecraftForge.EVENT_BUS.register(new com.tnc.tnc.npc.NpcCommand());
        // 服务端资源重载（/reload 或重启）时清对话剧本缓存 ——
        // 否则剧本 txt 改了、游戏里还是旧的（缓存是静态 Map）。
        // ★ DialoguePicker 也有一份"这个 NPC 有哪些剧本"的缓存，一起清 ✓
        //   （不清的话新增/改名的剧本要重启游戏才会被发现）。
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.AddReloadListenerEvent event) -> {
            com.tnc.tnc.dialogue.DialogueLoader.clearCache();
            com.tnc.tnc.dialogue.DialoguePicker.clearCache();
        });

        // Register our mod's ForgeConfigSpec so that Forge can create and load the config file for us
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        // 魔法石数据同步用的网络通道（服务端 → 客户端）
        // 对话系统的包也挂在同一条通道上（在 MagicStoneNetwork.register() 里一并注册）——
        // 一个 mod 只能有一条 SimpleChannel，另建同名通道会在构造期抛异常、整包启动失败。
        MagicStoneNetwork.register();
        // 元素附身独立通道（tnc:travel v1）：只走意图与 HUD 状态，不碰 tnc:main 的协议号。
        com.tnc.tnc.travel.TravelNetwork.register();
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
        LOGGER.info("TN-C common setup complete, {} item(s) registered", ITEMS.getEntries().size());
        LOGGER.info("TN-C magic stone data layer ready (affinity/mana/points/progress/learned spells)");
        // 把注册到的效果 id 打出来：法术 JSON 是按 id 引用它们的，
        // 哪天改名/漏注册，"效果不生效"至少能在日志里一眼看到，而不是静默失败
        LOGGER.info("TN-C effects registered: {}", com.tnc.tnc.magic.TNEffects.EFFECTS.getEntries().stream()
                .map(entry -> entry.getId().toString()).toList());

        // 有 SpellEngine 就挂上"施法扣魔力"的钩子；没有就安静跳过（dev 环境）
        com.tnc.tnc.magic.compat.SpellEngineManaHook.register();
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {
        LOGGER.info("TN-C server starting");
    }

    /**
     * 服务端启动完成（数据包已就绪）→ 跑剧本自检。
     *
     * <p>把"剧本文件写错 → 玩家右键只说一句加载失败"这种**静默失效**提前到开服日志里暴露，
     * 编剧也能自己看日志确认台词被读到了、共几行。
     */
    @SubscribeEvent
    public void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent event)
    {
        com.tnc.tnc.dialogue.DialogueDiagnostics.run(event.getServer());
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {
            LOGGER.info("TN-C client setup, player = {}", Minecraft.getInstance().getUser().getName());

            // ★ 关键一步：把我们的投射物模型【登记】给 SpellEngine。
            //   原因（反编译 SpellEngine 0.15.12 得到）：
            //     SpellEngine 渲染投射物时直接查"已烘焙的模型"(ModelManager.getModel(modelId))，
            //     而 Minecraft 只烘焙被 blockstate/item 引用过的模型 —— 我们那个独立的
            //     models/projectile/*.json 没人引用，从未被烘焙 → 查不到 → 渲染成紫黑方块。
            //     别人的模组能用，是因为它们初始化时调用过这个 API 把自己的模型号登记进去。
            //   登记后即可使用【我们自己的】路径，不影响任何别人的法术。
            try {
                net.spell_engine.api.render.CustomModels.registerModelIds(java.util.List.of(
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "projectile/lightingball"),
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "projectile/thunder_ball")));
                LOGGER.info("TN-C: registered 2 projectile model id(s) to SpellEngine");
            } catch (Throwable t) {
                LOGGER.warn("TN-C: projectile model registration skipped ({})", t.toString());
            }
        }

        /**
         * 注册 TN-C 的按键（HUD 上按 V 开魔法石界面）。
         *
         * <p>必须走 MOD 总线 —— {@code RegisterKeyMappingsEvent} 是 mod 生命周期事件，
         * 挂到 FORGE 总线上根本不会被调用，按键会静默不生效。
         */
        @SubscribeEvent
        public static void onRegisterKeyMappings(net.minecraftforge.client.event.RegisterKeyMappingsEvent event)
        {
            com.tnc.tnc.client.MagicStoneKeys.register(event);
            // 战士两条键显式注册：嵌套 @Mod.EventBusSubscriber 自动订阅在本整合包里
            // 出现过"logging 说注册了、事件却没回调"的情况（K 键与连招 Q/E 都受影响）。
            com.tnc.tnc.warrior.client.WarriorPracticeKeys.Registration.register(event);
            com.tnc.tnc.warrior.client.WarriorComboKeys.Registration.register(event);
        }
    }
}

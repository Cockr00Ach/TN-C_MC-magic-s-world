package com.tnc.tnc.npc;

import com.tnc.tnc.TNMod;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * NPC 的通用侧接线：属性 + 刷怪蛋。
 *
 * <p>{@code EntityAttributeCreationEvent} 是 <b>MOD 总线</b>事件，必须在注册之后、实体被使用之前
 * 把属性表交上去 —— 漏了的话实体一生成就抛
 * <i>"Entity tnc:self has no attributes"</i>，而且是**进游戏才炸**，编译期看不出来。
 *
 * <p>刷怪蛋只作为**调试与放置手段**（剧情正式上线后由生成逻辑/任务发放），
 * 但它让"把 Self 扔到岛上"变成一句话的事，所以先做上。
 */
@Mod.EventBusSubscriber(modid = TNMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TNNpcAttributes {

    public static final DeferredRegister<Item> SPAWN_EGGS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TNMod.MODID);

    /** Self 的刷怪蛋（颜色是占位：深棕头发 + 米色围裙）。 */
    public static final RegistryObject<Item> SELF_SPAWN_EGG = SPAWN_EGGS.register("self_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.SELF, 0x4A3424, 0xD6C8AC, new Item.Properties()));

    /** cava 的刷怪蛋（配色：炉火暗红 + 铁灰）。 */
    public static final RegistryObject<Item> CAVA_SPAWN_EGG = SPAWN_EGGS.register("cava_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.CAVA, 0x5A2A18, 0x8A8A8A, new Item.Properties()));
    /* ---------- 矮人同乡（2026-11-25）：体型/模型复用卡瓦，只换皮肤与剧本 ---------- */
    public static final RegistryObject<Item> DWARF_BROM_SPAWN_EGG = SPAWN_EGGS.register("dwarf_brom_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.DWARF_BROM, 0x8C4A2A, 0x3A2A22, new Item.Properties()));
    public static final RegistryObject<Item> DWARF_KADI_SPAWN_EGG = SPAWN_EGGS.register("dwarf_kadi_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.DWARF_KADI, 0xC9B48A, 0x7A6248, new Item.Properties()));
    public static final RegistryObject<Item> DWARF_ORN_SPAWN_EGG = SPAWN_EGGS.register("dwarf_orn_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.DWARF_ORN, 0x4E7A7A, 0x2E3E42, new Item.Properties()));
    public static final RegistryObject<Item> DWARF_TORVI_SPAWN_EGG = SPAWN_EGGS.register("dwarf_torvi_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.DWARF_TORVI, 0x3B3B3E, 0xC9C5BC, new Item.Properties()));
    public static final RegistryObject<Item> DWARF_HARGIN_SPAWN_EGG = SPAWN_EGGS.register("dwarf_hargin_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.DWARF_HARGIN, 0x2E3358, 0xD8D4C8, new Item.Properties()));

    /** 槐的刷怪蛋（配色：钢银 + 战袍蓝）。 */
    public static final RegistryObject<Item> HUAI_SPAWN_EGG = SPAWN_EGGS.register("huai_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.HUAI, 0xB0B6BE, 0x2E5696, new Item.Properties()));

    /** 庄鹊让的刷怪蛋（配色：藏青裙 + 白围裙 —— 与她皮肤的蓝白女仆配色一致）。 */
    public static final RegistryObject<Item> ZHUANGQUERANG_SPAWN_EGG = SPAWN_EGGS.register("zhuangquerang_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.ZHUANGQUERANG, 0x2E4A8C, 0xF0F2F6, new Item.Properties()));

    /**
     * 周坐望的刷怪蛋（配色取自他自己的贴图：素白长袍 + 金饰。
     * 主色 {@code 0xE8E4DA} = 银白须发 / 素袍，副色 {@code 0xB8912F} = 袍上的金色滚边）。
     */
    public static final RegistryObject<Item> ZUOWANG_SPAWN_EGG = SPAWN_EGGS.register("zuowang_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.ZUOWANG, 0xE8E4DA, 0xB8912F, new Item.Properties()));

    /**
     * 暗系巨人 BOSS 的刷怪蛋（配色：黑曜甲片的暗紫 {@code 0x261A2E} + 甲缝间透出的暗红血光 {@code 0x8E2B24}）。
     * 和别的 BOSS 一样留一个蛋，方便验收时一句话把它扔到场上。
     */
    public static final RegistryObject<Item> DARK_GIANT_SPAWN_EGG = SPAWN_EGGS.register("dark_giant_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.DARK_GIANT, 0x261A2E, 0x8E2B24, new Item.Properties()));

    /**
     * 黑魔法师的刷怪蛋（配色：袍子的近黑紫 {@code 0x0C0B15} + 眼缝/符文的暗红 {@code 0xB0202C}）。
     * 和别的 boss 一样留一个蛋 ✓ —— 验收"通身黑暗"的模型和"法术是不是同一套"都靠它一句话扔到场上 ✓。
     */
    public static final RegistryObject<Item> DARK_MAGE_SPAWN_EGG = SPAWN_EGGS.register("dark_mage_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.DARK_MAGE, 0x0C0B15, 0xB0202C, new Item.Properties()));

    /** 深渊海蓝 + 圣甲金。正式生成入口后仍保留刷怪蛋用于验收模型与招式。 */
    public static final RegistryObject<Item> WATER_LEVIATHAN_SPAWN_EGG = SPAWN_EGGS.register(
            "water_leviathan_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(
                    TNNpcs.WATER_LEVIATHAN, 0x06283F, 0xD9B44A, new Item.Properties()));

    private TNNpcAttributes() {
    }

    public static void register(net.minecraftforge.eventbus.api.IEventBus modEventBus) {
        SPAWN_EGGS.register(modEventBus);
    }

    @SubscribeEvent
    public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(TNNpcs.TAVERN_GUEST.get(),net.minecraft.world.entity.npc.Villager.createAttributes().build());
        event.put(TNNpcs.RESIDENT.get(),net.minecraft.world.entity.npc.Villager.createAttributes().build());
        event.put(TNNpcs.SERVICE_NPC.get(),net.minecraft.world.entity.npc.Villager.createAttributes().build());
        event.put(TNNpcs.SELF.get(), TnDialogueNpc.attributes().build());
        event.put(TNNpcs.CAVA.get(), TnDialogueNpc.attributes().build());
        // 矮人同乡（2026-11-25）：和卡瓦同一副属性表；漏了这条，生成即崩 "Entity ... has no attributes"
        event.put(TNNpcs.DWARF_BROM.get(), TnDialogueNpc.attributes().build());
        TNNpcs.CLAN_RESIDENTS.values().forEach(type -> event.put(type.get(), TnDialogueNpc.attributes().build()));
        event.put(TNNpcs.DWARF_KADI.get(), TnDialogueNpc.attributes().build());
        event.put(TNNpcs.DWARF_ORN.get(), TnDialogueNpc.attributes().build());
        event.put(TNNpcs.DWARF_TORVI.get(), TnDialogueNpc.attributes().build());
        event.put(TNNpcs.DWARF_HARGIN.get(), TnDialogueNpc.attributes().build());event.put(TNNpcs.HUAI.get(), TnDialogueNpc.attributes().build());
        event.put(TNNpcs.ZHUANGQUERANG.get(), TnDialogueNpc.attributes().build());
        event.put(TNNpcs.YAN_DARK.get(), com.tnc.tnc.boss.YanDarkBossEntity.createAttributes().build());
        event.put(TNNpcs.APOLLO.get(), com.tnc.tnc.boss.TNApolloEntity.createAttributes().build());
        // ★ 暗系巨人领主（作者 2026-10-03 ✓）—— 生物必须在这里有属性，漏了生成即崩 ✗
        event.put(TNNpcs.DARK_GIANT.get(), com.tnc.tnc.boss.TNDarkGiantEntity.createAttributes().build());
        // ★ 黑魔法师（作者 2026-11-07 ✓）—— 同上，漏了生成即崩 ✗
        event.put(TNNpcs.DARK_MAGE.get(), com.tnc.tnc.boss.TNDarkMageEntity.createAttributes().build());
        event.put(TNNpcs.WATER_LEVIATHAN.get(),
                com.tnc.tnc.boss.TNWaterLeviathanEntity.createAttributes().build());
        event.put(TNNpcs.ZUOWANG.get(), TnDialogueNpc.attributes().build());
        // ★ 光天使（光系第二条链召唤的雕像 ✓）——**生物必须在这里有属性，漏了生成即崩** ✗
        event.put(com.tnc.tnc.magic.TNOrbEntities.ANGEL.get(),
                com.tnc.tnc.light.TNAngelEntity.createAttributes().build());
        // ★ 战斗天使（光法第 4 条链「召唤天使」的召唤物 ✓，会飞那种 ✓）——同样必须在这里有属性 ✗
        event.put(com.tnc.tnc.magic.TNOrbEntities.FIGHTING_ANGEL.get(),
                com.tnc.tnc.light.TNFightingAngelEntity.createAttributes().build());
        // ★ 光明龙**不在这里** ✓ —— 它是投射物（{@code extends Entity} ✗ 不是生物 ✗），
        //   作者 2026-10-02："我要的龙不是怪，你把他怪给我删了" ✓
        //   ⇒ 非生物**不能**注册属性（注册了反而会出问题 ✗），所以这一行是故意没有的 ✓
        // ★ 暗系五个召唤物（作者 2026-10-04："暗魔法的召唤流没实装吗" ✓）
        //   ——**生物，必须在这里有属性** ✗（漏了生成即崩 ✓），每档一套数值 ✓
        event.put(com.tnc.tnc.magic.TNOrbEntities.DARK_IMP.get(),
                com.tnc.tnc.dark.TNDarkSummonEntity.createAttributes(1).build());
        event.put(com.tnc.tnc.magic.TNOrbEntities.DARK_GUARD.get(),
                com.tnc.tnc.dark.TNDarkSummonEntity.createAttributes(2).build());
        event.put(com.tnc.tnc.magic.TNOrbEntities.DARK_LORD.get(),
                com.tnc.tnc.dark.TNDarkSummonEntity.createAttributes(3).build());
        event.put(com.tnc.tnc.magic.TNOrbEntities.DARK_KING.get(),
                com.tnc.tnc.dark.TNDarkSummonEntity.createAttributes(4).build());
        event.put(com.tnc.tnc.magic.TNOrbEntities.EVIL_GOD.get(),
                com.tnc.tnc.dark.TNDarkSummonEntity.createAttributes(5).build());
    }
}

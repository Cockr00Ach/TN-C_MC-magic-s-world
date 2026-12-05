package com.tnc.tnc.npc;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.npc.compat.GeoSelfSupport;
import com.tnc.tnc.npc.compat.MaidNpcSupport;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * TN-C 自己的 NPC 实体注册表。
 *
 * <p><b>为什么我们自己注册，而不是用原作者那套</b>：原作者的 {@code ysjxmodel} 是闭源
 * （All Rights Reserved），而他的皮肤 NPC（{@code PlayerSkinNpcEntity}）把每个 NPC 的贴图
 * <b>硬编码在静态字段里</b> —— 既改不了 jar，也没法加人。所以 TN-C 的 NPC 一律自己注册。
 *
 * <p>这套写法就是后面 cava（铁匠）/ riggen（黑市商人）的模板：加一个实体 = 这里加一行。
 */
public final class TNNpcs {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, TNMod.MODID);

    /**
     * A. Self —— 酒馆老板（中立派系）。
     *
     * <p>参数说明（Forge 1.20.1）：
     * <ul>
     *   <li>{@code sized(0.6F, 1.8F)} —— 玩家尺寸（宽 0.6 / 高 1.8），皮肤模型才不会被拉伸；</li>
     *   <li>{@code clientTrackingRange(10)} —— 10 个区块内客户端会收到它（要看得见人）；</li>
     *   <li>{@code MobCategory.MISC} —— 不参与任何刷怪规则。他是剧情 NPC，只能被我们放出来，
     *       不会自然生成，也不会因为玩家走远而消失（要不要消失由实体类里
     *       {@code removeWhenFarAway} 决定，我们让它不消失）。</li>
     * </ul>
     *
     * <p><b>模型分流（2026-09-22，动画系统MMM 加）</b>：与庄鹊让同一套写法 ——
     * 装了 GeckoLib（整合包一定有）→ 实体是 {@link SelfBedrockNpcEntity}，
     * 客户端用 GeckoLib 画 {@code self.geo.json} ✓（**能播 Blockbench 关键帧**，剧情演出靠它）；
     * 没装 → 就是 {@link SelfNpcEntity}，原版人形 + 64×64 皮肤 ✓。
     * 分流点 {@link GeoSelfSupport}（那里才引用 GeckoLib 的类型，避免整个 mod 加载不了 ✗）✓。
     *
     * <p>⚠️ 与庄鹊让那边的**关键区别**：这里的实体类型字段**保持**
     * {@code RegistryObject<EntityType<SelfNpcEntity>>}（不改成通配符）——
     * 因为 {@code TNNpcAttributes} / {@code NpcCommand} / {@code NpcPlacementDefaults} 都在按
     * {@code SelfNpcEntity} 用这个字段，改成通配符会牵动一串别人的文件 ✗；
     * 而两种实体类型都满足这个签名（一个是父类，一个是它的子类）✓。
     */
    public static final RegistryObject<EntityType<SelfNpcEntity>> SELF = registerSelf();
    public static final RegistryObject<EntityType<com.tnc.tnc.tavern.TavernGuestEntity>> TAVERN_GUEST=ENTITY_TYPES.register("tavern_guest",()->EntityType.Builder.of(com.tnc.tnc.tavern.TavernGuestEntity::new,MobCategory.MISC).sized(.6F,1.2F).clientTrackingRange(10).build("tnc:tavern_guest"));
    public static final RegistryObject<EntityType<com.tnc.tnc.home.ResidentEntity>> RESIDENT=ENTITY_TYPES.register("resident",()->EntityType.Builder.of(com.tnc.tnc.home.ResidentEntity::new,MobCategory.MISC).sized(.6F,1.95F).clientTrackingRange(8).build("tnc:resident"));
    public static final RegistryObject<EntityType<com.tnc.tnc.adventure.TownServiceNpc>> SERVICE_NPC = ENTITY_TYPES.register("town_service",
            ()->EntityType.Builder.of(com.tnc.tnc.adventure.TownServiceNpc::new,MobCategory.MISC).sized(0.6f,1.95f).clientTrackingRange(10).build("tnc:town_service"));

    private static RegistryObject<EntityType<SelfNpcEntity>> registerSelf() {
        if (GeoSelfSupport.available()) {
            return ENTITY_TYPES.register("self", () -> EntityType.Builder
                    .of(GeoSelfSupport::create, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build("tnc:self"));
        }
        return ENTITY_TYPES.register("self", () -> EntityType.Builder
                .of(SelfNpcEntity::new, MobCategory.MISC)
                .sized(0.6F, 1.8F)
                .clientTrackingRange(10)
                .build("tnc:self"));
    }

    /**
     * B. cava —— 铁匠老板（中立派系），槐的父亲。
     *
     * <p>剧情第一段第三场「一面没打完的盾」在他铺子里。矮人身高与专属工装模型相符。
     */
    public static final RegistryObject<EntityType<CavaNpcEntity>> CAVA =
            ENTITY_TYPES.register("cava", () -> EntityType.Builder
                    .of(CavaNpcEntity::new, MobCategory.MISC)
                    .sized(0.80F, 1.70F)
                    .clientTrackingRange(10)
                    .build("tnc:cava"));

    /**
     * 矮人同乡：布罗姆（掌炉）、卡迪（学徒）、奥恩（淬火）、托尔维（矿工）。
     *
     * <p>用户 2026-11-25："照着那个矮人形象模仿着多做几个"。体型、眼睛高度、模型全部复用卡瓦那套，
     * 只是皮肤与剧本不同 —— 所以这里用一个 helper 统一注册，加人只需要一行 + 一张皮肤 + 一个剧本。
     */
    public static final RegistryObject<EntityType<DwarfBromEntity>> DWARF_BROM =
            dwarf("dwarf_brom", DwarfBromEntity::new, 0.84F, 1.72F);    // 宽肩掌炉工
    public static final RegistryObject<EntityType<DwarfKadiEntity>> DWARF_KADI =
            dwarf("dwarf_kadi", DwarfKadiEntity::new, 0.70F, 1.50F);    // 瘦小学徒
    public static final RegistryObject<EntityType<DwarfOrnEntity>> DWARF_ORN =
            dwarf("dwarf_orn", DwarfOrnEntity::new, 0.80F, 1.70F);      // 和卡瓦同高
    public static final RegistryObject<EntityType<DwarfTorviEntity>> DWARF_TORVI =
            dwarf("dwarf_torvi", DwarfTorviEntity::new, 0.86F, 1.76F);  // 老矿工最壮
    public static final RegistryObject<EntityType<DwarfHarginEntity>> DWARF_HARGIN =
            dwarf("dwarf_hargin", DwarfHarginEntity::new, 0.82F, 1.74F); // 族长

    public static final java.util.Map<DwarfTrade, RegistryObject<EntityType<DwarfResident>>> CLAN_RESIDENTS = residents();

    private static java.util.Map<DwarfTrade, RegistryObject<EntityType<DwarfResident>>> residents() {
        var types = new java.util.EnumMap<DwarfTrade, RegistryObject<EntityType<DwarfResident>>>(DwarfTrade.class);
        for (DwarfTrade trade : DwarfTrade.values()) {
            types.put(trade, dwarf(trade.id, (type, level) -> new DwarfResident(type, level, trade), .8F, 1.7F));
        }
        return java.util.Collections.unmodifiableMap(types);
    }

    private static <T extends DwarfNpcEntity> RegistryObject<EntityType<T>> dwarf(
            String id, EntityType.EntityFactory<T> factory, float width, float height) {
        return ENTITY_TYPES.register(id, () -> EntityType.Builder
                .of(factory, MobCategory.MISC)
                .sized(width, height)         // 各自的体格：学徒矮一头，矿工更壮
                .clientTrackingRange(10)
                .build("tnc:" + id));
    }

    /** 槐—— cava 的儿子，小队里的战士。参数同前两个。 */
    public static final RegistryObject<EntityType<HuaiNpcEntity>> HUAI =
            ENTITY_TYPES.register("huai", () -> EntityType.Builder
                    .of(HuaiNpcEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build("tnc:huai"));

    /**
     * 庄鹊让 —— 卷五《代》的角色（作者 2026-09-22："先当 NPC 做"，且"保持女仆模型"）。
     *
     * <p>参数与前面三个完全一致（玩家尺寸 / 不参与刷怪 / 10 区块追踪）。
     *
     * <p><b>模型分流</b>：装了 GeckoLib（整合包一定有）→ 实体是
     * {@code ZhuangquerangMaidNpcEntity}，客户端用 GeckoLib 画<b>女仆模型</b> ✓；
     * 没装 → 父类 {@code ZhuangquerangNpcEntity}，原版人形 + 64×64 降级皮肤 ✓。
     * 分流点见 {@code com.tnc.tnc.npc.compat.MaidNpcSupport}（那里才引用 GeckoLib 的类型，
     * 避免"没装 GeckoLib 就整个 mod 加载不了" ✗）。
     *
     * <p>注意 <b>id 就是 {@code zhuangquerang}</b> —— {@code /tnc npc} 的 id 是
     * <b>按注册表查实体类型</b>解析的（见 {@code NpcCommand}），所以这里注册完，
     * {@code /tnc npc here zhuangquerang} 立刻可用 ✓，不用再改命令代码。
     * 唯一要同步的地方是 {@code purge all} 的名单 ✗（那里是硬编码数组）。
     */
    public static final RegistryObject<EntityType<ZhuangquerangNpcEntity>> ZHUANGQUERANG = registerZhuangquerang();

    private static RegistryObject<EntityType<ZhuangquerangNpcEntity>> registerZhuangquerang() {
        if (MaidNpcSupport.available()) {
            return ENTITY_TYPES.register("zhuangquerang", () -> EntityType.Builder
                    .of(MaidNpcSupport::create, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build("tnc:zhuangquerang"));
        }
        return ENTITY_TYPES.register("zhuangquerang", () -> EntityType.Builder
                .of(ZhuangquerangNpcEntity::new, MobCategory.MISC)
                .sized(0.6F, 1.8F)
                .clientTrackingRange(10)
                .build("tnc:zhuangquerang"));
    }

    /** 公孙衍（迷失）—— 两阶段 Boss（作者 2026-09-30 指定）✓ */
    public static final RegistryObject<EntityType<com.tnc.tnc.boss.YanDarkBossEntity>> YAN_DARK =
            ENTITY_TYPES.register("yan_dark", () -> EntityType.Builder
                    .of(com.tnc.tnc.boss.YanDarkBossEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.4F)
                    .clientTrackingRange(12)
                    .build("tnc:yan_dark"));
    /** 阿波罗 —— 光系 Boss（哥特大祭司外形，作者 2026-10-01 指定）✓ */
    public static final RegistryObject<EntityType<com.tnc.tnc.boss.TNApolloEntity>> APOLLO =
            ENTITY_TYPES.register("apollo", () -> EntityType.Builder
                    .of(com.tnc.tnc.boss.TNApolloEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.3F)
                    .clientTrackingRange(12)
                    .build("tnc:apollo"));

    /**
     * ★ 暗系巨人领主（作者 2026-10-03："做一个暗系 boss 的模型，我希望他是一个巨人的模型，
     * 然后通身穿戴盔甲，这个盔甲可以直接融到模型里面去，一个巨兽人领主的感觉" ✓）。
     *
     * <p>模型：{@code geo/entity/dark_giant.geo.json}（盔甲是长在模型里的方块 ✓）＋
     * 预览图 {@code docs/previews/dark_giant_preview.png} ✓。
     * 碰撞箱按 4.5 格高的巨人给 ✓；★ 属性必须在 {@code TNNpcAttributes} 里也注册 ✗ 漏了生成即崩 ✗。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.boss.TNDarkGiantEntity>> DARK_GIANT =
            ENTITY_TYPES.register("dark_giant", () -> EntityType.Builder
                    .of(com.tnc.tnc.boss.TNDarkGiantEntity::new, MobCategory.MONSTER)
                    .sized(com.tnc.tnc.boss.TNDarkGiantEntity.HITBOX_WIDTH,
                            com.tnc.tnc.boss.TNDarkGiantEntity.HITBOX_HEIGHT)
                    .clientTrackingRange(16)
                    .build("tnc:dark_giant"));

    /**
     * ★ 黑魔法师 —— 暗系第二条 boss ✓（作者 2026-11-07："你做一个黑魔法师，通身黑暗 …… 然后把现在的暗系 boss 的法术绑到它身上" ✓）。
     *
     * <p>{@link #DARK_GIANT 巨兽人领主} 一个字节没动 ✓ —— 作者说那个"到时候拿去做战士那边的 boss" ✓，
     * 这个黑魔法师是**法师系** ✓，法术完全一样（同读 {@code TNDarkGiantSpells} ✓）。
     *
     * <p>模型：{@code geo/entity/dark_mage.geo.json}（{@code tools/gen_dark_mage.py} 生成 ✓），
     * 预览 {@code docs/previews/mobs/dark_mage.png} ✓。碰撞箱按 3.9 格高 / 1.1 格宽给 ✓。
     * ★ 属性必须在 {@code TNNpcAttributes} 里也注册 ✗ 漏了生成即崩 ✗；渲染器必须在
     * {@code TNNpcClientEvents} 里注册 ✗ 漏了客户端崩 ✗。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.boss.TNDarkMageEntity>> DARK_MAGE =
            ENTITY_TYPES.register("dark_mage", () -> EntityType.Builder
                    .of(com.tnc.tnc.boss.TNDarkMageEntity::new, MobCategory.MONSTER)
                    .sized(com.tnc.tnc.boss.TNDarkMageEntity.HITBOX_WIDTH,
                            com.tnc.tnc.boss.TNDarkMageEntity.HITBOX_HEIGHT)
                    .clientTrackingRange(12)
                    .build("tnc:dark_mage"));

    /** 蓝金水渊兽：四倍体型，水下游泳、离水飞行。 */
    public static final RegistryObject<EntityType<com.tnc.tnc.boss.TNWaterLeviathanEntity>> WATER_LEVIATHAN =
            ENTITY_TYPES.register("water_leviathan", () -> EntityType.Builder
                    .of(com.tnc.tnc.boss.TNWaterLeviathanEntity::new, MobCategory.MONSTER)
                    .sized(com.tnc.tnc.boss.TNWaterLeviathanEntity.HITBOX_WIDTH,
                            com.tnc.tnc.boss.TNWaterLeviathanEntity.HITBOX_HEIGHT)
                    .clientTrackingRange(20)
                    .build("tnc:water_leviathan"));

    private TNNpcs() {
    }

    /**
     * 周坐望 —— 大光魔法师、最初魔法协会的成立者，隐居山林（作者 2026-09-28 做好了他的模型）。
     *
     * <p>参数与前面四个完全一致（玩家尺寸 / 不参与刷怪 / 10 区块追踪）。
     *
     * <p><b>模型分流</b>：装了 GeckoLib（整合包一定有）→ 实体是
     * {@code ZuowangBedrockNpcEntity}，客户端用 GeckoLib 画 {@code zuowang.geo.json} ✓；
     * 没装 → 父类 {@code ZuowangNpcEntity}，原版人形 + 64×64 降级皮肤 ✓。
     * 分流点复用 {@code com.tnc.tnc.npc.compat.GeoSelfSupport}（与 self 同一个判断：
     * 两者都只是"想用 GeckoLib 画自己的 Bedrock 模型"）✓。
     *
     * <p>id 就是 {@code zuowang} —— {@code /tnc npc} 的 id 是按注册表查实体类型解析的
     * （见 {@code NpcCommand}），所以注册完 {@code /tnc npc here zuowang} 立刻可用 ✓，
     * 唯一要同步的是 {@code purge all} 的硬编码名单 ✗。
     */
    public static final RegistryObject<EntityType<ZuowangNpcEntity>> ZUOWANG = registerZuowang();

    private static RegistryObject<EntityType<ZuowangNpcEntity>> registerZuowang() {
        if (GeoSelfSupport.available()) {
            return ENTITY_TYPES.register("zuowang", () -> EntityType.Builder
                    .of(GeoSelfSupport::createZuowang, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build("tnc:zuowang"));
        }
        return ENTITY_TYPES.register("zuowang", () -> EntityType.Builder
                .of(ZuowangNpcEntity::new, MobCategory.MISC)
                .sized(0.6F, 1.8F)
                .clientTrackingRange(10)
                .build("tnc:zuowang"));
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
    }
}

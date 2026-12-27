package com.tnc.tnc.magic;

import com.tnc.tnc.TNMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 法术召唤物 / 环绕物的实体注册表（目前只有一颗：环绕雷球）。
 *
 * <p>为什么不塞进 {@code npc.TNNpcs}：那是**剧情 NPC** 的注册表（人形、有对话、有皮肤），
 * 这里是**法术产物**（无 AI、位置由机制层控制）✗ —— 两码事，别混。
 *
 * <p>没有刷怪蛋 ✗：这个实体必须绑主人（{@code TNThunderOrbEntity.bind}）才有意义，
 * 手动放一个出来会立刻自己 discard（没有主人 + 没有 buff）✓。
 */
public final class TNOrbEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, TNMod.MODID);

    public static final RegistryObject<EntityType<com.tnc.tnc.magic.water.TNWaterSpellEntity>> WATER_SPELL =
            ENTITY_TYPES.register("water_spell", () -> EntityType.Builder.of(com.tnc.tnc.magic.water.TNWaterSpellEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(12).updateInterval(1).build("tnc:water_spell"));
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.water.TNWaterBoltEntity>> WATER_BOLT =
            ENTITY_TYPES.register("water_bolt", () -> EntityType.Builder.of(com.tnc.tnc.magic.water.TNWaterBoltEntity::new, MobCategory.MISC)
                    .sized(.3F,.3F).clientTrackingRange(8).updateInterval(1).build("tnc:water_bolt"));
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.water.TNWaterFieldEntity>> WATER_FIELD =
            ENTITY_TYPES.register("water_field", () -> EntityType.Builder.of(com.tnc.tnc.magic.water.TNWaterFieldEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(12).updateInterval(1).build("tnc:water_field"));

    /**
     * ★ <b>水球链 t4/t5 的"法阵群"</b>（作者 2026-11-09：金闪闪那种 —— 平时两个小法阵绕着玩家转，
     * 攻击敌人时一圈法阵亮起来、亮完再一起射出水波 ✓）。
     *
     * <p>它自己是<b>锚点</b>（0.1 格、不碰撞、不可选中 ✗）：所有法阵几何都在
     * {@code client/TNWaterGateRenderer} 里现画，判定（
     * 哪一 tick 射、射谁）在 {@code TNWaterGateEntity} 里 ✓。
     *
     * <p>{@code updateInterval(1)}：它每 tick 贴着玩家走 —— 同步慢了法阵会拖在身后 ✗
     * （黑雾 / 黑夜之手 / 环绕雷球都是同一个理由 ✓）；
     * {@code clientTrackingRange(16)}：法阵要 16 格内都看得见 ✓。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.water.TNWaterGateEntity>> WATER_GATE =
            ENTITY_TYPES.register("water_gate", () -> EntityType.Builder.of(com.tnc.tnc.magic.water.TNWaterGateEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(16).updateInterval(1).build("tnc:water_gate"));

    /**
     * ★ <b>一道水波</b>（齐射里那一发 ✓ 作者："不用原来那样持久，就跟光线一样就行了"）。
     *
     * <p>活 {@code WaterGateRules.lanceTicks()} tick、只结算一次伤害、不碰地形 ✗
     * —— 和老的持续钻掘光柱 {@code TNWaterSpellEntity} 完全是两个东西 ✗。
     * 几何由 {@code client/TNWaterLanceRenderer} 用 {@code WaterBeamVisuals} 画（就是那根"加粗的闪电"✓）。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.water.TNWaterLanceEntity>> WATER_LANCE =
            ENTITY_TYPES.register("water_lance", () -> EntityType.Builder.of(com.tnc.tnc.magic.water.TNWaterLanceEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(16).updateInterval(1).build("tnc:water_lance"));

    /**
     * 火球链的自有投射物。
     *
     * <p>{@code updateInterval(1)}：火球飞得快，位置要每 tick 同步，不然客户端会看到它一跳一跳。
     * 碰撞判定在服务端做（见 {@code TNFireBoltEntity.tick}），客户端只跟位置 + 撒粒子。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.fire.TNFireBoltEntity>> FIRE_BOLT =
            ENTITY_TYPES.register("fire_bolt", () -> EntityType.Builder.of(com.tnc.tnc.magic.fire.TNFireBoltEntity::new, MobCategory.MISC)
                    .sized(.3F,.3F).clientTrackingRange(10).updateInterval(1).build("tnc:fire_bolt"));

    /**
     * 熔岩地（火系火球链 t3 起）：贴在落点下方的一块持续灼烧区域。
     *
     * <p>{@code updateInterval(10)}：它自己是静止的、只撒粒子，位置同步慢一点无所谓
     * （省带宽）；判定完全在服务端做。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.fire.TNLavaFieldEntity>> LAVA_FIELD =
            ENTITY_TYPES.register("lava_field", () -> EntityType.Builder.of(com.tnc.tnc.magic.fire.TNLavaFieldEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(12).updateInterval(10).build("tnc:lava_field"));

    /**
     * 火手链：燃烧的巨人手掌。
     *
     * <p>它不是投射物，是"抓取过程"的载体：服务端每 tick 把目标按在掌心里，
     * 客户端只负责把这只手画出来（几何在 {@code client/FireHandRenderer}）。
     * {@code updateInterval(1)} 让相位每 tick 都同步过去，抓着目标时才不会抖。
     */
    /** 衍的雷锲（2026-11-15 交互玩法）：六枚插在地上，15 秒内打光就能反噬他。 */
    /** 风将交互玩法：五个虚影里只有一个是真身（2026-11-15）。 */
    public static final RegistryObject<EntityType<com.tnc.tnc.boss.wind.WindShadowTrial.Shadow>> WIND_SHADOW =
            ENTITY_TYPES.register("wind_shadow", () -> EntityType.Builder.of(com.tnc.tnc.boss.wind.WindShadowTrial.Shadow::new, MobCategory.MISC)
                    .sized(1.35F, 2.25F).clientTrackingRange(10).updateInterval(2).build("tnc:wind_shadow"));

    /** 土系 Boss 交互玩法：场地中心那根有血量的土柱（2026-11-15）。 */
    public static final RegistryObject<EntityType<com.tnc.tnc.boss.earth.TNEarthPillarEntity>> EARTH_PILLAR =
            ENTITY_TYPES.register("earth_pillar", () -> EntityType.Builder.of(com.tnc.tnc.boss.earth.TNEarthPillarEntity::new, MobCategory.MISC)
                    .sized(2.8F, 4.2F).clientTrackingRange(10).updateInterval(2).build("tnc:earth_pillar"));

    public static final RegistryObject<EntityType<com.tnc.tnc.boss.TNThunderNailEntity>> THUNDER_NAIL =
            ENTITY_TYPES.register("thunder_nail", () -> EntityType.Builder.of(com.tnc.tnc.boss.TNThunderNailEntity::new, MobCategory.MISC)
                    .sized(1.45F, 2.6F).clientTrackingRange(10).updateInterval(2).build("tnc:thunder_nail"));

    public static final RegistryObject<EntityType<com.tnc.tnc.magic.fire.TNFlameHandEntity>> FLAME_HAND =
            ENTITY_TYPES.register("flame_hand", () -> EntityType.Builder.of(com.tnc.tnc.magic.fire.TNFlameHandEntity::new, MobCategory.MISC)
                    .sized(2.0F, 3.4F).clientTrackingRange(12).updateInterval(1).build("tnc:flame_hand"));

    /**
     * 熔岳天倾（火球链 t4）的头顶法阵。
     *
     * <p>{@code updateInterval(2)}：它跟着施法者移动，位置同步慢会看起来"飘在后面"。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.fire.TNSkyfallEntity>> SKYFALL =
            ENTITY_TYPES.register("skyfall", () -> EntityType.Builder.of(com.tnc.tnc.magic.fire.TNSkyfallEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(16).updateInterval(2).build("tnc:skyfall"));

    /** 炎葬（火球链 t5）的自身周围法阵。同样跟着施法者走，所以同步要快一点。 */
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.fire.TNMeteorFallEntity>> METEOR_FALL =
            ENTITY_TYPES.register("meteor_fall", () -> EntityType.Builder.of(com.tnc.tnc.magic.fire.TNMeteorFallEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(16).updateInterval(2).build("tnc:meteor_fall"));

    /**
     * 燃烧链起手时"围着自己的那圈火"（作者 2026-10-11 要求：不要粒子、要真实建模）。
     *
     * <p>{@code updateInterval(1)}：它每 tick 贴着施法者走，起手时人还在移动，
     * 同步慢了火会"飘在身后" ✗（和 {@link TNSkyfallEntity} 同一个理由）。
     *
     * <p>尺寸给 0.1 见方：碰撞毫无意义（{@code isPickable}/{@code isAttackable} 都是 false），
     * 真正的显示范围由渲染器和 {@code getBoundingBoxForCulling} 决定 ✓。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.fire.TNBurnAuraEntity>> BURN_AURA =
            ENTITY_TYPES.register("burn_aura", () -> EntityType.Builder.of(com.tnc.tnc.magic.fire.TNBurnAuraEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(10).updateInterval(1).build("tnc:burn_aura"));

    /**
     * 陨星坠落地时**甩出来的真实岩浆**（火球链 t5）。
     *
     * <p>它自己不画任何东西 —— 表现全在它每 tick 放/擦的那块岩浆方块上
     * （见 {@code magic/fire/TNMeteorSplashEntity}），所以渲染器是空的 ✓
     *
     * <p>{@code updateInterval(1)}：岩浆一 tick 挪一格，同步慢了就会看到"跳格"✗
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.fire.TNMeteorSplashEntity>> METEOR_SPLASH =
            ENTITY_TYPES.register("meteor_splash", () -> EntityType.Builder.of(com.tnc.tnc.magic.fire.TNMeteorSplashEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(10).updateInterval(1).build("tnc:meteor_splash"));

    /**
     * 环绕雷球。
     *
     * <p>{@code updateInterval(2)}：位置每 2 tick 同步一次 —— 环绕是持续运动的，
     * 默认的 3 tick 会让它在客户端看起来一顿一顿的 ✓。
     */
    /**
     * 环绕雷球。
     *
     * <p><b>`updateInterval(1)`：位置每 tick 同步一次</b> ✗ 原来是 2 —— 那时它 80 tick 转一圈还行，
     * 后来作者要求"转速快一倍"（40 tick 一圈）＋"绕得更远"（6 格），2 tick 一次的插值就明显**卡顿**了
     * （作者 2026-09-22："环绕的帧率低还是卡啊，我感觉转的不流畅"）→ 改成每 tick ✓。
     */
    public static final RegistryObject<EntityType<TNThunderOrbEntity>> THUNDER_ORB =
            ENTITY_TYPES.register("thunder_orb", () -> EntityType.Builder
                    .of(TNThunderOrbEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("tnc:thunder_orb"));

    /**
     * 地上的魔法阵（主链雷法 5 档 ＋ 雷球链 t3/t4/t5 施法时留下）✓
     *
     * <p>尺寸给 0.1：它只是个贴地面片、没有碰撞、不可选中 ✓（碰撞箱小一点，免得挡路）。
     *
     * <p><b>`updateInterval(1)`</b>：原来 10 ✗ —— 半径/时长是走 {@code SynchedEntityData} 同步的，
     * 10 tick 一次意味着<b>客户端可能先收到"实体已生成"、过最多 0.5 秒才收到尺寸</b>，
     * 而渲染器在尺寸为 0 时直接 return → 表现就是"晚半拍、然后啪地冒出来" ✗
     * （作者 2026-09-27："魔法阵出现的不是很流畅……释放出魔法的那一刻就出现"）→ 改成每 tick ✓。
     */
    public static final RegistryObject<EntityType<TNMagicCircleEntity>> MAGIC_CIRCLE =
            ENTITY_TYPES.register("magic_circle", () -> EntityType.Builder
                    .of(TNMagicCircleEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("tnc:magic_circle"));

    /**
     * 爆炸冲击波 —— 由法术 JSON 的 {@code SPAWN} 动作在爆炸点生成 ✓
     * （引擎的 SPAWN 只能指定实体类型，所以"冲击波"必须是独立类型，见 {@link TNShockwaveEntity}）。
     */
    public static final RegistryObject<EntityType<TNShockwaveEntity>> SHOCKWAVE =
            ENTITY_TYPES.register("shockwave", () -> EntityType.Builder
                    .of(TNShockwaveEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build("tnc:shockwave"));

    /**
     * A single falling-bolt visual (primary chain: field / storm / strike).
     *
     * <p>Author 2026-09-27: these three must strike with the flash model he made, the same
     * way heavenly thunder does - not with particle arcs. Damage is dealt by the mechanic
     * layer; this entity only draws the author's bolt model for a few ticks.
     */
    public static final RegistryObject<EntityType<TNLightningStrikeEntity>> LIGHTNING_STRIKE =
            ENTITY_TYPES.register("lightning_strike", () -> EntityType.Builder
                    .of(TNLightningStrikeEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("tnc:lightning_strike"));

    /**
     * ★ 绕在施法者身上的一圈<b>雷笼</b>（作者 2026-11-05："类似蛛网一样的雷网特效，
     * 可以丰富我们的法阵还有自身周围的特效" ✓）。
     *
     * <p>纯表现（{@link TNLightningAuraEntity}）：跟着主人走、不碰任何实体、不结算伤害 ✓。
     * 碰撞箱 0.1 只是一颗"锚点"—— 5 格宽/高的雷笼全在渲染器里现画；
     * 剔除盒在实体里覆盖过了，所以贴着它往上看也不会被视锥裁掉 ✓。
     * <b>{@code updateInterval(1)}</b>：它每 tick 都要跟着人跑，10 tick 同步一次会"拖尾"✗。
     */
    public static final RegistryObject<EntityType<TNLightningAuraEntity>> LIGHTNING_AURA =
            ENTITY_TYPES.register("lightning_aura", () -> EntityType.Builder
                    .of(TNLightningAuraEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("tnc:lightning_aura"));

    /**
     * ★ <b>雷龙</b>（作者 2026-11-05："t5 砸下雷电之后，砸中的地面有龙直冲云霄"）。
     *
     * <p>纯表现（{@link TNLightningDragonEntity}）：钉在落点、按 {@code age} 沿螺旋冲上 50 多格，
     * 模型由渲染器现画（几百个方块 ＋ 雷电勾线 ✓）。
     * <b>{@code clientTrackingRange(16)}</b>：它比普通落雷大得多，站在 200 格外也应该看得见
     * 天上那条发光的龙 ✓（渲染器里另有 131072 格² 的距离上限）。
     */
    public static final RegistryObject<EntityType<TNLightningDragonEntity>> LIGHTNING_DRAGON =
            ENTITY_TYPES.register("lightning_dragon", () -> EntityType.Builder
                    .of(TNLightningDragonEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .build("tnc:lightning_dragon"));

    /**
     * ★ <b>横向电弧</b>（作者 2026-11-05："闪电链的 t1 和 t3 怎么没特效一样"）。
     *
     * <p>纯表现（{@link TNLightningArcEntity}）：从实体位置拉一条雷电到 {@code +offset}，
     * 活几 tick 就散。t1 电花／t3 雷击／雷锲链的节点间电弧都靠它 ✓。
     * {@code updateInterval(20)}：它自己不动，端点只在生成时同步一次 ✓。
     */
    public static final RegistryObject<EntityType<TNLightningArcEntity>> LIGHTNING_ARC =
            ENTITY_TYPES.register("lightning_arc", () -> EntityType.Builder
                    .of(TNLightningArcEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(12)
                    .updateInterval(20)
                    .build("tnc:lightning_arc"));

    /**
     * ★ 光系第二条链 t3/t4/t5 召唤的**光天使** ✓（作者 2026-10-01 做的 Bedrock 模型 ✓）。
     *
     * <p>它是 {@link com.tnc.tnc.light.TNAngelEntity}（GeckoLib 生物 ✓，纯雕像：无敌/无 AI/不推动别人 ✓）。
     * 尺寸由法术定（2 / 3 / 5 格高 ✓）；碰撞箱给一个正常玩家大小即可（它不可选中 ✓）。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.light.TNAngelEntity>> ANGEL =
            ENTITY_TYPES.register("angel", () -> EntityType.Builder
                    .of(com.tnc.tnc.light.TNAngelEntity::new, MobCategory.MISC)
                    .sized(0.7F, 2.5F)
                    .clientTrackingRange(12)
                    .updateInterval(2)
                    .build("tnc:angel"));

    /**
     * ★ 光系第三条链「光线」的**实体光柱** ✓（作者 2026-10-01："光线我想要实体的" ✗）。
     *
     * <p>它是 {@link com.tnc.tnc.light.TNLightBeamEntity}（纯表现 + 自己判伤 ✓）：
     * 实体只有一个点，**光柱是渲染器画出来的**（本地 +Z 方向长 {@code length} 格 ✓）。
     * 所以 {@code updateInterval(1)} 很关键 ✗ —— 不然客户端会"先收到实体、过一会才知道多粗多长"，
     * 表现就是那根柱子晚半拍才冒出来 ✗（魔法阵那轮踩过同样的坑 ✓）。
     * {@code clientTrackingRange(16)} 给得大一些：远处的大光柱也要看得见 ✓。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.light.TNLightBeamEntity>> LIGHT_BEAM =
            ENTITY_TYPES.register("light_beam", () -> EntityType.Builder
                    .of(com.tnc.tnc.light.TNLightBeamEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .updateInterval(1)
                    .build("tnc:light_beam"));

    /**
     * 射线链 t4「炎魔龙之怒」的巨阵实体 ✓
     *
     * <p>它自己画：地上那个大法阵 + 东南西北 4 根黑曜石巨柱 + 柱顶 4 颗太阳感圆球 + 4 条激光 ✓
     * （作者要求"不改地形"✗ ⇒ 柱子是**纯视觉**，一根真方块都不放 ✓）
     *
     * <p>{@code updateInterval(1)}：4 条光线的目标 id 要尽快同步给客户端 ✗
     * —— 晚了激光会"追着上一个目标画" ✗（法阵那轮踩过同样的坑 ✓）
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.fire.TNFlameDemonField>> FLAME_DEMON_FIELD =
            ENTITY_TYPES.register("flame_demon_field", () -> EntityType.Builder
                    .of(com.tnc.tnc.magic.fire.TNFlameDemonField::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("tnc:flame_demon_field"));

    /** 射线链 t5「太阳の审判」的法阵 + 太阳光球实体 ✓（收场会**真的**炸掉地形 ✗）。 */
    public static final RegistryObject<EntityType<com.tnc.tnc.magic.fire.TNSolarJudgmentField>> SOLAR_JUDGMENT =
            ENTITY_TYPES.register("solar_judgment", () -> EntityType.Builder
                    .of(com.tnc.tnc.magic.fire.TNSolarJudgmentField::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("tnc:solar_judgment"));

    /**
     * ★ 光法第 4 条链「召唤天使」的**战斗天使** ✓（作者 2026-10-02："我制作了一个 fightingangel，你先把他做成怪" ✓）。
     *
     * <p>和上面那位"雕像天使"（{@link #ANGEL}）是两个东西 ✗：那个是第二条链法阵中心的无敌雕像，
     * 这个是**会飞、跟着你、替你打怪**的召唤物 ✓（见 {@link com.tnc.tnc.light.TNFightingAngelEntity} ✓）。
     *
     * <p>档位由法术写入（t1..t5 ✓），渲染器按档位放大 0.70 → 1.40 ✓；
     * 碰撞箱按模型原尺寸给（0.9 × 2.2 格 ✓ —— 视觉缩放只影响画面，不影响打不打得到 ✓）。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.light.TNFightingAngelEntity>> FIGHTING_ANGEL =
            ENTITY_TYPES.register("fighting_angel", () -> EntityType.Builder
                    .of(com.tnc.tnc.light.TNFightingAngelEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 2.2F)
                    .clientTrackingRange(12)
                    .updateInterval(2)
                    .build("tnc:fighting_angel"));

    /**
     * ★ 光系第五条链「光龙」<b>扔出去的那条龙</b> ✓（作者 2026-10-02："新增加一条光龙链" ✓）。
     *
     * <p>★ 它是 {@link com.tnc.tnc.light.TNDragonEntity} —— **和雷球同一类东西** ✓：
     * 基类是 {@code Entity} ✗ 不是生物 ✗（作者同日："我要的龙不是怪，你把他怪给我删了，
     * 我要的是跟雷球一样，扔出去，一条龙冲出去" ✓）⇒ 所以这里是
     * <b>{@code MobCategory.MISC}</b>（和雷球/光柱/魔法阵一个分类 ✓），
     * 而且 {@code TNNpcAttributes} 里**没有它**（非生物不注册属性 ✓）。
     *
     * <p>碰撞箱只给身体那一小段（2.5 × 2 格 ✓）—— 23 格全进碰撞箱会卡墙 ✗；
     * 渲染缩放由法术写进实体（t3 0.30 / t4 0.90 / t5 3.00 ✓），剔除由实体自己按体长撑 ✓；
     * {@code updateInterval(1)} —— 它飞得快，隔久了客户端会一卡一卡 ✗（光柱那条同理 ✓）。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.light.TNDragonEntity>> LIGHT_DRAGON =
            ENTITY_TYPES.register("light_dragon", () -> EntityType.Builder
                    .of(com.tnc.tnc.light.TNDragonEntity::new, MobCategory.MISC)
                    .sized(2.5F, 2.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("tnc:light_dragon"));

    /**
     * ★★ <b>龙真正的实体（2026-10-04 起）</b> —— 原版 {@link net.minecraft.world.entity.Display.BlockDisplay} ✓。
     *
     * <p>作者："<b>龙释放还是异常，都没法出现啊大哥，你把他当成block来使用好不好</b>" ✓
     * ⇒ 不再走 GeckoLib（那条路上"非生物实体 yaw 恒为 0 / 大模型被视锥剔掉 / 出生点被推到
     * 几十格外"三件事叠起来，实机就是"根本没法出现"✗），
     * 改成**方块模型 + 原版 Display** ✓（见 {@code light/TNDragonDisplayEntity} ✓）。
     *
     * <p>光龙 / 暗龙**共用这一个实体类型** ✓ —— 差别只有"挂哪个载体方块" ✓
     * （{@code tnc:dragon_display_light} / {@code _dark} ✓），
     * 法术生成时用 {@code setCarrier(...)} 指定 ✓。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.light.TNDragonDisplayEntity>> DRAGON =
            ENTITY_TYPES.register("dragon", () -> EntityType.Builder
                    .of(com.tnc.tnc.light.TNDragonDisplayEntity::new, MobCategory.MISC)
                    .sized(2.5F, 2.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("tnc:dragon"));

    /**
     * ★ 暗系链「暗龙」<b>扔出去的那条暗龙</b> ✓（作者 2026-10-02：<b>"复制一下光龙，生成一个暗龙"</b> ✓）。
     *
     * <p>它就是上面那条光龙的**暗色镜像** ✓ —— 实体类**完全一样**
     * （{@link com.tnc.tnc.light.TNDragonEntity} ✓，冲/环绕/撞伤那套逻辑一个字没改 ✗），
     * 差别只有两处：
     * <ul>
     *   <li><b>实体类型不同</b>（{@code tnc:dark_dragon} ✓）⇒ 客户端走另一个渲染器 + 另一张贴图
     *       （{@code dark/client/TNDarkDragonGeoModel} ✓）；</li>
     *   <li>法术生成时调一次 {@code entity.setDark(true)} ✓ ⇒ 粒子换成灵魂火 + 黑烟 ✓。</li>
     * </ul>
     * 同样是投射物（{@code MobCategory.MISC} ✓ 不是生物 ✗、**不注册属性** ✓）。
     */
    public static final RegistryObject<EntityType<com.tnc.tnc.light.TNDragonEntity>> DARK_DRAGON =
            ENTITY_TYPES.register("dark_dragon", () -> EntityType.Builder
                    .of(com.tnc.tnc.light.TNDragonEntity::new, MobCategory.MISC)
                    .sized(2.5F, 2.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("tnc:dark_dragon"));

    // ------------------------------------------------------------------
    //  ★ 暗系第三条链「召唤」的五个召唤物 ✓（作者 2026-10-04："暗魔法的召唤流没实装吗" ✓）
    //    五个模型差得远（5/8/10/11/18 骨骼 ✗）⇒ 注册成**五个实体类型** ✓：
    //    这样一个类（{@code dark/TNDarkSummonEntity}）就能按类型读出档位 ✓，
    //    每档还能有自己的名字（小恶魔 / 暗卫 / … ✓）和自己的属性表 ✓。
    // ------------------------------------------------------------------

    /** t1 小恶魔（0.69 格，飘着的一团）✓ */
    public static final RegistryObject<EntityType<com.tnc.tnc.dark.TNDarkSummonEntity>> DARK_IMP =
            summonType("dark_imp", 0.7F, 0.9F);
    /** t2 暗卫（1.88 格，单刀）✓ */
    public static final RegistryObject<EntityType<com.tnc.tnc.dark.TNDarkSummonEntity>> DARK_GUARD =
            summonType("dark_guard", 0.8F, 1.9F);
    /** t3 暗之统领（1.88 格，双刀 + 披风）✓ */
    public static final RegistryObject<EntityType<com.tnc.tnc.dark.TNDarkSummonEntity>> DARK_LORD =
            summonType("dark_lord", 0.8F, 1.9F);
    /** t4 暗之国王（2.0 格，王冠）✓ */
    public static final RegistryObject<EntityType<com.tnc.tnc.dark.TNDarkSummonEntity>> DARK_KING =
            summonType("dark_king", 0.9F, 2.0F);
    /** t5 邪神（2.38 格，六臂 + 光环）✓ */
    public static final RegistryObject<EntityType<com.tnc.tnc.dark.TNDarkSummonEntity>> EVIL_GOD =
            summonType("evil_god", 1.1F, 2.4F);

    private static RegistryObject<EntityType<com.tnc.tnc.dark.TNDarkSummonEntity>> summonType(
            String id, float width, float height) {
        return ENTITY_TYPES.register(id, () -> EntityType.Builder
                .of(com.tnc.tnc.dark.TNDarkSummonEntity::new, MobCategory.CREATURE)
                .sized(width, height)
                .clientTrackingRange(10)
                .build("tnc:" + id));
    }

    /**
     * ★ <b>黑雾</b>（暗系第四条链：黑雾 / 领域）✓（作者 2026-10-09："你全做吧"）。
     *
     * <p>它就是引擎 {@code SpellCloud} 的<b>子类</b> ✓ —— 法术 JSON 写
     * {@code "entity_type_id": "tnc:fog"} 之后，{@code SpellHelper.placeCloud} 会
     * {@code create(level)} 出这个类（随后强转成 {@code SpellCloud}）✓，
     * 于是那五个法术的雾就能<b>跟着施法者走</b>（t3 起）✓、并托管一张跟着走的
     * <b>边界法阵</b> ✓（见 {@link DarkFogCloudEntity}）。
     *
     * <p>尺寸给 <b>9 × 6</b>：它不是"实心方块"，而是要画成一大团低矮的穹顶云 ✓ ——
     * 包围盒偏小会让客户端的可见性剔除把雾<b>提前剪掉</b> ✗（10 格高的天使踩过这个坑：
     * 抬头看天使整尊消失，见 {@code TNAngelEntity.getBoundingBoxForCulling}）；
     * {@code clientTrackingRange} 也要够大，否则站在雾里的玩家收不到这片雾 ✓。
     *
     * <p><b>{@code updateInterval(1)}</b>：t3 起雾的位置每 tick 都在变，
     * 2 tick 同步一次就会看起来一顿一顿 ✗（环绕雷球当初就是这么被作者抓到的 ✓）。
     */
    // SpellCloud is supplied by the optional engine; isolated tests have no engine.
    public static final RegistryObject<EntityType<DarkFogCloudEntity>> FOG =
            net.minecraftforge.fml.ModList.get().isLoaded("spell_engine")
            ? ENTITY_TYPES.register("fog", () -> EntityType.Builder
                    .of(DarkFogCloudEntity::new, MobCategory.MISC)
                    .sized(9.0F, 6.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("tnc:fog")) : null;

    /**
     * ★ <b>吸血</b>（暗系第二条链「以伤换伤」改成"从敌人身上抽血"之后的结算点）✓
     * （作者 2026-10-09："我希望这个技能可以对敌人释放……扣除敌人的生命值并暂时提高我自己的血上限"）。
     *
     * <p>它不是投射物、也不需要可见的渲染 ✓ —— 法术 JSON 的 {@code impact} 里一条
     * {@code SPAWN}（{@code entity_type_id: "tnc:drain"}）会在<b>命中那一刻</b>让引擎造出它，
     * 并通过 {@code SpellSpawnedEntity} 回调把<b>施法者</b>交给我们 ✓
     * （引擎的 DAMAGE/HEAL/STATUS_EFFECT 做不到"按目标百分比扣血"，也做不到"把收益给施法者" ✗）。
     * 它活几 tick、结算完自己 discard ✓。
     *
     * <p>⚠️ 它**必须有客户端渲染器** ✗ —— 实体类型缺少渲染器 = 一生成就
     * {@code entityrenderer is null} 卡退（`OrbEntityRendererCoverageTest` 会在构建期拦住 ✓），
     * 所以客户端给它注册了一个**什么都不画**的渲染器 ✓（见 {@code client/TNSpellOrbClientEvents}）。
     */
    public static final RegistryObject<EntityType<TNDarkDrainEntity>> DRAIN =
            net.minecraftforge.fml.ModList.get().isLoaded("spell_engine")
            ? ENTITY_TYPES.register("drain", () -> EntityType.Builder
                    .of(TNDarkDrainEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .build("tnc:drain")) : null;

    /**
     * ★ <b>黑夜之手 · 抓住不放的那只手</b>（暗系第一条链的重做，2026-10-10）✓
     *
     * <p>作者这次要的是《Re:Zero》486 的「不可视之手」那一路：
     * <b>从自己背后伸出去、抓住目标不放、把目标拽回来、松手前捏碎</b> ✓。
     * 并且 2026-10-10 追加了三条把"引擎投射物"那条路否掉的要求 ✗：
     * 「手一直在旋转」、「不是掌心对着别人」、「不能所有手都直直飞出去，要有**弯的弧线**」
     * —— 引擎的 {@code LaunchProperties} 只有 velocity/多发（javap 确认，没有弧线/散射字段 ✗），
     * 姿态又由引擎的 {@code ALONG_MOTION} 跟着**运动矢量**走 ⇒ 三件事在引擎那边都改不动 ✓。
     *
     * <p>所以现在<b>飞行这一段也归我们</b> ✓：法术 JSON 改成
     * {@code release.target.type = "SELF"}（不再产生引擎投射物 ✗），由
     * {@link TNDarkHandMechanics} 在 {@code SPELL_CAST} 的 RELEASE 上调用
     * {@link TNNightGripEntity#launch} —— 手从施法者<b>后背</b>出发，沿<b>二次贝塞尔弧线</b>甩向
     * 瞄准锁定的目标（每只手一条不同的弧 ✓），到了就抓住 ✓。
     * 这一条也是**已验证**的：本仓有 50 个 SELF 法术，它们都靠同一个事件扣魔力、全部正常工作 ✓。
     *
     * <p>⚠️ 它**有画面**（不是隐形 ✗）：客户端给它是<b>真的渲染器</b>
     * （{@code client/TNNightGripRenderer}，用引擎的模型通道画同一只手 ✓，且**掌心一直朝着被抓的人** ✓）——
     * 作者本次明确要求「别游戏里做的啥都看不见，特效要做出来」✓。
     * 数字照旧不能省 ✗：实体类型没有渲染器 = 一生成就 {@code entityrenderer is null} 卡退
     * （{@code OrbEntityRendererCoverageTest} 会在构建期拦住 ✓）。
     *
     * <p>尺寸给 <b>1 × 1</b>：它的包围盒不定义"手多大"（手由渲染器按档位缩放 ✓），
     * 但**视锥剔除**要按手的大小放大 ⇒ 由实体的
     * {@code getBoundingBoxForCulling} 负责 ✓（t5 的手有 32 格，不这么做会"中心出屏就整只手消失" ✗）。
     * {@code updateInterval(1)}：它每 tick 都贴在被抓的目标身上，2 tick 同步一次会一顿一顿 ✗
     * （环绕雷球与黑雾都因为同一个原因设成 1 ✓）。
     */
    public static final RegistryObject<EntityType<TNNightGripEntity>> NIGHT_GRIP =
            net.minecraftforge.fml.ModList.get().isLoaded("spell_engine")
            ? ENTITY_TYPES.register("night_grip", () -> EntityType.Builder
                    .of(TNNightGripEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("tnc:night_grip")) : null;

    /**
     * ★ <b>风灵</b>（风系第二条链「风球 / 风灵」的召唤物，2026-10-10）✓
     *
     * <p>作者原话：「风灵链怎么五个全是放一个围绕着玩家的小风球啊，**风灵呢**，
     * 我觉得你可以抄一下小精灵的模型」✗ —— 这一整条链以前是**纯粒子**
     * （{@code TNWindMechanics.tickOrbs} 每 tick 画 {@code CLOUD} 云），玩家看不见"风灵" ✗。
     * 现在每一只都是实体（{@link TNWindSpiritEntity}，模型由
     * {@code tools/gen_wind_sprite_model.py} 程序化生成 ✓）。
     *
     * <p>⚠️ 和 {@link #NIGHT_GRIP} 不同，它**不依赖 spell_engine** ✗（渲染走 GeckoLib，
     * 和暗系召唤物同一套 ✓）⇒ 这里<b>不需要</b> {@code ModList.isLoaded} 的判空守卫 ✓。
     *
     * <p>数字照旧不能省 ✗：实体类型没有渲染器 = 一生成就 {@code entityrenderer is null} 卡退
     * （{@code OrbEntityRendererCoverageTest} 会在构建期拦住 ✓）；
     * 渲染器注册在 {@code client/TNFogClientRegistration} ✓。
     * {@code updateInterval(1)}：它每 tick 都在绕圈，2 tick 同步一次会一顿一顿 ✗
     * （环绕雷球 / 黑雾 / 黑夜之手都是同一个原因设成 1 ✓）。
     */
    public static final RegistryObject<EntityType<TNWindSpiritEntity>> WIND_SPIRIT =
            ENTITY_TYPES.register("wind_spirit", () -> EntityType.Builder
                    .of(TNWindSpiritEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("tnc:wind_spirit"));

    /**
     * ★ <b>龙卷风</b>（风系第 3 条链「范围风」t3+ 的召唤物，2026-10-10）✓
     *
     * <p>作者原话：「t3 开始释放风刃会<b>召唤出一个一直在旋转的龙卷风</b>，
     * 然后<b>持续向外发射风刃</b>」✓ —— 它**留在原地**（不是投射物 ✗），
     * 自己转、自己吐 {@link TNWindBladeEntity} ✓。
     *
     * <p>★ 2026-11-09 起<b>视觉主体不再是模型</b>✗：作者要"闪电那种线螺旋缠绕成龙卷风，
     * 有明确的锐角"⇒ 现在由 {@code client.WindTornadoLines} 直接画一束螺旋折线
     * （几何在 {@link TornadoLineShape}）✓。模型 {@code tnc:projectile/wind_tornado}
     * 仍保留给苍岚军神的 {@code CanglanTempestRenderer} 用 ✓。
     *
     * <p>尺寸给大一点（2×3 格）✓：模型本体约 1.9 格宽、1.9 格高，
     * 但视锥剔除盒要**包得住放大后的样子** ✗（t5 会放大到 1.6 倍 ⇒ 3 格宽）。
     */
    public static final RegistryObject<EntityType<TNTornadoEntity>> WIND_TORNADO =
            ENTITY_TYPES.register("wind_tornado", () -> EntityType.Builder
                    .of(TNTornadoEntity::new, MobCategory.MISC)
                    .sized(2.0F, 3.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("tnc:wind_tornado"));

    /**
     * ★ <b>飞出去的风刃</b>（龙卷风吐出来的那一片，2026-10-10）✓
     *
     * <p>为什么要有自己的投射物实体：龙卷风是**持续**吐刃的（每 14 tick 一轮），
     * 而引擎的投射物必须挂在"某一次施法"上 ✗ —— 这里没有那一次施法可用 ✗。
     * 本仓火系/水系都已有自己的投射物先例 ✓，同一个做法 ✓。
     */
    public static final RegistryObject<EntityType<TNWindBladeEntity>> WIND_BLADE =
            ENTITY_TYPES.register("wind_blade", () -> EntityType.Builder
                    .of(TNWindBladeEntity::new, MobCategory.MISC)
                    .sized(1.2F, 1.2F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build("tnc:wind_blade"));

    private TNOrbEntities() {
    }

    /** 挂到 mod 事件总线上（由 {@code TNMod} 构造函数调用，必须在注册事件之前 ✓）。 */
    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
    }
}

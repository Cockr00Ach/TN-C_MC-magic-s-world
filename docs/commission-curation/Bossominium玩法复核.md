# Bossominium 玩法复核

对照 [新增远征委托](新增远征委托.csv) 的 23 对、46 个原题名。只读复核正式实例 `<实例目录>/mods/bossominium-18.6.jar`。SHA256 为 `e5ee23a7c548809ae3d6997ec9f76f8c654165d8b002a8c762584f42118f5e96`。

**39 条可合并到候选文案，7 条暂不发布。** 合并范围只含文字和证据，游戏内尚未验证。下界村民和狼的两组含不可逆损失，只建议作为可跳过的支线。各条保留原进度，个人进度不能承诺全队共享。迎战行列完整的战果用途，唤醒行不以战利品为条件。

## 四处发布风险

|原题与范围|证据和处理|最短隔离验证，未执行|
|---|---|---|
|档案里缺失的一页，两条|主手检测的是 `bossominium:corrupted_core`，换到的是 `bossominium:archived_eye`。查遍本包配方没有产出存档之眼的配方。`data_eye_rec` 产物为 `bossominium:data_eye`，且原料依赖本战战果。|禁止把跳虚空写进玩家指引。只在隔离测试环境预置存档之眼，于有护栏的平台验证召唤与位置，观察本体生成后 100 刻的 UUID、血量和进度。换眼代码另做模拟测试。|
|金苹果沉入红砂，两条|`BadlandsCoreOnBlockRightClickedProcedure` 在偏移 54–75 以 BIOME 注册表构造标签 `#minecraft:mineshaft_mesa`。1.20.1 原版实际是 `#minecraft:has_structure/mineshaft_mesa`。实例 329 个顶层 JAR 未见前者的标签 JSON。结构同名无法满足群系标签。|测试服在恶地查询脚下是否属于前者。若否直接停止，若是才用普通金苹果点核心并核对召唤进度。|
|掌心未熄的魂火，两条|`SoulChargeProjectileEntity.<clinit>` 用 CAVE_AIR 构造 PROJECTILE_ITEM。`SoulChargeItem.releaseUsing` 比较物品，生存下若匹配到标准 EMPTY 实例，偏移 124 跳至 271 返回，跳过 268 的召唤过程。正常背包可达性未证实。|无创造能力的生存角色留空格，仅携合成品，蓄力释放一次，同时看实体与原进度。创造模式绕过检查，不能验收。|
|背包里的亡灵呼唤，仅迎战|`MorsemancerEntityDiesProcedure` 内有 mortis 授予逻辑，但全 JAR 类引用只命中自身，未见订阅入口。本体有护符掉落代码，未找到调用该死亡过程的路径。|未得进度者以魔法核心召唤后亲自终结，分别查 `de_mortuis_educ`、`mortis` 和掉落。只有召唤进度时保留前篇。|

### 存档之眼的两个独立风险

1. `ArchivedEyeGetProcedure.onPlayerTick` 在 END 阶段查主手和玩家当前位置的 `Blocks.VOID_AIR`，普通空气、洞穴空气均不匹配。偏移 41–139 先替换主手。已处主世界会在 227 返回。其他维度在 268–293 沿用原 X、Y、Z 传到主世界，未见地面或安全高度搜索。后段的短时抗性不能证明可避免虚空死亡。
2. `FallarotaSummoningProcedure` 在右击哭泣黑曜石后扣眼，生成召唤体，授予 data_miner，原方块改为黑曜石。没有末地限定。召唤体和本体的 `m_6075_` 均调用 `FallarotaSummonOnEntityTickUpdateProcedure`。该过程初始化 90 刻、每刻减一，归零时移除自身并生成 FALLAROTA_BOSS。存在本体反复换新、生命重置的风险。另一个同名近似的 `FallarotaOnEntityTickUpdateProcedure` 未见本体调用。只有真实死亡路径才有 file_not_found 的代码证据。

## 阅读与检索

JAR 未提供独立 worldgen 结构或群系。下列地点逐一核对本地 1.20.1 client.jar 的 worldgen 文件。按 Tab 选指南针类别，以完整注册 ID 搜索。名称使用现表向导名，运行时能否列出和当前种子有无结果待测。村庄、府邸、宝藏是采料点，其他地点多为建议战场。仅在明写维度限制时按该限制判断。

进度列对应 `data/bossominium/advancements/<路径>.json`，全部使用 minecraft:impossible，由程序授予。表中类名可在 JAR 内按文件名检索。23 种实体 ID 取自 BossominiumModEntities。未见独立实体战利品表，材料按实体类与死亡过程读取，配方按 `data/bossominium/recipes` 的输入反查实际产物，省略共同域 bossominium。未把持有物品等同亲手击杀。实例 KubeJS 脚本未检出 bossominium 或 mineshaft_mesa 字面引用，动态改写仍待服内核实。


### 01　树苗发怒那天

目标为 `bossominium:forest_guardian_boss`。
原配方线索为 guardian_sapling_rec 用 4×emerald_block 4×emerald saplings。blast_meal 用 minecraft:bone_meal。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|树苗发怒那天·唤醒|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|高炉烧骨粉取得木炭骨粉。种下守卫树苗后主手右击，立刻退到爆炸范围外。| `bossominium:floral_destroyer` · GuardianSaplingPlantRightClickedProcedure、GuardianSaplingBlock、blast_meal、ForestGuardianHeadEntityDiesProcedure。GuardianSaplingBlock|
|Bossominium|树苗发怒那天·迎战|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|先看本体的死亡进度。另有头部死亡过程写同一进度，未查到头部独立调用，删去必须斩首的暗示。| `bossominium:forest_fire` · ForestGuardianBossEntityDiesProcedure、ForestGuardianHeadEntityDiesProcedure、ForestGuardianBossEntity|

**迎战战果**　`bossominium:forest_core` 可用于 flame_eye_rec → flame_eye、forest_mace_rec → forest_mace、tree_tea_rec → tree_tea。掉率未测。

### 02　牧师柜台下的石棺

目标为 `bossominium:crypt_mummy_boss`。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|牧师柜台下的石棺·唤醒|可合并|主世界 · 结构 · 平原村庄 `minecraft:village_plains`|将牧师升至第 3 级，交易池报价为 17 颗绿宝石换一具石棺，最多交易 3 次。若有这笔交易，带到村外放下，亲手破坏。| `bossominium:i_want_my_mummy` · MysteriousSarcoughagusBlockDestroyedByPlayerProcedure、BossominiumModTrades.registerTrades、MysteriousSarcoughagusBlock。MysteriousSarcoughagusBlock|
|Bossominium|牧师柜台下的石棺·迎战|可合并|主世界 · 结构 · 平原村庄 `minecraft:village_plains`|木乃伊从破口出现，站在村外接战。金匕首另见装备引用，制作路线认金碎片。| `bossominium:dead_once_again` · CryptMummyEntityDiesProcedure、CryptMummyBossEntity|

**迎战战果**　`bossominium:golden_shard` 可用于 desertnecklacerec → desert_necklace_chestplate、golden_dagger_rec → golden_dagger、sand_staff_rec → sand_staff。掉率未测。

### 03　石心在雨中跳动

目标为 `bossominium:ruin_boss`。
原配方线索为 runic_heart_rec 用 4×vine 4×stone_bricks heart_of_the_forest。runic_key_rec 用 emerald 3×mossy_stone_bricks experience_bottle 2×vine。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|石心在雨中跳动·唤醒|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|先合成森林之心做符文之心。等世界下雨，主手持符文钥匙右击已放置的心，马上后退。| `bossominium:the_all_knowing` · RuinSummonProcedure、RunicHeartBlock、LevelData.isRaining、heart_of_the_forest_rec。RunicHeartBlock|
|Bossominium|石心在雨中跳动·迎战|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|有爆炸和闪电，先清空场地。石板由死亡过程生成，别只查实体掉落方法。| `bossominium:heart_of_stone` · RuinEntityDiesProcedure、RuinBossEntity|

**迎战战果**　`bossominium:mossy_stone_tablet` 可用于 ruintotem_rec → ruin_totem、stone_shielderrec → stone_shielder、stone_shocker_rec → stone_shocker。掉率未测。

### 04　让白骨翻开那本书

目标为 `bossominium:skelenado_boss`。
原配方线索为 skelonomicon_rec 用 5×bone_block diamond 3×obsidian。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|让白骨翻开那本书·唤醒|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|地面放书，让普通骷髅踩上去。夜晚只方便找怪，触发不检查时刻。布置者贴近书，其他人退开，程序按距离取第一位玩家。| `bossominium:skelenados` · SkelonomiconEntityWalksOnTheBlockProcedure、SkelonomiconBlock、Stream.sorted/findFirst。SkelonomiconBlock|
|Bossominium|让白骨翻开那本书·迎战|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|原骷髅会被移除，防的是新出现的旋风。死亡事件还会处理周围骷髅。| `bossominium:skele_slayer` · SkelenadoDeathProcedure、SkelenadoBossEntity|

**迎战战果**　`bossominium:bone_heart` 可用于 bone_air_rune_rec → bone_air_rune、bone_pick_rec → bone_pick、skelenado_chestplate_rec → skelenado_chest_chestplate。掉率未测。

### 05　金苹果沉入红砂

目标为 `bossominium:badlands_colossal_boss`。
原配方线索为 core_badlands_recipe 用 3×red_sandstone_slab 2×stick diamond 3×red_sandstone。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|金苹果沉入红砂·唤醒|暂不发布|主世界 · 群系·起点 · 恶地 `minecraft:badlands`|普通金苹果右击恶地核心还要通过群系标签检查。现有标签路径不匹配，暂不派玩家去恶地消耗材料。| `bossominium:rise_once_more` · BadlandsCoreOnBlockRightClickedProcedure、Registries.BIOME、TagKey、Holder.is。BadlandsCoreBlock|
|Bossominium|金苹果沉入红砂·迎战|暂不发布|主世界 · 群系·起点 · 恶地 `minecraft:badlands`|召唤条件受阻。巨像死亡监听存在，不能据此承诺自然可打。| `bossominium:the_bigger_they_are` · BadlandsDeathProcedure、BadlandsColossalBossEntity|

**迎战战果**　`bossominium:soul_of_the_badlands` 可用于 dagger_of_en_rec → dagger_of_en、sword_of_rav_rec → sword_of_rav。掉率未测。

### 06　围住灵魂的绿宝石

目标为 `bossominium:vengeful_trader_boss`。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|围住灵魂的绿宝石·唤醒|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|中央灵魂沙，东南西北同层各一块绿宝石块，四角留空。最后把灵魂火把插在中央。祭品会改变，别拿仓库地板试。| `bossominium:take_your_revenge` · SummonTraderProcedure、BlockEvent.EntityPlaceEvent、SummoningCircleOnEntityTickUpdateProcedure。事件入口见过程类|
|Bossominium|围住灵魂的绿宝石·迎战|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|先出现召唤圈，约 60 刻后才出现商人。清理僵尸只作自保，认商人本体死亡。| `bossominium:who_you_gonna_call` · VemgfulDeathTraderProcedure、VengefulTraderBossEntity|

**迎战战果**　`bossominium:village_ectoplasm` 可用于 dead_lanternrec → dead_lantern、ghost_tart_rec → ghost_tart、waped_wand_rec → warped_wand。掉率未测。

### 07　掌心未熄的魂火

目标为 `bossominium:soul_reaper_boss`。
原配方线索为 soul_charge_rec 用 3×soul_torch 2×soul_sand 2×fire_charge 2×soul_soil。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|掌心未熄的魂火·唤醒|暂不发布|主世界 · 群系·起点 · 平原 `minecraft:plains`|生存模式释放时先过弹药检查。弹药指向洞穴空气，常规背包没有可靠的有效弹药。暂停公布蓄力攻略。| `bossominium:the_monster_of_1000_souls` · SoulChargeRangedItemUsedProcedure、SoulChargeItem.releaseUsing、SoulChargeProjectileEntity.PROJECTILE_ITEM。SoulChargeItem|
|Bossominium|掌心未熄的魂火·迎战|暂不发布|主世界 · 群系·起点 · 平原 `minecraft:plains`|释放成功才会产生收割者，死亡事件可查。不要以创造模式成功推断生存可达。| `bossominium:restless_soul` · SoulReaperDeathProcedure、SoulReaperBossEntity|

**迎战战果**　`bossominium:soul_eye` 可用于 soul_cannon_rec → soul_cannon、soul_fire_apple_rec → soul_fire_apple、soul_trapper_rec → soul_trapper。掉率未测。

### 08　下界的第二颗心

目标为 `bossominium:netherrack_heart_boss`。
原配方线索为 blood_powder_rec 用 4×netherrack 4×redstone gunpowder。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|下界的第二颗心·唤醒|可合并·自愿|下界 · 群系·起点 · 下界荒地 `minecraft:nether_wastes`|只在下界用主手血粉右击村民。删去潜行硬条件。代码会对村民造成 100 点伤害，须写明损失，限自愿支线。| `bossominium:heart_struck` · HeartSummonProcedure、PlayerInteractEvent.RightClickEntity、Level.NETHER。事件入口见过程类|
|Bossominium|下界的第二颗心·迎战|可合并·自愿|下界 · 群系·起点 · 下界荒地 `minecraft:nether_wastes`|在远离居民和传送门的平地迎战岩心。勿把村民死亡当作首领击杀。| `bossominium:heart_attack` · NetherrackHeartEntityDiesProcedure、NetherrackHeartBossEntity|

**迎战战果**　`bossominium:netherrack_vein` 可用于 blood_bite_rec → blood_bite、bloodcannon_rec → blood_cannon、nether_igniter_rec → nether_igniter。掉率未测。

### 09　龙息散尽之后

目标为 `bossominium:end_stone_sentinel_boss`。
原配方线索为 end_mantle_rec 用 4×end_stone_bricks dragon_essence ender_eye 3×obsidian。gem_get 用 bossominium:dragon_essence。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|龙息散尽之后·唤醒|可合并|末地 · 群系·起点 · 末地 `minecraft:the_end`|末影龙死亡有精华掉落过程。留一份造 End Mantle，另一份用熔炉烧成末影宝石，再右击已放置的底座。| `bossominium:the_ender_protector` · EndMantleOnBlockRightClickedProcedure、DragonEssenseGetProcedure、gem_get、EndMantleBlock。EndMantleBlock|
|Bossominium|龙息散尽之后·迎战|可合并|末地 · 群系·起点 · 末地 `minecraft:the_end`|哨卫生成点在上方，抬头确认，留好回岛通道。末地是采料起点，未见必须在末地点击的条件。| `bossominium:broken_once_again` · EndStoneSentinelEntityDiesProcedure、EndStoneSentinelBossEntity|

**迎战战果**　`bossominium:all_seeing_crystal` 可用于 end_crystal_sword_rec → ender_crystal_sword、enderporter_rec → enderporter、void_pearl_rec → void_pearl。掉率未测。

### 10　狼颈上的护符

目标为 `bossominium:hell_hound_boss`。
原配方线索为 talisman_rec 用 4×nether_brick 4×ghast_tear blaze_powder。charred_steak_rec 用 minecraft:cooked_beef。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|狼颈上的护符·唤醒|可合并·自愿|主世界 · 群系·起点 · 针叶林 `minecraft:taiga`|找野狼，先拿下界护符对狼右击，再用熔炉烧熟牛排所得的焦牛排右击同一只。检查的是狼身上的下界精华效果，未要求潜行。| `bossominium:howl_of_fire` · HellHoundSummonProcedure、HellHoundMakeProcedure、charred_steak_rec。事件入口见过程类|
|Bossominium|狼颈上的护符·迎战|可合并·自愿|主世界 · 群系·起点 · 针叶林 `minecraft:taiga`|原狼会被移除，避开驯养动物。击败猎犬后才核毛皮。| `bossominium:canine_cracker` · HellHoundEntityDiesProcedure、HellHoundBossEntity|

**迎战战果**　`bossominium:hells_fur` 可用于 hell_bomb_rec → charge_bomb、hell_chargererecc → hell_charger、hells_featherrec → hells_feather。掉率未测。

### 11　恼鬼留下的翅膀

目标为 `bossominium:cultisager_boss`。
原配方线索为 crorintion_rec 用 quartz_block 2×vex_wing 2×nether_bricks。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|恼鬼留下的翅膀·唤醒|可合并|主世界 · 结构 · 林地府邸 `minecraft:mansion`|林地府邸寻找唤魔者，收集两枚恼鬼翅膀合成 Crorintion。离开木建筑，到空旷石地右击方块。| `bossominium:cult_of_the_emerald_eye` · TheCrorintionRightclickedOnBlockProcedure、VexWingGetProcedure、TheCrorintionItem。TheCrorintionItem|
|Bossominium|恼鬼留下的翅膀·迎战|可合并|主世界 · 结构 · 林地府邸 `minecraft:mansion`|触发会放火。先清原有恼鬼，再打 Cultisager，恼鬼本身不结算。| `bossominium:ritual_complete` · CultisagerEntityDiesProcedure、CultisagerBossEntity|

**迎战战果**　`bossominium:ritual_prism` 可用于 fanged_bracelet_rec → fanged_bracelet、fanged_dagger_rec → fanged_dagger、vex_smasher_rec → vex_smasher。掉率未测。

### 12　两分钟的金色倒计时

目标为 `bossominium:golden_ring_boss`。
原配方线索为 enchanted_golden_apple_core_get 用 minecraft:enchanted_golden_apple。ring_of_judgement_rec 用 4×crying_obsidian 4×gold_block enchanted_golden_apple_core。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|两分钟的金色倒计时·唤醒|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|熔炉烧附魔金苹果取核做戒指。放背包后亲自击杀生物，戒指会被扣除。诅咒 2400 刻，剩 1 刻才召唤，期间不要清效果。| `bossominium:be_not_afraid` · GoldenRingSummonProcedure、CurseOfTheRingGetProcedure、PlayerTickEvent。事件入口见过程类|
|Bossominium|两分钟的金色倒计时·迎战|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|计时结束前离开人群，留空中视野。金环本体死亡另记进度。| `bossominium:put_a_ring_on_it` · GoldenRingEntityDiesProcedure、GoldenRingBossEntity|

**迎战战果**　`bossominium:the_golden_eye` 可用于 angelic_golden_sword_rec → angelic_golden_sword、golden_charm_rec → golden_charm、golden_eye_totem_rec → golden_eye_totem。掉率未测。

### 13　给废铁送电

目标为 `bossominium:ancient_remnant_boss`。
原配方线索为 ancient_core_rec 用 4×gilded_redstone_block 4×ancient_debris gold_block。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|给废铁送电·唤醒|可合并|下界 · 群系·起点 · 下界荒地 `minecraft:nether_wastes`|把远古核心带到下界才接红石电源。预留防爆间距，机关按距离找玩家，队友别抢站近处。| `bossominium:the_tank_of_scrap` · AncientCoreRedstoneOnProcedure、AncientCoreBlock、Level.NETHER、Stream.sorted/findFirst。AncientCoreBlock|
|Bossominium|给废铁送电·迎战|可合并|下界 · 群系·起点 · 下界荒地 `minecraft:nether_wastes`|防爆掩体放在侧边，等爆炸后确认机械本体。核心消失不能代替击败。| `bossominium:system_reboot` · AncientRemnentEntityDiesProcedure、AncientRemnantBossEntity|

**迎战战果**　`bossominium:ancient_scrap` 可用于 ancient_helm_refc → ancient_helm_helmet、ancient_mallet_rec → ancient_mallet、scrap_freezer_rec → scrap_freezer。掉率未测。

### 14　第三口苹果

目标为 `bossominium:huntress_boss`。
原配方线索为 heart_of_the_forest_rec 用 6×mossy_stone_bricks 2×mossy_cobblestone diamond。trinity_apple_rec 用 4×heart_of_the_forest 2×leaves 2×saplings apple。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|第三口苹果·唤醒|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|用森林之心制三位一体苹果。在头顶见天的空地吃完一枚。标题里的三不是食用次数。| `bossominium:the_forbidden_fruit` · TrinityApplePlayerFinishesUsingItemProcedure、TrinityAppleItem、canSeeSkyFromBelowWater。TrinityAppleItem|
|Bossominium|第三口苹果·迎战|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|女猎手从上方出现，先在露天触发，再借树干遮挡。| `bossominium:the_hunter_becomes_the_hunted` · HuntressEntityDiesProcedure、HuntressBossEntity|

**迎战战果**　`bossominium:flower_of_genesis` 可用于 artisan_hay_rec → artisan_hay、genesis_bow_rec → genesis_bow、rose_staff_rec → rose_staff。掉率未测。

### 15　档案里缺失的一页

目标为 `bossominium:fallarota_boss`。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|档案里缺失的一页·唤醒|暂不发布|末地 · 群系·起点 · 末地高地 `minecraft:end_highlands`|不引导坠落。已有存档之眼也只供隔离验证，主手右击哭泣黑曜石。末地高地仅为旧稿集合点。| `bossominium:data_miner` · FallarotaSummoningProcedure、ArchivedEyeGetProcedure、FallarotaSummonOnEntityTickUpdateProcedure。事件入口见过程类|
|Bossominium|档案里缺失的一页·迎战|暂不发布|末地 · 群系·起点 · 末地高地 `minecraft:end_highlands`|先出现召唤体，之后的本体也会跑替换计时。不要把消失当死亡，不以战利品倒推可完成。| `bossominium:file_not_found` · FallarotaEntityDiesProcedure、FallarotaBossEntity|

**迎战战果**　`bossominium:corrupted_texture` 可用于 corrupted_launcher_rec → corrupted_launcher、data_eye_rec → data_eye、malware_mace_rec → malware_mace。掉率未测。

### 16　炮塔上线前的最后一秒

目标为 `bossominium:redstone_turret_boss`。
原配方线索为 metallic_redstone_block_rec 用 redstone_block iron_block。redstone_chip_rec 用 4×iron_ingot 2×iron_nugget redstone。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|炮塔上线前的最后一秒·唤醒|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|金属红石块接电，确认已切到激活方块后，主手红石芯片右击。普通红石块无效。| `bossominium:turret_online` · RedstoneTurretSummonProcedure、MetallicRedstoneBlockRedstoneOnProcedure、METALLIC_REDSTONE_BLOCK_ON。事件入口见过程类|
|Bossominium|炮塔上线前的最后一秒·迎战|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|在墙角留射击孔。掉在地面的红石不能证明炮塔倒下，认死亡进度。| `bossominium:signal_not_reached` · RedstoneTurretEntityDiesProcedure、RedstoneTurretBossEntity|

**迎战战果**　`bossominium:redstone_hard_drive` 可用于 redstone_extractor_rec → redstone_extractor、redstone_spring_rec → redstone_spring、turret_sword_rec → turret_sword。掉率未测。

### 17　插在沙里的剑柄

目标为 `bossominium:strayed_warrior_boss`。
原配方线索为 ancient_hilt_rec 用 2×crying_obsidian 2×obsidian soul_lantern stick。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|插在沙里的剑柄·唤醒|可合并|下界 · 群系·起点 · 灵魂沙峡谷 `minecraft:soul_sand_valley`|古代剑柄右击灵魂沙取得遗剑。另备普通骷髅头，放在地面再用遗剑右击。墙上头颅与凋灵骷髅头均不匹配。| `bossominium:undying_fight` · StrayedWarriorSummonProcedure、AncientHiltRightclickedOnBlockProcedure、Blocks.SKELETON_SKULL。事件入口见过程类|
|Bossominium|插在沙里的剑柄·迎战|可合并|下界 · 群系·起点 · 灵魂沙峡谷 `minecraft:soul_sand_valley`|离开减速地面迎战。灵魂沙峡谷供采料，成品剑不是最初的剑柄。| `bossominium:death_to_the_fallen` · StrayedWarriorEntityDiesProcedure、StrayedWarriorBossEntity|

**迎战战果**　`bossominium:possesed_metal` 可用于 helm_of_sight_rec → helm_of_sight、possesed_sword_rec → possesed_sword、strayed_ring_rec → strayed_ring。掉率未测。

### 18　喂饱一朵菌

目标为 `bossominium:fungal_brute_boss`。
原配方线索为 fungal_feeder_rec 用 3×red_mushroom_block diamond mushroom_stem。mushroom_essence_rec 用 4×iron_ingot 4×mushroom_stem red_mushroom。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|喂饱一朵菌·唤醒|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|放置菌类喂食器，主手持蘑菇精华右击，留出退路。普通蘑菇不能代替喂食器。| `bossominium:brute_of_the_spores` · FungalFeederPlantRightClickedProcedure、FungalFeederBlock。FungalFeederBlock|
|Bossominium|喂饱一朵菌·迎战|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|等蛮兵出现再接战。保留腐菇作武器或炖菜原料。| `bossominium:spore_stomper` · FungalBruteEntityDiesProcedure、FungalBruteBossEntity|

**迎战战果**　`bossominium:decayed_mushroom` 可用于 spore_core_rec → spore_core、spore_sword_rec → spore_sword、supreme_mushroom_stew_rec → supreme_mushroom_stew。掉率未测。

### 19　洗去末影的颜色

目标为 `bossominium:purerman_boss`。
原配方线索为 abyssal_cleanser_rec 用 5×ores/quartz obsidian lapis_block。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|洗去末影的颜色·唤醒|可合并|末地 · 群系·起点 · 末地高地 `minecraft:end_highlands`|对末影人使用深渊净化器。净化进度先到，效果初始 60 刻，剩 17 刻时触发转化。不要追杀转化前的目标。| `bossominium:hollow_but_pure` · AbyssalCleanserUseProcedure、PurermanTransformProcedure.onEntityTick。事件入口见过程类|
|Bossominium|洗去末影的颜色·迎战|可合并|末地 · 群系·起点 · 末地高地 `minecraft:end_highlands`|在大平台上等 Purerman 现身，击败新本体。末地仅为找末影人的建议地点。| `bossominium:pure_form` · PurermanEntityDiesProcedure、PurermanBossEntity|

**迎战战果**　`bossominium:pure_pearl` 可用于 pure_pickaxe_rec → pure_pickaxe、pure_staff_rec → pure_staff、pure_tart_rec → pure_tart。掉率未测。

### 20　雷雨里的王冠

目标为 `bossominium:drowned_king_boss`。
原配方线索为 heart_of_the_king_rec 用 5×gold_ingot 3×nautilus_shell heart_of_the_sea。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|雷雨里的王冠·唤醒|可合并|主世界 · 结构 · 埋藏宝藏 / 埋藏的宝藏 `minecraft:buried_treasure`|在埋藏宝藏找海洋之心做王者之心，转往开阔地等雷暴，右击方块。普通雨天不满足。| `bossominium:submerged_monarch` · HeartOfTheKingRightclickedOnBlockProcedure、HeartOfTheKingItem、LevelData.isThundering。HeartOfTheKingItem|
|Bossominium|雷雨里的王冠·迎战|可合并|主世界 · 结构 · 埋藏宝藏 / 埋藏的宝藏 `minecraft:buried_treasure`|有闪电，远离易燃物，确认溺尸王本体。宝箱只供采料。| `bossominium:down_with_the_king` · DrownedKingEntityDiesProcedure、DrownedKingBossEntity|

**迎战战果**　`bossominium:rusted_trident` 可用于 drowned_charm_rec → drowned_charm、frosted_charm_rec → frosted_charm、submerged_axe_rec → submerged_axe。掉率未测。

### 21　旧盔冒出新芽

目标为 `bossominium:moss_mech_boss`。
原配方线索为 forgotten_helm_rec 用 8×blackstone iron_helmet。seed_of_the_vine_rec 用 4×vine wheat_seeds emerald。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|旧盔冒出新芽·唤醒|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|把遗忘头盔作为方块放下，手持藤种右击头盔。穿在身上不满足。| `bossominium:overgrown_hero` · SeedOfTheVineRightclickedOnBlockProcedure、SeedOfTheVineItem、FORGOTTEN_HELM。SeedOfTheVineItem|
|Bossominium|旧盔冒出新芽·迎战|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|先让开头盔原位，等机甲出现。收好苔眼用于后续合成。| `bossominium:fallen_moss` · MossMechEntityDiesProcedure、MossMechBossEntity|

**迎战战果**　`bossominium:mossy_eye` 可用于 moss_dagger_rec → moss_dagger、moss_herb_rec → moss_herb、overgrown_pickaxe_rec → overgrown_pickaxe。掉率未测。

### 22　末岛上的诱饵

目标为 `bossominium:chorus_beast_boss`。
原配方线索为 chorus_lure_rec 用 4×iron_ingot 4×chorus_fruit chorus_flower。chorus_consumer_rec 用 4×iron_ingot 4×iron_block chorus_fruit。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|末岛上的诱饵·唤醒|可合并|末地 · 群系·起点 · 末地高地 `minecraft:end_highlands`|必须在末地放紫颂诱饵，用 Chorus Consumer 右击诱饵。挑岛心平地，避开外沿。| `bossominium:monster_of_harmony` · ChorusConsumerRightclickedOnBlockProcedure、ChorusConsumerItem、Level.END。ChorusConsumerItem|
|Bossominium|末岛上的诱饵·迎战|可合并|末地 · 群系·起点 · 末地高地 `minecraft:end_highlands`|听到爆炸声后先确认紫颂兽位置。只认本体击败，诱饵消失不结算。| `bossominium:silence_of_the_chorus` · ChorusBeastEntityDiesProcedure、ChorusBeastBossEntity|

**迎战战果**　`bossominium:chorus_core` 可用于 chorus_rapier_rec → chorus_rapier、ender_mirror_rec → ender_mirror、harmonic_fruit_rec → harmonic_fruit。掉率未测。

### 23　背包里的亡灵呼唤

目标为 `bossominium:morsemancer_boss`。
原配方线索为 magical_core_rec 用 4×obsidian 4×lapis_lazuli gold_ingot。


|模组|委托名|结论|维度、搜索类别与地点|纠错与建议操作|判定和证据|
|---|---|---|---|---|---|
|Bossominium|背包里的亡灵呼唤·唤醒|可合并|主世界 · 群系·起点 · 平原 `minecraft:plains`|带魔法核心亲手击败普通骷髅，会扣核心。夜间仅方便找骷髅，未见时间条件。| `bossominium:de_mortuis_educ` · MorsemancerSpawnProcedure、LivingDeathEvent、MorsemancerBossEntity。事件入口见过程类|
|Bossominium|背包里的亡灵呼唤·迎战|暂不发布|主世界 · 群系·起点 · 平原 `minecraft:plains`|本体可掉护符，但未查到死亡过程调用方。只保留遭遇记录，不能按原进度发布迎战。| `bossominium:mortis` · MorsemancerEntityDiesProcedure、MorsemancerBossEntity|

**迎战战果**　`bossominium:dead_charm` 可用于 morse_bomb_rec → morse_bomb、morse_sword_rec → morse_sword、undead_eye_rec → undead_eye。掉率未测。

# Saphyra 玩法复核

[新增远征委托](新增远征委托.csv) 中 16 个原题名逐一对照。**14 条可合并文案，2 条暂缓**。其中 6 道有实物的雾锁需要另做开锁事件，文档未改游戏判定。未进存档，模板内位置、对话代码与实际跑通分开看。

正式实例文件为 `<实例目录>/mods/mokels_bossfight_saphyra-2.0.2-forge-1.20.1.jar`，SHA256 为 `26d41635c8d250545d1dad88a92df3121ba53529453659f8eb8668a39d1aaf23`。下文物品、实体、方块的短名统一补前缀 `mokels_bossfight_saphyra:`。证据中的过程名省略 Procedure 后缀。

## 先后顺序和容易卡住的地方

1. 钟塔先换破印。等 Linara 完成出场对白，收下邀请函与 Worship 钥匙。PlayerJoinedWorld 读写 WorldVariables.playerjoinedworld，加一后等于 1 才发红日印。没有逐角色补发证据。多人服务器先确认队伍中谁持印，不能向每名新玩家保证一枚。
2. 三塔先开低处 Worship，交邀请函给 Saphyra。她进入第二阶段后，WellItSeemeth2 会给第一把 Hatred 钥匙。教堂分两路，底层雕像修印，上层寻书和首领钥匙。打倒守门人收记忆和另一把 Hatred 钥匙。Steps 与 Knife 的钥匙分处中层木桶和底层箱子，按实际可达路径折返。不要将钥匙编号当必经顺序。
3. 回三塔，有两件事可分开做。高层的第二座机关吃二阶段印，Linara 给 Lovers，回教堂找狂眼。主塔 Saphyra 第二阶段只看守门人记忆，不扣除。她转入第三阶段，SaphyraDialog03 生成 Chain 钥匙。不要提前把记忆交给玛琳。
4. 玛琳先收书 `the_first_god`，再收 `nameless_gatekeeper_remembrance`。同一次交换服务于两条委托，先捡 Sinister Bag，再等她讲完天文台和决斗，捡起剑门钥匙。MarleneGiveMemory 在此分支查找附近的 SaphyraDialog3，符合时推进到第四阶段。扣物和延时发奖在后续代码中，不能拿发袋成功证明第三阶段已推进。不要中途离开或重复交记忆。
5. 三塔得到的 Sinister Bag 开碎血瓶。天文台击败女巫后出现蛾形第二阶段，后者死亡出 Bottomless Bag，开帽子和法杖。MarleneGiveMemory 的另一分支消耗 `saphyra_remembrance` 发无底袋，实际 JAR 未见该记忆的正常产出。不能拿无底袋与玛琳交换，也不能用这条替代路线做主线前置。

## 按原题名合并

全程主世界 `minecraft:overworld`，指南针切到结构。各结构的 worldgen/structure、structure_set 和 template_pool 已核，结构的群系选择均为 #is_overworld。JAR 语言文件仅有 en_us，中文地名为向导译名。钟塔的文件名 fractured_clocktower 少一个下划线，搜索用下表的结构 ID。

|模组|题名|建议|玩家正文|消耗与判定|证据|
|---|---|---|---|---|---|
|Saphyra|红日第一次破碎|候选|在主世界用指南针搜结构破碎钟塔（mokels_bossfight_saphyra:fractured_clock_tower）。带上红日印，登到钟塔上层。主手持印右击 1st Oddment，收好破印。别急着下塔，等 Linara 说完，捡起邀请函和 Worship 钥匙。|首次世界计数发印。消耗原印，产物先验背包。 原目标 `mokels_bossfight_saphyra:broken_sigil_of_the_red_sun`。|PlayerJoinedWorld、OddmentStage2OnBlockRightClicked、LinaraOnInitialEntitySpawn|
|Saphyra|雕像替你补好缺口|候选|在主世界用指南针搜结构誓约教堂（mokels_bossfight_saphyra:church_of_the_oath_pus）。在底层首领门附近找 Lyior 雕像。先空手右击唤醒它，见到标记提示后，再主手持第一枚破印右击，取回二阶段红日印。|保留现表教堂定位。先换雕像状态，再扣破印一枚。 原目标 `mokels_bossfight_saphyra:sigil_of_the_red_sun_stage_2`。|LyiorStatueOnBlockRightClicked、LyiorStatueAktivatedOnBlockRightClicked|
|Saphyra|第二次紫火|候选|在主世界用指南针搜结构三座圣塔（mokels_bossfight_saphyra:the_three_hallowed_towers）。登上高层，主手持二阶段红日印右击 2nd Oddment。收好第二枚破印，等 Linara 讲完宝库的事，捡起 Lovers 钥匙。|扣二阶段印。Linara 出场即启动对白，未见先查守门人击杀的条件。 原目标 `mokels_bossfight_saphyra:broken_sigil_of_the_red_sun_2`。|ActivateHallowedOddment、LinaraHallowedTowerEntity.m_6518_、LinaraTalkHallowedTower|
|Saphyra|无名者守着谁|候选|在主世界用指南针搜结构誓约教堂（mokels_bossfight_saphyra:church_of_the_oath_pus）。在上层箱中取 Sinister Gate Key，回到底层雕像旁的首领门。主手持钥匙右击开门，靠近大厅中央迎战无名守门人。胜后留下，捡起守门人记忆和 Hatred 钥匙。|扣 warrior_key。只认 nameless 本体。记忆要留给两次不同交互。 原目标 `mokels_bossfight_saphyra:nameless`。|BossDoor1Block、RightClickBossDoorKey、NamelessSpawnOnEntityTickUpdate、NamelessDeathTimeIsReached|
|Saphyra|玛琳要听的往事|候选|在主世界用指南针搜结构三座圣塔（mokels_bossfight_saphyra:the_three_hallowed_towers）。先从誓约教堂（mokels_bossfight_saphyra:church_of_the_oath_pus）取《人造神的故事》和守门人记忆。在主塔把邀请函交给 Saphyra，等她说完，再把记忆拿在主手给她看。捡起 Chain 钥匙，开雾锁去二层找人形玛琳。先递书，等她换好对话，再交记忆。留到她说完天文台的事，捡起 Sword Gate Key。|邀请函、书、记忆各扣一件。已交函则从展示记忆继续。记忆换袋和剑门钥匙属同一次交付。 原目标 `mokels_bossfight_saphyra:saphyra_key`。|SaphyraDialog1RightClickedOnEntity、SaphyraDialog2Memory、SaphyraDialog03、MarleneGiveBook、MarleneGiveMemory|
|Saphyra|白蛾穿过帷幕|候选|在主世界用指南针搜结构天文台（mokels_bossfight_saphyra:observatory）。把在三座圣塔（mokels_bossfight_saphyra:the_three_hallowed_towers）所得的 Sword Gate Key 用在天文台底层剑门。走向场心，女巫倒下时先别收剑，等白蛾现身再迎战。第二战结束后捡起无底袋，验过再开。|扣 saphyra_key。只查持袋，未实现两阶段击杀归属。 原目标 `mokels_bossfight_saphyra:bottomless_bag`。|RightClickSaphyraDoorKey、SaphyraSpawnOnEntityTickUpdate、WitchbossDeathTimeIsReached、MothbossDeathTimeIsReached|
|Saphyra|无底袋的两种去处|候选|在主世界用指南针搜结构天文台（mokels_bossfight_saphyra:observatory）。在场外腾出背包，先确认无底袋已经登记，再主手持袋对空右击。捡起女巫法杖和帽子。|扣一袋。删除拿无底袋找玛琳的说法。另一种取得袋子的记忆来源未证。 原目标 `mokels_bossfight_saphyra:witch_staff`。|RightclickBag、MarleneGiveMemory|
|Saphyra|留下记忆还是打开袋子|候选|在主世界用指南针搜结构三座圣塔（mokels_bossfight_saphyra:the_three_hallowed_towers）。在誓约教堂（mokels_bossfight_saphyra:church_of_the_oath_pus）取书和守门人记忆。先向 Saphyra 出示记忆，再到二层交书给玛琳。将记忆交给她一次，捡起 Sinister Bag。听完对话收好剑门钥匙，再到空地右击开袋，捡起碎血瓶。|与《玛琳要听的往事》共用一次交换，已拿袋就直接开。扣一袋，另出守门人剑、下界合金升级模板、下界合金锭。 原目标 `mokels_bossfight_saphyra:shattered_blood_vail`。|MarleneGiveMemory.lambda$execute$7、RightclickSinisterBag|
|Saphyra|等药水安静下来|暂缓|主世界结构参考点为破碎钟塔（mokels_bossfight_saphyra:fractured_clock_tower）。仅作配方核对。已有基础治疗瓶时，在工作台中央放瓶，上放下界之星，左放骷髅头，右放附魔之瓶，下放龙息。取出强化瓶。|钟塔仅作集合点。缺基础瓶稳定来源。强化瓶使用时三个瓶类记录 200 刻冷却，持有判定不检查冷却。 原目标 `mokels_bossfight_saphyra:flask_of_healinglvltwo`。|recipes/flaskofhealinglvl.json、RightclickFlaskOfHealinglvltwo|
|Saphyra|雾锁·Steps|候选·需事件|在主世界用指南针搜结构誓约教堂（mokels_bossfight_saphyra:church_of_the_oath_pus）。先查中层木桶，收好 Steps 钥匙，再回底层找台阶雾锁。主手持钥匙右击雾面，等通道打开。|key_1 → locked_fog_steps。木桶不是箱子。 原目标 `tnc:plan_fog_key_1`。|RightClickKeySteps|
|Saphyra|雾锁·Knife|候选·需事件|在主世界用指南针搜结构誓约教堂（mokels_bossfight_saphyra:church_of_the_oath_pus）。从底层箱子取 Knife 钥匙，登到上层，认准 Knife 雾面再主手右击。先清掉守在锁旁的敌人。|key_2 → locked_fog_knife。 原目标 `tnc:plan_fog_key_2`。|RightClickKeyKnife|
|Saphyra|雾锁·Lovers|候选·需事件|在主世界用指南针搜结构誓约教堂（mokels_bossfight_saphyra:church_of_the_oath_pus）。带上三座圣塔（mokels_bossfight_saphyra:the_three_hallowed_towers）第二座机关旁 Linara 留下的 Lovers 钥匙，到教堂上层开 Lovers 雾锁。找出 Manic Eye，愿意继续便带回三塔交给她。|key_3 → locked_fog_lovers。交眼另扣一枚，触发后续对话，不要求交眼结算。 原目标 `tnc:plan_fog_key_3`。|LinaraTalkHallowedTower、RightClickKeyLovers、LinaraGiveManicEye|
|Saphyra|雾锁·Hatred|候选·需事件|在主世界用指南针搜结构誓约教堂（mokels_bossfight_saphyra:church_of_the_oath_pus）。在三座圣塔（mokels_bossfight_saphyra:the_three_hallowed_towers）把邀请函交给 Saphyra，听完她托付的差事，拾取 Hatred 钥匙。回教堂找写作 Hatered 的雾锁，先开一处。守门人败后再捡另一把。|key_4 → locked_fog_hatered。两次来源，按一次成功开锁计。 原目标 `tnc:plan_fog_key_4`。|WellItSeemeth2、NamelessDeathTimeIsReached、RightClickKeyHatered|
|Saphyra|雾锁·Worship|候选·需事件|在主世界用指南针搜结构三座圣塔（mokels_bossfight_saphyra:the_three_hallowed_towers）。先在破碎钟塔（mokels_bossfight_saphyra:fractured_clock_tower）听完 Linara 的话，捡起 Worship 钥匙。到主塔低层，认准 Worship 雾锁再右击。把邀请函留给里面的 Saphyra。|hallowed_key_1 → locked_fog_worship。先验证低层一处，不承诺能开第二处。 原目标 `tnc:plan_fog_hallowed_key_1`。|LinaraOnInitialEntitySpawn、RightClickKeyWorship|
|Saphyra|雾锁·Chain|候选·需事件|在主世界用指南针搜结构三座圣塔（mokels_bossfight_saphyra:the_three_hallowed_towers）。把邀请函交给主塔的 Saphyra，随后主手举起从誓约教堂（mokels_bossfight_saphyra:church_of_the_oath_pus）带回的守门人记忆，右击给她看。等她提到二层的玛琳，捡起 Chain 钥匙，去中层开启 Chain 雾锁。|hallowed_key_2 → locked_fog_chain。此处只展示记忆。对白有两次生成钥匙物品的代码，勿要求交两把。 原目标 `tnc:plan_fog_hallowed_key_2`。|SaphyraDialog2Memory、SaphyraDialog03、RightClickKeyChain|
|Saphyra|雾锁·Shattered|暂缓|主世界结构参考点为三座圣塔（mokels_bossfight_saphyra:the_three_hallowed_towers）。仅作排查起点。当前未在三塔或其他已装模板找到 Shattered 雾锁，无可交付寻路文案。|hallowed_key_3 → locked_fog_shattered。无已证发放、配方、箱物和自然锁位，移出轮换。 原目标 `tnc:plan_fog_hallowed_key_3`。|LockedFogShatteredBlock、RightClickKeyShattered、四模板全查|

## 模板实物复核

以下是逐块解析 structures 目录 NBT 后的模板局部坐标，顺序为 X、Y、Z。旋转和放置高度会改变世界位置。雾锁列出同类所有方块，连成的多格屏障按一处计。模板中的容器为具体 Items，角色和生成点来自 entities。钟塔的 oddment_stage_2 在 en_us 里叫 1st Oddment，三塔的 oddment_hallowed_tower 才叫 2nd Oddment。

|结构 ID|模板文件与尺寸|实物|局部坐标|
|---|---|---|---|
|mokels_bossfight_saphyra:fractured_clock_tower|fractured_clocktower.nbt · 31×48×31|`oddment_stage_2`|(18, 33, 16)|
|mokels_bossfight_saphyra:the_three_hallowed_towers|the_three_hallowed_towers.nbt · 38×48×38|`locked_fog_worship`|(20, 2, 11)、(20, 2, 12)、(20, 3, 11)、(20, 3, 12)、(11, 24, 20)、(12, 24, 20)、(11, 25, 20)、(12, 25, 20)|
|mokels_bossfight_saphyra:the_three_hallowed_towers|the_three_hallowed_towers.nbt · 38×48×38|`locked_fog_chain`|(21, 16, 24)、(21, 16, 25)、(21, 17, 24)、(21, 17, 25)|
|mokels_bossfight_saphyra:the_three_hallowed_towers|the_three_hallowed_towers.nbt · 38×48×38|`oddment_hallowed_tower`|(11, 34, 34)|
|mokels_bossfight_saphyra:the_three_hallowed_towers|the_three_hallowed_towers.nbt · 38×48×38|`marlene_human_form`|(12, 11, 8)|
|mokels_bossfight_saphyra:the_three_hallowed_towers|the_three_hallowed_towers.nbt · 38×48×38|`saphyra_dialog_1`|(11, 3, 11)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`locked_fog_steps`|(15, 1, 37)、(15, 2, 37)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`locked_fog_hatered`|(42, 1, 23)、(42, 2, 23)、(9, 12, 16)、(10, 12, 16)、(9, 13, 16)、(10, 13, 16)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`locked_fog_knife`|(4, 27, 28)、(4, 28, 28)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`locked_fog_lovers`|(6, 27, 16)、(6, 28, 16)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`lyior_statue`|(10, 1, 23)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`boss_door_1`|(14, 1, 23)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`chest 内 key_2 ×1`|(45, 1, 29)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`barrel 内 key_1 ×1`|(32, 16, 21)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`chest 内 warrior_key ×1`|(37, 26, 23)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`chest 内 manic_eye ×1`|(4, 27, 12)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`chest 内 the_first_god ×1`|(3, 28, 17)|
|mokels_bossfight_saphyra:church_of_the_oath_pus|church_of_the_oath_pus.nbt · 48×48×48|`nameless_spawn`|(29, 1, 23)|
|mokels_bossfight_saphyra:observatory|observatory.nbt · 47×48×47|`saphyra_door_1`|(43, 1, 22)|
|mokels_bossfight_saphyra:observatory|observatory.nbt · 47×48×47|`saphyra_spawn`|(22, 1, 22)|

## 消耗、风险和最短复测

- 雾锁的 LockedFog…Block 均接入对应 RightClickKey… 过程。它们检查匹配的钥匙和锁块，逐格检查并移除附近匹配方块，再走背包扣钥匙分支。主手单持一把最容易核验。一次锁面开通按一人一次记录，勿按方块数发奖。两把首领门钥匙另走 RightClickBossDoorKey 和 RightClickSaphyraDoorKey，不能混用。Hatred 钥匙的雾锁拼作 Hatered。
- 三塔 Worship 有两个分离锁面，钟塔对白只找到一次授予该钥匙。第一次优先开低处，复测再看高处能否另走通路或取得第二把。Chain 有一处锁面，对话有两次生成钥匙物品的调用。副本内实际可拾数量与多人归属仍待核。第二次紫火和 Lovers 不应设置为必须开完所有 Worship 才能派发的链条。
- 暂缓《雾锁·Shattered》。四个结构 NBT 均无该锁或钥匙。hallowed_key_3 的类引用集中在注册、创造页及钥匙判断中，未查到发放代码。墙标签和 locked_fog_shattered 方块战利品表不能证明自然生成。复测先核对服务端有效数据包是否另加锁位和奖钥匙事件，缺任一项就停止，不用创造物品代替生存验证。
- 暂缓《等药水安静下来》。flaskofhealinglvl 仅证实基础瓶是合成输入。未在这四个模板、JAR 配方或奖励代码找到基础瓶来源。先核服务器配方查看器和实际战利品，有稳定途径后才验证强化、使用及共享冷却。碎血瓶不能代替普通治疗瓶。
- 本实例 KubeJS 的 JS 文本未命中模组域、hallowed_key 或 flask_of_healing。未排除动态脚本和外部数据包影响。复测建议由两位首次加入同一世界的角色查红日印归属，再由一人连续完成交函、展示、交书、交记忆，另一人记录每步前后的物品数和 NPC 阶段。剑门钥匙、破印和无底袋均应在使用前检查持有判定。

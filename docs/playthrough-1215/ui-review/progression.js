const work = (name, key, detail, kind='item') => ({name, key, detail, kind});
const trial = (name, key, detail) => work(name,key,detail,'trial');
const tier = (title, subtitle, crest, steps, ending, layout=0) => ({title,subtitle,crest,steps,ending,layout});
const paths = [
  {name:'魔法师',color:'#8dd1e8',icon:'tnc:water_wand_1', art:'library',tiers:[
    tier('初级魔法师','从酒馆、野外和地下城带回三样材料，把第一根杖升到二阶。','tnc:water_wand_1',[
      work('一阶法杖','tnc:water_wand_1','任选七系之一，从制杖屋取得现有一阶法杖。示意图用水系旧杖。选定本次升级的元素后，三条材料路线可并行。'),
      {...work('协会刻环','minecraft:copper_ingot','完成一份认可的入门酒馆委托并交付。首次完成时一并发给玩家一枚刻环，已有结算记录时可补领。普通委托的铜币与经验照常结算。','material'), source:'委托回执 · ×1', color:'#f1c480', glow:'#9a673f'},
      {...work('潮纹晶片','minecraft:prismarine_shard','水系示例。去带有线索的水边遗迹，从调查点取得四枚晶片。其他元素换成各自的材料地点。找不到目标地形时允许换地点。','material'), source:'野外探索 · ×4', color:'#9ae3eb', glow:'#346e87'},
      {...work('遗迹共鸣核','minecraft:amethyst_shard','任选一座适合初级的地下城，通关指定入门节点后领取一枚核心。首通保底，单人或多人均按个人参与记录发给。','material'), source:'地下城首通 · ×1', color:'#dec1ff', glow:'#71487e'},
      {...work('守露护符','tnc:dew_ward_charm','用已有配方做护符，或在远行前备一顶魔法帽。饰品独立于法杖升级，收集材料不影响这条支线。','optional'), source:'护身饰品'}
    ],work('勇者法杖','tnc:water_wand_2','带一阶法杖和齐备的三种材料回潮生制杖屋交验。交付后领取对应二阶法杖。随后向导师申请晋升，另行完成一次试炼或实地见证。现有配方改动、材料消耗范围与费用待定。','upgrade')),
    tier('勇者魔法师','把熟悉的元素用于遗迹探索与自保。','tnc:water_wand_2',[
      work('二阶法杖','tnc:water_wand_2','七系同档任选。带一根能承载二阶法术的杖作为成果。'),
      work('地脉罗盘','tnc:leyline_compass','准备能指引遗迹的地脉罗盘。'),
      work('元素共鸣酊','tnc:elixir_focus','备一份适合主修的魔药。可作为补给支线。'),
      work('护身装备','tnc:bastion_hat_2','任选同档护身装备。')
    ],trial('王级试场','minecraft:ender_eye','为三个可轮换的遗迹机关供能，处理随后的守卫。主修元素有各自适配机关，成功授王级职称。'),1),
    tier('王级魔法师','让主修元素在长战和队伍里都能发挥。','tnc:water_wand_3',[
      work('三阶法杖','tnc:water_wand_3','准备王级法杖，任选主修方向。'),
      work('温养祭坛','tnc:spirit_nurture_altar','王级以上法杖可参与温养。祭坛作为独立支路。'),
      work('净世护符','tnc:purity_amulet','准备能处理异常的装备。'),
      work('回声显影剂','tnc:elixir_echo','带一份回声显影剂进入需要读线索的遗迹。')
    ],trial('传说见证','minecraft:beacon','定位信标并在一波干扰中守住核心。可选择控场、远程压制或维持供能，记录个人参与。'),2),
    tier('传说魔法师','在元素发生异动的地方留下自己的见证。','tnc:water_wand_4',[
      work('四阶法杖','tnc:water_wand_4','传说法杖七系任选。'),
      work('觉醒法器','tnc:water_wand_3','可选温养成果，正式记录读取法杖确有觉醒词条。','checked'),
      work('高维魔力棱镜','tnc:dimensional_mana_prism','跨维研究可选。'),
      work('禁忌古卷','tnc:forbidden_scroll','古卷可作为远征路线的收束物。')
    ],trial('神级奇遇','minecraft:nether_star','保留既定的亲和 6 与隐藏奇遇条件。遇见后用主修元素解开特殊事件。玩家可在传说阶段完成其余常规路线。')),
    tier('神级魔法师','把隐藏奇遇的力量化为自己的成就。','tnc:water_wand_5',[
      work('神杖','tnc:water_wand_5','完成对应的神级奇遇后取得本系神杖。'),
      work('神级法术记录','minecraft:enchanted_book','记下本系神级法术习得，由服务器实际学习状态认定。','checked'),
      work('奇点魔力核心','tnc:singularity_mana_core','可选大型工程。')
    ],trial('元素留名','minecraft:name_tag','终段留名与展示。接上已有奇遇成果，不额外叠战斗倍率。'),1)
  ]},
  {name:'战士',color:'#e7ad74',icon:'tnc:bronze_greatsword',art:'forge',tiers:[
    tier('初级战士','武器能用、装备能挡。带着第一套行装上试场。','tnc:bronze_greatsword',[
      work('任选一把入门兵器','tnc:bronze_greatsword','古铜兵器与已纳入战士目录的同档武器可替代。自己做好一把就够。'),
      work('盾与护身','minecraft:shield','一面盾或确认的同档防御装备。'),
      work('锻造锤','tnc:warrior_forge_hammer','铁匠铺工具支线。用现有工位体验手工。'),
      work('百锻砧','tnc:warrior_anvil','有公共铁匠铺工位时可直接使用，拿到自己的工作台是支线。')
    ],trial('战士试场','minecraft:iron_sword','观察假人的抬手，闪避或格挡一次，再在破绽里反击。通过后授精锐战士职称。'),1),
    tier('精锐战士','选一类趁手武器，学会应对不同攻击距离。','minecraft:iron_sword',[
      work('精良以上兵器','tnc:bronze_dao','取已锻兵器并校验现有品质数据。','checked'),
      work('淬锋槽','tnc:warrior_quench_bath','支线。详页写淬火窗口与不同结果。'),
      work('异距备选','minecraft:bow','有一件可以切换的远程装备。')
    ],trial('武卫擂台','minecraft:shield','在两种敌人之间换位，击败一组带盾和一组远程对手。回到试场交验成绩。'),2),
    tier('王级战士','身处不利环境也能用装备和走位赢下来。','minecraft:diamond_sword',[
      work('史诗以上兵器','tnc:bronze_spear','确认兵器品质与自己常用的打法。','checked'),
      work('精工锻造锤','tnc:fine_forge_hammer','选择手工强化路线。'),
      work('矮人工作台','tnc:dwarf_workbench','选择后期代工支线。'),
      work('护具备件','minecraft:shield','准备受损后可以换上的备选盾。')
    ],trial('王座试锋','minecraft:ender_eye','在虚镜后半场规则下完成独立的近战考核。可复用原版肉搏机制，正式镜像 Boss 的剧情进度另记。')),
    tier('传说战士','带着稳定装备攻下一场可选的长战。','minecraft:netherite_sword',[
      work('传奇以上兵器','tnc:bronze_greatsword','允许传奇或更高，保留锻造自己的最佳时机。','checked'),
      work('最终装配座','tnc:forge_assembly_stand','制造自己的装配座，支线。'),
      work('野战补给','tnc:elixir_edge','带一份可以自行选择的战备补给。')
    ],trial('封神试炼','minecraft:nether_star','首领战多回合，留出格挡和突进的反制窗口。达成后授予神级战士职称，原初·神铸兵器可独立追求。'),1),
    tier('神级战士','在最难的对手面前选自己的打法。','minecraft:nether_star',[
      work('大师兵器','tnc:bronze_greatsword','长期锻造挑战。实例任务需读取实际品质。','checked'),
      work('原初·神铸','tnc:bronze_dao','可选珍藏。独立展示命名与异象。','checked'),
      work('战功陈列','minecraft:item_frame','将自己选择的兵器留在家中。')
    ],trial('留下战名','minecraft:name_tag','记载试炼战绩，作为称号来源。'),2)
  ]},
  {name:'食物',color:'#e7c479',icon:'farmersdelight:cooking_pot',art:'field',tiers:[
    tier('营地开火','先解决能做饭、能带饭出门。','farmersdelight:cooking_pot',[
      work('烹饪锅','farmersdelight:cooking_pot','搭出第一套热源、锅与碗。'),work('鸡肉三明治','farmersdelight:chicken_sandwich','便携口粮。'),work('鱼汤','farmersdelight:fish_stew','从当地鱼获做出一道热食。')
    ],work('远行餐桌','minecraft:campfire','收齐两类料理，开启下一层。')),
    tier('四时餐桌','从菜地与远行目的地挑一道本地菜。','minecraft:wheat',[
      work('四时农圃','tnc:season_handbook','查当季作物。'),work('暮色风味','twilightforest:ironwood_ingot','此位置待核实一道面向暮色玩家的料理。','gap'),work('果园菜谱','minecraft:sweet_berries','待选果园乐事中一份能在正式包取得的成品。','gap')
    ],work('地区料理合集','minecraft:cake','先保留可验证的菜谱。补齐候选后以两道代表菜晋级。','checked'),2),
    tier('宴席与珍馐','从家常备粮走进当地宴席。','tnc:carved_mana_platter',[
      work('雕花魔力餐盘','tnc:carved_mana_platter','为多人用餐和特殊配膳做准备。'),work('首领食材','minecraft:bowl','为地区首领菜核对现有食材与获取法。','gap'),work('回家开席','minecraft:cake','现有共餐动作写进手册。FTB 计划检查完成品。')
    ],work('宴席成品','minecraft:golden_carrot','选出一份未破坏成长平衡的宴席菜作为终章。','gap'),1)
  ]},
  {name:'魔药',color:'#bea9dc',icon:'tnc:spellflame_cauldron',art:'alchemy',tiers:[
    tier('第一口药釜','练一次看漩涡和封盖。','tnc:spellflame_cauldron',[
      work('魔焰药釜','tnc:spellflame_cauldron','沿用已完成的制药工位。'),work('四方锅盖','tnc:sealing_lid','合成封盖，抓住稳定药性的时机。'),work('回春露','tnc:elixir_bloom','第一批可使用的野外补给。')
    ],work('基础魔药','tnc:elixir_spring','带凝泉饮进入下一阶段。'),1),
    tier('战备与遗迹','选择一瓶能解决具体环境问题的药。','tnc:elixir_echo',[
      work('续魔灵酊','tnc:elixir_flow','为连续施法做准备。'),work('锐锋琥珀','tnc:elixir_edge','给战士的可选备药。'),work('回声显影剂','tnc:elixir_echo','带入遗迹解密。')
    ],work('药雾熏蒸釜','tnc:elixir_fumigator','让药性用于魔植与生态。'),2),
    tier('品质与配方','在已有分档里追求更好的成品。','tnc:elixir_revive',[
      work('净秽清酿','tnc:elixir_cleanse','准备异常处理路线。'),work('复苏晨曦','tnc:elixir_revive','准备冒险救援用药。'),work('大师及以上魔药','tnc:elixir_focus','查药品数据。多少档、哪些成品可计入要与当前品质实现一致。','checked')
    ],work('高阶药典','minecraft:writable_book','以现有高级药线为基底，确定一个高阶段成果。','gap'))
  ]},
  {name:'家庭',color:'#a8ca8f',icon:'minecraft:oak_door',art:'field',tiers:[
    tier('落脚处','先按自己的喜好布置一间房。','minecraft:oak_door',[
      work('一盏归路灯','tnc:homeward_lamp','可放在玩家拥有的住宅。'),work('床与收纳','minecraft:chest','准备基本家居。'),work('房屋归属','minecraft:paper','购房动作在手册记录。设计一份产权凭据，避免把收集纸张当购房。','gap')
    ],work('安家记录','minecraft:oak_door','通过银行产权记录或将来签发的凭据核对。','checked'),2),
    tier('日常相处','让家里有自己的日常。','minecraft:cake',[
      work('共餐料理','farmersdelight:fish_stew','取得可分享的成品。'),work('留一扇亮窗','tnc:mana_lantern','布置照明。'),work('陈列架','minecraft:item_frame','展示战利品与纪念物。')
    ],work('家庭纪念物','minecraft:flower_pot','实际相处由手册记录。FTB 的代表纪念物待设计。','gap'),1),
    tier('节日与纪念','让远行成果回到住所。','minecraft:flower_pot',[
      work('当季布置','minecraft:flower_pot','为不同季节准备风格。'),work('远行纪念','minecraft:item_frame','把外地带回的纪念物陈列出来。'),work('家庭聚会凭据','minecraft:writable_book','预留给未来的节日活动，等活动和纪念物定稿。','gap')
    ],work('个人纪念册','minecraft:book','把已留存的纪念记录汇在一起，暂为后续设计。','gap'))
  ]},
  {name:'魔导科技',color:'#7bd6bb',icon:'tnc:mana_basin',art:'forge',tiers:[
    tier('第一条魔路','手注一炉，把第一股魔力引入池中。','tnc:mana_bottle',[
      work('铜环魔力瓶','tnc:mana_bottle','注能台给空瓶注入魔力。'),work('载魔锻造炉','tnc:magic_forge','用耐火炉砖和熔炉搭起炉口。'),work('灵纹铁','tnc:spirit_iron','第一炉可由玩家手动注能。'),work('集露盏','tnc:dew_collector','捕获邻近魔植的魔力。'),work('青辉导魔晶纤','tnc:mana_thread','把收集端接到需要魔力的设备。')
    ],work('浅魔池','tnc:mana_basin','储量 1000M，供能速率 8M/s。')),
    tier('曜纹网络','让生态和设备组成更稳定的产线。','tnc:radiant_gold',[
      work('曜纹金','tnc:radiant_gold','金锭在载魔炉里注能加工。'),work('兽群共鸣基座','tnc:beast_resonance_pedestal','牧养与产魔分支。'),work('雕花魔力餐盘','tnc:carved_mana_platter','自由药膳分支。')
    ],work('曜纹储池','tnc:radiant_basin','提升后续设施所需的储能。'),2),
    tier('星髓与转相','把处理、储存与不同属性的魔力接起来。','tnc:star_marrow',[
      work('星髓晶','tnc:star_marrow','一枚钻石、600M，载魔炉加工 16 秒。'),work('元素折射转相仪','tnc:elemental_phase_shifter','元素转相分支。'),work('温养祭坛','tnc:spirit_nurture_altar','装备温养分支。')
    ],work('星髓储池','tnc:star_basin','星髓晶与其他材料合成现行高阶储池。'),1),
    tier('深渊聚能','给跨维设施和后期装备提供动力。','tnc:abyss_mana_tower',[
      work('禁忌古卷','tnc:forbidden_scroll','远征带回后期技术。'),work('深渊魔力聚能塔','tnc:abyss_mana_tower','大型供能设备。'),work('高维魔力棱镜','tnc:dimensional_mana_prism','跨维用途。')
    ],work('奇点魔力核心','tnc:singularity_mana_core','自选极限工程，单独展示完成成果。'),2)
  ]}
];

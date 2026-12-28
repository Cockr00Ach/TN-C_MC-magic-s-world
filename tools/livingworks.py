from pathlib import Path
s=Path('tools/crossroads.py').read_text(encoding='utf8')
exec(s.split('# Separate article')[0].replace("out=base/'crossroads'","out=base/'livingworks'"))
def node(k,n,f,r,a):add(k,n,f,r,a)
node('jaw','食人花颚','flower3','已有培育线索 · 暖椒 1 + 腐肉 2','原有战斗器官三口吸血。拟新增取样操作，手持空培养片右键已培育的颚，冷却一天，保留母体。重复取样不复制装备。')
node('sample','颚芽培养片','plate0','封魔瓷板 1 + 琥珀灵漆 1 → 2 片','取样后，一片长成粉碎机的咬合瓣，另一片可做猪笼草消化囊。没有母株时可用双份暖椒和腐肉在调和釜诱导一片，花 120 M。')
node('winch','铁木绞盘','mill4','魔法木棍 2 + 灵纹铁 2 + 节梯藤的藤筋 1','藤筋充当传动索，绞盘负责拉开花颚。断电时绞盘锁住，原矿可原样取出。')
node('jawpress','裂颚粉碎机','mill3','铁木绞盘 1 + 带颚芽培养片 1 + 封魔瓷板 2','粗铁或粗金 2 → 对应湿矿砂 3。24 M，6 秒。喂料时花舌卷入矿块、铜臂收紧、两口咬碎。只吃原矿，不接受锭、粉、回收物或矿块，杜绝循环增殖。')
node('grit','湿矿砂','ingot3','每两枚原矿出三份，同批同金属','急用时三份砂可普通熔炼还原两锭，无增益。送入猪笼草才能保留第三份纯晶。铁、金分别记账，不能混用。')
node('heatpot','地热猪笼草','tank3','带颚芽培养片 1 + 灵纹铁 2 + 岩浆块 1 + 玻璃 2','底座紧贴岩浆块，侧面接清水。不要求先去下界，海底遗迹和海沟也可找岩浆块。投入三份同类矿砂和一剂酸，48 M、12 秒。透明囊液从浑浊变澄清，结晶浮到杯沿。')
node('acid','蚀矿蜜露','still0','灵质调和釜 · 暖椒 1 + 蜜粉 1 + 水瓶 1 → 4 剂 ｜ 20 M','四剂可处理八枚原矿。投料前显示可做几批。缺酸只停机，不会损失矿砂。')
node('pure','高纯金属晶','orb1','每批 3 枚纯铁晶或纯金晶 + 1 份矿渣','可一比一烧回铁锭或金锭。更推荐保留晶体给载魔炉。回收池拒收所有中间品。')
node('alloy','生纹合金','ingot0','载魔炉 · 纯铁晶 2 + 共鸣凝胶 1 → 2 锭 ｜ 120 M','结构材料。制一座炮台或两块坚果甲片。首台机器不依赖本产物。余下一枚纯铁晶可用在稳压花坛。')
node('goldleaf','导鸣金箔','plate4','载魔炉 · 纯金晶 1 + 魔法丝线 1 → 4 片 ｜ 90 M','贴在感压花、炮台瞄具和高阶束流器上。两片可给霞金导线做临时过载旁路，持续三十秒，冷却两分钟。')
node('slag','温热矿渣','ingot4','每次酸洗获得 1 份','两份与一份腐肉制四团营养泥。没有矿渣也可用骨粉和腐肉替代。消化池拒收工业副产物。')
node('feed','营养泥','orb4','矿渣 2 + 腐肉 1 或骨粉 2 + 腐肉 1 → 4 团','每团可让受损坚果再生 12 点护甲，或使迫击炮长出八枚种弹。可提前放入，不用每次开战喂食。')
node('mod','换颚绞盘','mill2','原绞盘 + 异变棘刺 2 + 金箔 1','保留原机。硬颚把时间缩至 4 秒但每批多耗 12 M。软颚保持 6 秒并额外产一份矿渣。切换需空仓，精炼比例始终不变。')
node('safe','闭路酸囊','tank1','折叶膜 2 + 导鸣金箔 1 + 灵纹铁 1','装入地热猪笼草，每完成四批返还一剂蜜露，第四批多耗 16 M。节药不增矿，不会无限返还。')
node('barrel','结晶枪膛','gun1','生纹合金 2 + 导鸣金箔 2 + 异变棘刺 1','后期装在六联晶铳。蓄力一秒花 80 M，让下一轮第一发破开孢壳，五秒内队友也可打出全额伤害。与引雷晶轨互斥。')
node('meterleaf','感压花','flower1','检流尺 1 + 露丝 1 + 导魔枝 1','显示本区过去 30 秒的平均负荷、弃能、泄漏和稳压能力。玩家可在扩建前预览预计压力，不放也有 HUD 预警。')
node('relief','溢流阀','mill1','灵纹铁 2 + 封魔瓷板 1 + 魔法丝线 2','早期配方。储池接近满时将每秒最多 32 M 多余供给送入备用池或安全散热。安全散热不返还物品，也不再计加工负荷。不同于原有塔级泄压阀。')
node('bed','稳压花坛','flower0','纯铁晶 1 + 导魔枝 2 + 魔法土源 1','每座被动抵消 24 点等效负荷，最多三座，需要灌溉和 3×3 足迹。停电仍有效。枝叶吸走逸散光，花心发亮显示负载。')
node('fuse','断流种荚','spool3','封魔瓷板 1 + 防雨荚壳 1','压力到 58 时断开标记的工业支路，保留守卫、照明和拘束笼，降到 30 后手动恢复。第一轮警报免费给设计图。')
node('thorn','魔化荆棘','flower3','第一次越过 60 · 两簇，从外缘朝泄漏源伸根','缠住一台机器使其减速一半，不破坏方块。剪断发亮的须根可解除，荆棘对火弱，打断蓄力可额外掉异变棘刺。')
node('host','孢子寄生兽','armor0','第一次越过 85 · 一只寄生兽加两簇荆棘','寄生在阵线缺口，抬头吸气三秒后喷出扇形孢子。护壳减伤，荆棘弹缠足或击中腹囊可破壳。只附着机器外壳，不感染玩家、家畜或村民。')
node('queen','孢冠母体','flower2','压力满格后可主动用样本诱发，普通溢出不会自动召唤','仅在主人确认的试验圈内生成。先毁两条向机器吸能的根，再趁开花攻击花心。每次只开一场，失败恢复设备并返还未用物料。')
node('barb','异变棘刺','wand3','荆棘掉落，每次有效事件最多 4 枚','做换颚绞盘、晶铳枪膛或穿刺种弹。可用两份藤筋加一份纯铁晶在培养皿定向硬化，避战也能制造。')
node('spore','净化孢膜','plate0','击破寄生兽腹囊后获得，或折叶膜 2 + 蜜露 1 在培养皿净化','用作毒种、过滤罩、培养隔离层。附在培养皿上可抵消一次试育污染，不提高稀有度。')
node('heart','孢冠心核','orb2','首胜保底一枚，每场只发一次','装入守卫母巢后可让一株守卫短暂变形，迫击炮散射、坚果展开侧翼或猪笼草吐出诱饵。主动选择一种，持续十秒，冷却两分钟。')
node('tower_warning','聚能塔过载','tower2','现有独立规则 · 成型塔有效进流超过 320 M/s 才会升压','高于 40% 进入一阶，高于 75% 进入二阶，100% 触发虚空巨兽条件。原泄压阀三格内抽 5000 M 降 20 点。普通花坛不能抵消塔压。')
node('beast','魔力吞噬者','armor2','现有末期首领 · 满压、成型、无在场首领且冷却结束','击杀掉落坍缩魔力奇点，关联塔压力回到 40。保留原有奇点魔力核心路线。孢冠心核是守卫强化选项，不替代末期掉落。')
node('corebed','守卫母巢','tower0','生纹合金 1 + 共鸣凝胶 1 + 灵纹铁 2','每巢供四个守卫位，最多预存 480 M。优先给坚果与陷阱供能。只打进入领地的敌对目标，排除友军、宠物、牧场和拘束笼内魔物。')
node('seed','荚炮幼芽','flower0','防雨荚壳 1 + 箭 4 参考已有种弹器官，另用培养片克隆幼芽','从现有战斗荚取样，不直接把玩家技能拆掉。营养泥可长出普通弹，三种特殊弹单独调配。')
node('cannon','荆棘迫击炮','mill0','荚炮幼芽 1 + 生纹合金 2 + 藤筋 1','十二格弧线射击，近身三格盲区。每两秒最多一发，普通弹 6 M、6 伤。先检查抛物线，屋顶阻挡就停火。优先攻击缠住机器的目标。')
node('pierce','穿刺种','wand4','普通种弹 8 + 异变棘刺 1 → 8','每发 8 M，第一目标 8 伤、沿落地方向的第二目标 4 伤。适合直道，遇墙停止。')
node('snare','缠根种','spool0','普通种弹 8 + 藤筋 1 → 8','每发 8 M，命中 3 伤并缠两秒。六秒内同目标不能再次定身。寄生兽露腹，首领只减速。')
node('venom','毒雾种','orb0','普通种弹 8 + 净化孢膜 1 → 8','每发 10 M，落地半径两格持续四秒，每秒 2 伤。同类毒雾不叠加，亡灵免毒，不误伤友方。')
node('trap','诱捕猪笼草','tank0','颚芽培养片 1 + 共鸣凝胶 1 + 折叶膜 1','收叶伪装，主人持检流尺可见轮廓。吞下生命不超过 12 的普通敌怪，消化八秒。强敌只被咬住一秒。不能吞首领、任务怪或拘束目标。')
node('loot','吐宝花萼','flower4','每次成功消化扣 12 M，返 3 M，冷却十秒','只结算一次普通非玩家击杀掉落，输出槽满则不吞。无经验、无抢夺、无玩家击杀计数。泄漏怪、刷怪笼和召唤物不返魔。')
node('nut','铁壳坚果','shield4','夜窗瓠 1 + 生纹合金 1 + 营养泥 1','拥有 48 点壳甲。正面拦截投射物，破壳后缩回根部。脱战消耗一团泥与 8 M 修复 12 点。失电仍能挡到破壳。')
node('shieldwall','合拢树墙','shield0','两颗相距三格以内的坚果 + 藤筋 1','侦测来袭时伸出藤网拦截孢子，耗 4 M/秒，持续五秒。玩家能穿过，不能堵住村民寻路。')
node('drill','守卫演练','tower4','沿用训练假人 · 选择模拟荆棘、寄生兽或普通怪群','预演弹道、缠绕覆盖、盲区和每波耗魔。消耗训练能量但不消耗特殊弹，不产掉落。')
page('Ⅱ · 活体工坊','让花颚咬开原矿，猪笼草吐出纯晶。两条金属路线各有用途。','jaw sample winch jawpress grit heatpot pure alloy corebed','1 verdant_branch','2 arcwood_rod','3 mod barb','5 acid vat','6 goldleaf safe','7 nut shieldwall','8 cannon seed','-3 meterleaf','-5 slag feed','-6 bed','-7 barrel','-8 trap loot')
page('Ⅲ · 失控花园','稳定生产、带压采样、主动挑战三种玩法任选。最右两格沿用聚能塔自己的压力表。','meterleaf relief bed thorn host queen heart tower_warning beast','1 fuse','3 barb mod','4 spore venom','5 corebed','6 drill','7 mana_relief_valve','-1 nut shieldwall','-3 trap loot','-4 cannon snare','-5 pierce','-7 collapsed_mana_singularity singularity_mana_core')
pages=[pages[0],pages[1],pages[6],pages[2],pages[7],*pages[3:6]]
for k in ['tower_warning','beast']:old[k]=I[k][1]
for k in ['collapsed_mana_singularity','singularity_mana_core']:
 I[k][2]='现有终局线路。虚空巨兽掉落坍缩魔力奇点，用于锻造奇点魔力核心。'
for title,_,ns in pages:
 assert len(set((x,y) for t,x,y,u,v in ns))==len(ns)
items={t:I[t] for _,_,ns in pages for t,*_ in ns}
diff={k:old.get(k,'') for k in items if k not in old or old[k]!=items[k][1]}
with (out/'routes.csv').open('w',encoding='utf-8-sig',newline='') as f:
 w=csv.writer(f);w.writerow(['章节','代号','列','行','起列','起行','名称','用料','说明'])
 for title,_,ns in pages:
  for t,*co in ns:w.writerow([title,t,*co,*items[t][:3]])
html=(base/'crossroads/index.html').read_text(encoding='utf8')
html=html[:html.index('const [pages,items,bio]=')]+'const [pages,items,bio]='+json.dumps([pages,items,B],ensure_ascii=False)+';'+html[html.index('const pic='):]
html=html[:html.index('const diff=')]+'const diff='+json.dumps(diff,ensure_ascii=False)+';'+html[html.index('function choose(t)'):]
html=html.replace("['reservepin','gut','station','offer','nether','world']","['reservepin','gut','jawpress','station','thorn','offer','nether','world']").replace('工坊与互市','活体工坊').replace("draw(Number(location.hash.slice(1))||0)","draw(location.hash?Number(location.hash.slice(1)):2)")
html=html[:html.index('<nav id=actions>')]+Path('tools/living-panel.html').read_text(encoding='utf8')+html[html.index('<details open>'):]
html=html[:html.index('function calc()')]+'</script>'
html=html.replace('</style>','nav button{font-size:13px;padding:6px}header{gap:4px}h1{font-size:25px}#sim label{display:inline-block;margin:4px 15px 5px 0}#sim input[type=checkbox]{width:auto}#sim progress{width:100%;height:14px;accent-color:#81dfbb}#sim button{color:#ecc792}#sim output{display:block}</style>').replace('Ⅲ　兽鸣','Ⅲ 兽鸣')
(out/'index.html').write_text(html,encoding='utf8')
print(len(items),[len(n) for _,_,n in pages])

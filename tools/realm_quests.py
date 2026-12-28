"""Chapter 4. Device recipes, local power and the artificial sun."""
from pathlib import Path
import hashlib,json
from workshop_sky import sky
pack=Path('modpack/元素觉醒1.4.3-魔改版-20260915')
lang=json.loads(Path('src/main/resources/assets/tnc/lang/zh_cn.json').read_bytes())
def uid(k):
    return '0'+hashlib.sha256(('om_realm/'+k).encode()).hexdigest()[:15].upper()
qs=[]
def q(k,x,y,parent,text):
    if k in ('deep_bank','root_junction','root_satellite'):text+='|晶纤接入底面或东西两侧的青色接口，顶部留空。'
    name=lang.get('item.tnc.'+k) or lang['block.tnc.'+k]
    qs.append(dict(id=uid(k),icon='tnc:'+k,title=name,x=(x-6)*2.25,y=2.12*y,
        shape='diamond' if k in ('artificial_sun','world_root') else 'circle' if y else 'hexagon',size=1.5 if k in ('artificial_sun','world_root') else 1.0 if y else 1.2,
        dependencies=[uid(d) for d in parent.split()],description=text.split('|'),
        tasks=[dict(id=uid('task/'+k),type='item',item='tnc:'+k,consume_items=False)]))
def act(k,title,icon,x,y,parent,text):
    q(icon,x,y,parent,text)
    qs[-1].update(id=uid(k),title=title,tasks=[dict(id=uid('task/'+k),type='advancement',criterion='',advancement='tnc:life_routes/realm/'+k)])
    folder=Path('src/main/resources/data/tnc/advancements/life_routes/realm')
    folder.mkdir(exist_ok=True)
    (folder/(k+'.json')).write_bytes((folder.parent/'workshop/hold_line.json').read_bytes())
q('star_marrow',0,0,'diamond','一颗钻石放进载魔炉，以600 M锻造十六秒。先留出两份，一份走魔物熔核，一份走储能。')
q('ecology_restraint_cage',1,0,'star_marrow','六锭灵纹铁、两锭曜纹金和一枚兽鸣脉核锻成拘束笼。从双域斗场带回缩水捕捉魔药。将烈焰人或史莱姆打到四分之一血以下，持药右击，十秒内由同一人用空笼右击捕捉。|先搭好储池与晶纤，再放装填过的笼。每秒维持3 M，断供十秒会越狱。')
q('mana_pressure_tread',1,-1,'ecology_restraint_cage','把压电踏板垫在拘束笼正下方，捕捉史莱姆。每次落地收20 M，踏板侧面紧贴锻压机。保持输出畅通。')
q('mana_spray_provoker',2,-2,'living_mana_hood','烈焰人路线独立于史莱姆。挑衅器紧邻水源，距自己的烈焰人不超过六格，每五秒耗5 M。主世界可先布置水槽。')
q('living_mana_hood',2,-1,'ecology_restraint_cage','距拘束笼六格内放罩。烈焰人受喷水挑衅且有目标时每秒供24 M。吸魔罩与踏板二选一即可供给锻压机。两台机器要共用一个面，别在中间留线缆间隙。')
q('fiend_core',2,0,'ecology_restraint_cage','让吸魔罩或压电踏板贴住共鸣锻压机。第一格星髓晶，第二格兽鸣脉核，第三格留空。|另接晶纤供给4500 M。熔核还要截取1500 M新生魔物魔力，旧池里的余量不能替代。每炉两枚。')
q('stellar_pinion',3,0,'fiend_core','用三色玻璃折射自然日光培育虹折冠。星髓晶、术式卷轴、虹折片和响绒线轴各一，载魔炉消耗240 M，成对出炉。为聚能塔、枢纽和太阳各留一批。')
q('abyss_tower_brick',3,-1,'stellar_pinion','备齐二十四块聚能砖，先围出三乘三空心底圈，预留中心位置。')
q('abyss_mana_tower',4,0,'stellar_pinion abyss_tower_brick','炉主先使用禁忌古卷解锁。星髓储池一、星髓晶八、下界之星一和星髓擒纵轮一消耗1000 M。|在底圈中心放塔芯，外圈垒满三层，塔芯正上方留两格空气。正常运行盯紧320 M/s警戒线。主世界的塔留给跨界棱镜。')
q('mana_relief_valve',3,1.45,'stellar_pinion','距聚能塔三格内安装，潜行空手右击。成功时阀轮旋转，塔消耗5000 M，过载降低20点。准备挑战吞噬者前，将高压试验塔与日常工坊隔开。')
q('star_thread',0,1,'star_marrow','虹星晶纤单路128 M/s，适合给地脉枢纽布线。跨界大流量尽量让输出口直接贴奇点核心。')
q('star_basin',1,1,'star_thread','每只储池用三颗星髓晶、一份昼夜砂和一块石砖。每组深渊阵要四只星髓储池。合成前先用完池内余量。')
q('deep_bank',2,1.1,'star_basin mana_relief_valve','四池、四颗星髓晶加泄压阀，容量256000 M。留一座专门凝根，另备枢纽与日核的用量。')
q('dimensional_mana_prism',5,0,'abyss_mana_tower','开启魔力视野，保持理智高于80，在八格内与自己的维度精灵交易。第一项会扣去当前九成生命，在安全处换两次，注意冷却。|主世界棱镜放在成型塔四格内。检流尺潜行选中它，再去下界或末地选第二枚。维持费100 M/s，绿洲半径48格。两端保持加载。高维链路只供给临时绿洲，首次点火前不要拆塔。')
q('collapsed_mana_singularity',4,-1,'abyss_mana_tower','另建试验塔，持续越过320 M/s警戒线，观察过载读数。备好武装，击败魔力吞噬者，带回坍缩奇点。')
q('singularity_mana_core',5,-1,'collapsed_mana_singularity','用另一座塔铸造核心，别拆正在维持绿洲的供能塔。把核心埋在预定主锚下方，给棱镜留侧向输入。')
q('cycle_sandgrain',4,2,'','在主世界种下昼夜砂穗，让它分别经历白昼和夜晚各60秒。采收昼夜砂，分别为凝根、日冕和月华准备透镜。')
q('eclipse_lens',5,2,'cycle_sandgrain','载魔炉中将折叶膜、昼夜砂、琥珀灵漆与曜纹金各一投入，120 M制成两面透镜。凝根时透镜放副手。')
q('world_root',6,0,'dimensional_mana_prism eclipse_lens','主手魔物熔核，副手昼夜透镜，背包放两颗星髓晶。右击蓄足24000 M的深渊蓄魔阵。|将根锚放在异界通电绿洲里，正下方奇点核心，正上方留给太阳。')
q('root_junction',6,1,'world_root','将深渊蓄魔阵、星髓擒纵轮和四段霞金晶纤合成枢纽。贴住主锚，接入晶纤，给两座副锚各送12000 M。')
q('root_satellite',7,1,'root_junction','制作两座副锚。检流尺点主锚，再点两座副锚。与主锚相距64至96格，夹角至少60度。低模拟距离优先选64格并留人驻守。')
act('field','绿洲之外','world_root',7,0,'world_root root_satellite','让两副锚充满，棱镜保持通电。主锚把临时绿洲拓宽至128格，断供后会收缩。')
act('garden','界外苗圃','spirit_nurture_altar',7,-1,'field','在本界绿洲里种下产魔植物，收集器紧邻植株，接上持续耗魔的设备。实际收取一次新魔力。单台集露盏上限4 M/s，单靠植物试炼至少要四台同时吃满。')
act('proof','孤网试炼','root_junction',8,0,'field','在主锚周围128格内备好自己名下的植物或魔物产魔。潜行空手右击主锚，附近跨界输入隔离180秒。|每秒需新产16 M。保持副锚和产魔区加载。中断可重试，通过后得到点火资格。')
q('corona_focusing_mirror',6,-2,'singularity_mana_core','备两面巨镜，与太阳底座同高，正东和正西各隔四格中心距。')
q('moon_tide_basin',6,-3,'','另备两座月华水盘，与太阳底座同高，正北和正南各距四格。')
q('solar_heart',8,-2,'corona_focusing_mirror','纯金晶、魔物熔核、余烬釉、昼夜透镜与下界之星。为底座和火种各制一颗。')
q('lunar_crown',8,-3,'moon_tide_basin','月光树脂、兽鸣脉核、潮息珠、昼夜透镜、星髓晶。预备两枚冠冕。')
q('artificial_sun',9,0,'proof solar_heart lunar_crown','日心、月冠、深渊蓄魔阵各一，星髓擒纵轮、魔物熔核、星髓晶各二。底座置于通过试炼的主锚上。|上方五乘五，高六格保持净空。校准四方日镜与月盘，空手潜行右击启动。')
act('charged','一千二百万缕光','solar_heart',10,0,'artificial_sun','储备跟随维度保存。奇点核心只输出保留量以上的魔力。到1200万 M首次自动暂停，容量80亿 M。点火后余量可补回原核心的保留量。')
q('dawn_spark',10,-1,'artificial_sun','日心、月冠、龙息与孢冠心核凝成火种。每界各一枚。副手留空，主手持火种右击底座，松开，八秒内按换手键再右击。确认后永久生效。')
for key,title,y in [('nether','下界长明',-.8),('end','末地破晓',.8)]:
 act(key,title,'artificial_sun',11.62,y,'bloom','在'+title[:2]+'单独完成地脉试炼、储能和点火。日核消耗1200万 M，此界魔植从此可以离开绿洲。')
act('world','两界复魔','eclipse_lens',12.55,0,'nether end','两界均已复苏。可以撤下临时供能，保留太阳和奇点核心作为归航站。')
q('return_pinion',12.55,1,'world','星髓擒纵轮、远折镜和魔物熔核制成信标。在主世界右击自己的深渊蓄魔阵登记营地，旁边留出两格高的落脚处。')
act('return_home','循星归家','return_pinion',12.55,2,'return_pinion','脱战十秒，离开坐骑，持信标右击原点火太阳。主世界目的地蓄魔阵消耗4000 M，落点受阻不会扣费。')
q('mana_mech',3,-2,'','在下界绿洲内架设载魔炉，以星髓晶八、下界合金锭二、烈焰棒四、雾布八和1600 M锻造。穿戴后先充能再试盾。创造版不计入生存路线。')
q('star_aegis',3,-3,'mana_mech','星幕护盾放在副手，启动机铠护盾消耗300 M。前三秒正面约120度拦截来袭伤害，留意侧翼。')
q('mech_spellgun',4,-2,'mana_mech','下界通魔地带用星髓晶四、下界合金锭一、烈焰棒四、灵纹铁八和1200 M锻造。将副手留给专用枪膛或晶轨，盾与枪要择机切换。')
q('zero_spellgun',5,-2,'mech_spellgun','远征之前备齐零式，在末地通魔地带，或主世界极光夜露天星锻，炉边紧贴一台存有200 M星能的自有设备。另需1800 M与星髓晶八、下界合金锭二、龙息一、紫颂果八。')
q('storm_crown_tip',4,-4,'','为引雷晶轨留两份雷冠尖、一颗星髓晶和两段虹星晶纤。')
q('lightning_rail',5,-3,'storm_crown_tip mech_spellgun','副手引雷晶轨，潜行蓄力一秒。强化射击耗80 M，瞄准前后排成一直线的敌人，可穿至第二只。')
q('sky_mana_launch_ring',0,2,'star_thread','在出发平台放喷射环，每段航路消耗8 M/s。')
q('sky_mana_relay_ring',1,2,'sky_mana_launch_ring','单段不超过20格。末端预留平整落脚面。')
q('symbiosis_marker',2,2,'sky_mana_relay_ring','用星路标记杖沿飞行方向选环，先检查短程航线。')
q('wind_brake',2,3,'symbiosis_marker','一枚中继环与两束露丝合成刹车环。副手佩持，抵达终点由起点多付12 M消除前冲。')
act('home','落在家门前','sky_mana_relay_ring',1,3,'symbiosis_marker','在终点旁另放一枚喷射环，反向铺设第二条航路。两头的起终点分别相距不超过六格，整条航线首尾相隔超过六格。|亲自乘去程，再搭另一条线回来。两条三段航线同时运行需48 M/s。')
q('aurora_wings',0,3,'sky_mana_launch_ring','星界杖心、鞘翅和六颗星髓晶星锻。禁忌古卷解锁后，在极光夜露天或通魔末地锻造，贴炉设备另备200 M星能。')
q('star_mirror',3,2.45,'deep_bank','三颗星髓晶、虹折片和石砖合成远折镜。保留一枚用于两界复苏后的折跃信标。')
q('arcane_observatory',5,3,'eclipse_lens','把观星台布置在自有成型塔十六格内。改写天象需要300000 M，避开点火蓄能高峰。')
q('mist_loom',6,3,'','织机支线可独立推进，为界外工坊储备织物。')
q('spirit_nurture_altar',7,3,'mist_loom','星髓晶四、饰品充能台一、哭泣的黑曜石二、纯净药粉二在载魔炉中消耗160 M。用于法杖温养，界外试育另需共生培养罐。')
qs.append(dict(id=uid('diamond'),icon='minecraft:diamond',title='第一枚星髓的原石',x=-15.75,y=0.,shape='hexagon',size=1.15,dependencies=[],description=['用铁镐或更好的工具采回钻石，准备载魔炉和600 M。'],tasks=[dict(id=uid('task/diamond'),type='item',item='minecraft:diamond',consume_items=False)]))
q('forbidden_scroll',3.9,.9,'','开启魔力视野并保持理智高于80。与自己的维度精灵交易，第二项需要三级经验。|让载魔炉主人亲自右击古卷。禁忌技术同时用于聚能塔、奇点核心和星锻。已解锁时不必为主线重复交换。')
act('tower_warning','第一声警报','abyss_mana_tower',4.9,.92,'abyss_mana_tower','保持实际进流超过320 M/s，读数超过40%记录第一次警报。超过75%先疏散，再决定泄压或挑战。')
act('beast','吞噬者降临','collapsed_mana_singularity',4.5,-1.5,'collapsed_mana_singularity','成型聚能塔满压、场内没有同塔首领且冷却结束时迎战吞噬者。亲自取得击杀归属才会留下讨伐记录，拾取战利品走独立判定。')
act('first_lamp','下界第一盏灯','mana_lantern',5.95,-1,'dimensional_mana_prism','下界通电棱镜48格内，给自有魔导灯接晶纤或储池，实际点亮。')
act('first_bud','末地第一株芽','dew_collector',7.93,-1.05,'garden','沿用一对棱镜要先解除旧配对。同时维持两界至少预留200 M/s维护费。在末地已通电棱镜48格内铺设灌溉过的魔法土，培育产魔植物。紧贴集露盏并留出储量，实际收一次魔力。')
act('bloom','世界初醒','world_root',10.9,0,'charged dawn_spark','完成任意一界的孤网试炼后仍要点火。升起第一轮人造太阳，再将下一套设备运往另一界。')
act('nursery','界外试育','vine_culture',11,-2.36,'bloom','复魔后，在当地空闲共生培养罐用一桶水、骨粉和海带各一配1000 mB生长液。主手空培养皿，副手下界用岩浆膏、末地用紫颂果。|罐底正下方或水平两格放自有储池，保持每秒32 M，满60秒空手收两株。')
q('ember_briar',11,-3.85,'nursery','下界以岩浆膏试育。手持右击，获得一分钟抗火并迟滞周围四格视野内的敌怪四秒。每株用一次，冷却三十秒。')
q('blink_vine',12.85,-3.85,'nursery','末地以紫颂果试育。瞄准八格内的平坦地面右击，沿视线折跃。没有合适落点会保留藤蔓。冷却六秒。')
chapter=dict(filename='om_realm',id=uid('chapter'),group='0A48B151D1EC2098',title='&6&l无魔之地 · 人造太阳',order_index=0,icon='tnc:artificial_sun',
    images=[dict(image='tnc:textures/quest/realm.png',x=0.,y=0.,width=34.,height=21.25,rotation=0.)],quests=qs)
ids={q['id'] for q in qs}
assert len(ids)==len(qs)==len({(q['x'],q['y']) for q in qs})
done=set()
while done!=ids:
 ready={q['id'] for q in qs if set(q.get('dependencies',[]))<=done}
 assert ready-done,ids-done
 done.update(ready)
print(len(ids),'quests')
import math
for node in qs:
    for ident in node.get('dependencies',[]):
        source=next(n for n in qs if n['id']==ident)
        x,y=source['x'],source['y']
        a,b=node['x']-x,node['y']-y
        for other in qs:
            if other in (node,source): continue
            t=((other['x']-x)*a+(other['y']-y)*b)/(a*a+b*b)
            if 0<t<1 and math.hypot(x+t*a-other['x'],y+t*b-other['y'])<.58*other['size']:
                raise ValueError((source['title'],node['title'],'穿过',other['title']))
out=json.dumps(chapter,ensure_ascii=False,indent=2)
(pack/'config/ftbquests/quests/chapters/om_realm.snbt').write_text(out,'utf8')
Path('questbook/dawn/four/realm.json').write_text(out,'utf8')
sky(pack,'realm')



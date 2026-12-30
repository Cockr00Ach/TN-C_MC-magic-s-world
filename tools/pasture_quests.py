"""Chapter 3. Leave future milestones and accessories out until implemented."""
from pathlib import Path
import hashlib,json
from workshop_sky import sky
pack=Path('modpack/元素觉醒1.4.3-魔改版-20260915')
lang=json.loads(Path('src/main/resources/assets/tnc/lang/zh_cn.json').read_bytes())
def uid(k):
    return '0'+hashlib.sha256(('om_pasture/'+k).encode()).hexdigest()[:15].upper()
qs=[]
def q(k,x,y,parent,text):
    if k in ('rock_vine','grove_gate','soul_lotus'):text+='|晶纤接入底面或东西两侧的青色接口，顶部留空。'
    name=lang.get('item.tnc.'+k) or lang['block.tnc.'+k]
    qs.append(dict(id=uid(k),icon='tnc:'+k,title=name,x=(x-6)*2.25,y=2.12*y,
        shape='diamond' if k=='pulse_core' else 'circle' if y else 'hexagon',size=1.5 if k=='pulse_core' else 1.0 if y else 1.2,
        dependencies=[uid(d) for d in parent.split()],description=text.split('|'),
        tasks=[dict(id=uid('task/'+k),type='item',item='tnc:'+k,consume_items=False)]))
q('pasture_staff',0,0,'','牧场的第一份收获留给共鸣台。先选一只自己饲养的成年星茸耳兔或镜瓣夜蛾。|用牧务杖选中异兽，再右击集息器。让它在十二格内活动，别把圈舍围得太远。')
q('pasture_cage',0,1,'pasture_staff','两根原木、五锭灵纹铁和一只玻璃瓶制笼。迁往工坊附近后，放出异兽再绑定。已有牧场可以跳过这条支线。')
q('empty_breath_jar',2,-1,'','玻璃与铜锭制成空暖息罐。保留空罐，别在制器前先装满。')
q('resonance_gel',1,-1,'','调和釜直连集露盏，使用两份琥珀灵漆和两份草木魔力丝。集息器和共鸣台各留一份凝胶。')
q('breath_collector',2,0,'pasture_staff empty_breath_jar resonance_gel','三锭灵纹铁围住空暖息罐，下垫共鸣凝胶。绑定后确认是取魔方向，潜行空手右击可以切换。|亲喂后一分钟内让异兽实际产魔。储池已满时先接上耗魔设备，以免没有新流量。')
q('color_target',2,1,'breath_collector','曳彩角羚要走另一条路。绑定色靶，按提示用染料上色，留出眼睛到靶心之间的视线。四秒一轮，耐心观察。')
q('radiant_gold',5,-1,'','载魔炉每锭金消耗180 M，十秒炼成曜纹金。先备三锭拉线，再为共鸣台、锻压机和第一炉脉核预留八锭。')
q('radiant_thread',3,0,'dewgrass_thread breath_collector','三锭曜纹金、一束露丝和一块封魔瓷板做四条霞金晶纤。每秒最多通过32 M，锻压机本体还要用两条。')
q('dewgrass_thread',3,-1,'','从垂露丝草采下露丝。晶纤、线轴各用一束，压一批脉核另备两束。')
q('radiant_basin',4,1,'radiant_thread foldleaf_film','三锭曜纹金、折叶膜和石砖做储池。让异兽慢慢攒足一炉的魔力。普通魔力也能补足总量，但兽息要单独攒够600 M。')
q('foldleaf_film',4,2,'','收集温差折叶的折叶膜，储池用一张，每批脉核另留一张。')
q('dream_humus',6,1,'','将梦腐质与两锭曜纹金、四锭灵纹铁和一份共鸣凝胶送入载魔炉。准备160 M。')
q('beast_resonance_pedestal',6,0,'radiant_thread dream_humus radiant_gold','贴着自己的集息器或色靶放置共鸣台，供给16 M，留空输出格。亲喂成年星茸耳兔、镜瓣夜蛾、曳彩角羚或鸣线蜥，等它在十二格内实际供魔。|第一份馈赠出现时校准完成。取走馈赠不影响后续锻压。鸣线蜥可参与校准，回充储量不计入锻压所需的兽息。')
q('resonant_fleece',7,-2,'','在草原或草甸寻找青角、铜铃的响铃羊。剪下响绒，留住羊群，工坊换线轴时还会用到。')
q('chime_bobbin',7,-1,'resonant_fleece','一根魔法木棍缠上响绒与露丝，得到两枚线轴。锻压机只用一枚。')
q('pulse_press',7,0,'beast_resonance_pedestal chime_bobbin','四锭曜纹金、一枚响绒线轴和两条霞金晶纤制机。让校准过的共鸣台紧贴机器，晶纤接东西两侧或底面。|按顺序往前三格放曜纹金两锭、折叶膜一张、露丝两束。若普通魔力停在1800 M，请检查集息器。回充的鸣线蜥与露鲸储量不能替代兽息。')
q('pulse_core',8,0,'pulse_press','总量2400 M，其中兽息至少600 M。压头落下六次，出炉三枚兽鸣脉核。成品格放不下时会停机，清空后继续。|留两枚给后续跨界研究。此页只检测取得脉核，不收走材料。')
q('gauge_flower',1,1,'pasture_cage','检流尺、露丝、导魔枝各一。右击读出同一工坊的三十秒综合负荷，指针从左向右升高。|每片工坊按世界坐标每32格划分，同一主人的设备合计。40开始预警，100暂停锻压。满池静置不会持续升压。')
q('workshop_spillway',1,2,'gauge_flower','西侧贴主池，东侧贴备用池。高于九成的余量才会转存，每秒最多32 M，受池子带宽和保留量限制。|默认不浪费魔力。潜行空手右击才允许把无法转存的余量散掉。')
q('calm_bed',2,2,'workshop_spillway','纯铁晶、两根导魔枝与魔法土源制成。以花坛为中心留出同层三乘三空地，八格里至少一格放水。|每座抵消24点负荷，每区最多三座。断魔时仍能稳压。')
q('mutant_thorn',7,1,'pulse_press','工坊综合压力首次升至60时，留意锻压机前后的两簇荆棘。须根使锻压减速一半，一分钟后自行枯萎。|用剪刀右击两次，在头五秒内全部剪下可得异变棘刺。打火石可一次清除，但不会留下材料。|不必故意过载。灵质调和釜投入带颚芽培养片、藤筋和共鸣凝胶各一，耗80 M也能制取。')
qs.append(dict(id=uid('hold_line'),title='守住工坊',icon='tnc:thorn_mortar',x=4.5,y=2.12,size=1.14,
    shape='diamond',dependencies=[uid('pulse_press')],description=[
    '两种解法任选其一。守住工坊的最好办法，是让菌丝根本没有机会萌发。',
    '稳压路线 · 在同区浇灌至少一座稳压花坛，让锻压机经晶纤连续三十秒每秒接收至少8 M，压力始终低于40。建议从空机开始。',
    '防守路线 · 非和平难度且允许生物生成时，压力首次跨过85，主人靠近工坊且外围有空地才可能出现孢子寄生兽。它会抬头三秒，锁定原来的方向。侧移躲开扇面，绕后破壳，或让迫击炮打断蓄力。击败来袭者也算完成，等它自行消退不算。'],
    tasks=[dict(id=uid('task/hold_line'),type='advancement',criterion='',advancement='tnc:life_routes/workshop/hold_line')]))
q('shell_nut',6,2,'','夜窗瓠、生纹合金和梦腐质各一。把铁壳坚果种在需要保护的位置前方，潜行空手右击，让面甲朝向你正在看的方向。|48点壳甲抵挡正面敌对弹射物和寄生兽喷吐。断电也能挡。右击喂入至多四份梦腐质，母巢十二格内占一席，停战十秒后消耗一份和8 M修补12点。')
q('guard_nest',9,0,'pulse_core','把母巢放在守线中央，保持供魔。同一主人最多接入四株守卫，先在敌人来路留出一段无遮挡的射界。')
q('thorn_mortar',10,0,'guard_nest pod_bud','空膛仍可射击，每发消耗6 M。手持成品种弹右击装入，潜行空手右击退弹。')
q('lure_pitcher',9,-1,'guard_nest','把花萼种在必经的窄口。自然生成、未被玩家标记或参战的僵尸、骷髅、蜘蛛与苦力怕等进入时，血量高于12则减速，降到12及以下才尝试吞食。|吞食消耗12 M，八秒后空手右击取走掉落物，母巢仍相连时返还3 M。记得清空花萼。')
q('pod_seed',11,0,'thorn_mortar','防雨荚壳中填入梦腐质和小麦种子，得到八枚种胚。留齐一组，再选择一种改造材料。')
q('piercing_seed',11,1,'pod_seed mutant_thorn','八枚种胚围住一根异变荆棘。让炮口沿狭道纵向射击，穿过前敌后还能伤及后方目标。每发8 M。')
q('snaring_seed',12,0,'pod_seed','八枚种胚围住藤筋。用8 M换取两秒迟滞，同一目标有六秒保护期。')
q('spore_film',10,-2,'guard_nest','取两张折叶膜与一份蚀矿蜜露，耗80 M调制。也可在孢子寄生兽露出弱点时将其击败。右击培养罐贴膜，抵挡一次会令试育停顿十秒的孢子喷吐，不改变变异概率。')
q('mist_seed',11,-2,'spore_film pod_seed','用孢膜封住八枚种胚。每发10 M，落点附近留下四秒毒雾。亡灵不受毒雾影响，守墓道时换穿刺种。')
q('flow_fuse',0,2,'gauge_flower','封魔瓷板与防雨荚壳各一。手持种荚右击共鸣锻压机，工坊压力达到58%时，该机停止进魔并保留加工进度。其他设备照常工作。|压力降至30%或更低时，潜行空手右击复位。导通时再次这样操作会拆下种荚。')
def act(k,title,icon,x,y,parent,text):
    q(icon,x,y,parent,text)
    qs[-1].update(id=uid(k),title=title,tasks=[dict(id=uid('task/'+k),type='advancement',criterion='',advancement='tnc:life_routes/workshop/'+k)])
    folder=Path('src/main/resources/data/tnc/advancements/life_routes/workshop')
    (folder/(k+'.json')).write_bytes((folder/'hold_line.json').read_bytes())
q('soul_lotus',8,-1,'pulse_core','镜潭莲种源、两枚纯铁晶、兽鸣脉核和共鸣凝胶在主世界培育命魂莲。四周留出坚固地面和两格净空。潜行空手右击绑定，再按暂停或恢复。')
act('petal','一小时的守候','mirror_lotus_seed',8,-2,'soul_lotus','花心存满12000 M，另备1200 M缓存。每在线秒维持2 M，花区加载且供魔充足时再耗4 M长瓣，至少一小时。右击查看进度。')
act('rescue','归家之光','soul_lotus',8,-3,'petal','可选记录，不必主动冒险。常规生存致命伤消耗命瓣和花心，保留装备回满生命。虚空、玩家战斗、管理清除和封锁试炼不触发。')
q('rock_vine',6,-1,'','两块生纹合金、两束藤筋、铁木绞盘与带颚芽培养片制成。靠矿面放下，侧面放一个单箱。朝开采方向用检流尺预览，潜行调长度，再点确认。')
q('trail_pack',7,-3,'pulse_core','锻压机首槽两锭曜纹金、次槽一枚脉核，第三槽留空。消耗800 M。右击曜纹或星髓储池充能，右击耗魔机器放能。改造根座请用空匣。')
q('root_cell',6,-2,'trail_pack rock_vine','两块封魔瓷板包住远征蓄能匣。插入根座和镐，接通晶纤充至2000 M。潜行空手取出，检流尺可停机。')
act('oreseek','循脉','pure_iron_crystal',5,-2,'root_cell','正前方贴着矿石。沿六面连通同矿追踪，最多48块，每矿24 M，工具等级不足或箱满会暂停。')
act('tunnel','开山','ironwood_winch',6,-3,'root_cell','朝三格宽、三格高的岩壁确认，最长16格。每块4 M，遇矿、液体或不可挖区域停止，石料送往单箱。')
q('grove_gate',8,2,'pulse_core','折光镜一对、术式卷轴与脉核筑门。持铭纹纸回信耗200 M，六十秒内确认报价。潜行右击闭门换客。')
q('moon_resin',8,3,'grove_gate','林庭需要两份余烬陶釉与一匹雾布。备好40 M与空位，八秒内空手右击确认换回两份月光树脂。')
q('moon_sail',7,4,'moon_resin','两份月光树脂封住雾布，以魔法木棍撑帆。离地后右击，借风前冲并缓降五秒。九秒后可再次展开。')
q('spring_leaf',9,3,'grove_gate','石砧工匠收四块封魔瓷板与两缕魔法丝线。素料不要附名，每笔40 M。用簧片右击锻压机装入补缀模。主手受损工具，副手灵纹铁，潜行右击花80 M恢复三分之一耐久。')
q('tide_bead',10,3,'grove_gate','潮庭用潮息珠换一瓶回流露与两张铭纹纸。开门的信纸要另备。右击曜纹储池为珠子充能，潜水时右击花40 M换二十秒水下呼吸。')
act('treaty','三城盟约','grove_gate',9,4,'moon_resin spring_leaf tide_bead','三家各成交一笔，获得盟旗。此后闭门时潜行右击挑选访客。每条商路每人每个游戏日限三笔。')
q('crown_heart',7,3,'mutant_thorn spore_film','清掉锻压机上的荆棘。满压时持孢膜右击，六秒内潜行确认。留在十二格内，避开橙焰，用剪刀分剪南北根须，七秒内持剑右击机台攻击花心。|九十秒内击败母体。将心核交给母巢，潜行持木棍右击一株守卫。十秒内炮击散射、坚果扩防或猪笼草诱敌，冷却两分钟。')
q('crystal_bore',7,2,'mutant_thorn','两块生纹合金、两张导鸣金箔与异变棘刺。穿戴天穹式，副手持枪膛，潜行使用六联晶铳蓄力一秒，首发耗80 M，击开孢壳五秒。')
act('wall','合拢树墙','vine_sinew',5,2,'shell_nut','两颗坚果同高直线间隔两至三格，用藤筋右击结网，接入同一母巢。来敌时每秒4 M，展开五秒拦截孢子。')
act('loot','花萼中的战利品','jaw_sample',9,-2,'lure_pitcher','消化八秒后空手右击收回战利品，背包满时余物仍在花中。')
act('drill','守卫演练','thorn_mortar',10,1,'thorn_mortar','布置测试木桩，持标靶潜行右击母巢切换波次，普通右击花4 M显示可用炮位和预估消耗。演练不发射实弹。')
q('thin_feed',5,-3,'root_cell','手持玻璃瓶右击切换消化模式，再用检流尺开山。每十六块天然岩石凝出一份，记录过人工放置的岩层只装箱。')
q('root_humus',4,-3,'thin_feed','四份稀薄营养液合成一团营养泥。副手拿泥在培养皿投喂主株，每团提供八点养分并耗八点魔力。')
q('pod_bud',10,-1,'guard_nest','四支箭、带颚芽培养片和防雨荚壳，给迫击炮备好荚炮幼芽。')
chapter=dict(filename='om_pasture',id=uid('chapter'),group='0A48B151D1EC2098',title='&6&l兽息与守卫',order_index=0,icon='tnc:pulse_core',
    images=[dict(image='tnc:textures/quest/pasture.png',x=0.,y=0.,width=34.,height=21.25,rotation=0.)],quests=qs)
# Keep the danger branch clear of the forge, the trading gate and the main line.
layout={'hold_line':(6.55,.85),'dream_humus':(5.7,1),'mutant_thorn':(7.45,1.2),
 'crystal_bore':(6.85,2.25),'spore_film':(9.6,1.65),'mist_seed':(11.6,1.9),
 'crown_heart':(7.95,2.15),'piercing_seed':(10.65,.9),'drill':(11,-1),
 'grove_gate':(8.6,2.95),'moon_resin':(7.55,3.35),'moon_sail':(6.55,3.8),
 'spring_leaf':(9.65,3.56),'tide_bead':(10.9,3.15),'treaty':(9,4.25)}
for key,(x,y) in layout.items():
    next(node for node in qs if node['id']==uid(key)).update(x=(x-6)*2.25,y=y*2.12)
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
(pack/'config/ftbquests/quests/chapters/om_pasture.snbt').write_text(out,'utf8')
Path('questbook/dawn/four/pasture.json').write_text(out,'utf8')
sky(pack,'pasture')



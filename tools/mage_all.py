from pathlib import Path as P
import math,re,sys,json,base64,zipfile,html,csv
exec(P('tools/mage_trial.py').read_text('utf8').split('src=(g/')[0].split('nodes=[]')[0])
Q=g/'config/ftbquests/quests/chapters'
ranks='初级 精锐 勇者 王级 圣级 神级 传奇'.split()
rows=list(csv.DictReader((o/'crystals.csv').open(encoding='utf-8-sig')))
def trophy(t):
 r=next(x for x in rows if x['产物']==t or x['实体ID']==t)
 return [r['首领'],r['物品ID'],r['实体ID'],r['委托'],r['说明'],r['配置等级']]
pages=[]
def page(i,title,role,fee,recipe,after):
 global n,e,D
 n=[];e=[];D=dict(i=i,title=title,rank=ranks[i-1],role=role,fee=fee,recipe=recipe,after=after,n=n,e=e);pages.append(D)
def node(x,y,k,title,desc,kind='工序',r=31):
 n.append(dict(x=x,y=y,k=k,title=title,desc=desc,kind=kind,r=r))
 return len(n)-1
def link(a,b):
 assert a!=b;e.append([a,b])
def line(x,y,dx,dy,items,end=None):
 a=None
 for item in items:
  j=node(x,y,*item)
  if a!=None:link(a,j)
  a=j;x+=dx;y+=dy
 if end!=None:link(a,end)
 return a
def drop(x,y,d):
 name,k,key,t,s,lv=trophy(d)
 j=node(x,y,k,d+' ×1',name+' · '+('Lv.'+lv+'《'+t+'》' if lv else '科技事件')+'。'+s+' 击杀记录与掉落分开检查。','战利品',36)
 n[j]['target']=key
 return j
def hunt(x,y,d,site,step):
 j=drop(*{126:(703,308),321:(628,443),514:(644,565),145:(708,301),334:(630,409),125:(715,310),317:(627,448),107:(728,294),273:(638,395),451:(627,503)}[y],d)
 line(x-353,y,208,0,[site,step],j)
 return j
def core(slots):
 i=D['i']
 c=node(840,472,'mana_crystal_'+str(i),D['rank']+'魔力水晶',D['recipe']+'。所有入阵材料各结算一次。','拟制水晶',65)
 for a in slots:link(a,c)
 # Association and crystal converge on the output, not on each other
 lev,rep=[(0,0),(10,100),(16,180),(23,300),(30,450),(36,650),(41,900)][i-1]
 j=line(1540,88,-174,0,[('season_handbook','酒馆委托','优先接本页标出的委托。若未轮换到，先做同级委托积累资历。'),('coin_gold','冒险 Lv.'+str(lev)+' · 声望 '+str(rep),'等级与声望都达标后再申请。金币图标仅作委托标志，不需要缴费。'),('tnc:item/gear/astral_hat_2',D['rank']+' · 协会授衔','向艾琳申请。允许提前准备水晶，持杖不会自动晋升。','职称')])
 out=node(1210,472,*D['after'][0],'阶段成果',47);link(j,out);link(c,out)
 line2=out
 for x,y,it in zip([1400,1550],[472,472],D['after'][1:]):
  k=node(x,y,*it,'战力检验');link(line2,k);line2=k
 if i in (2,4,6,7):
  w=line(1530,750,-155,0,[('arcwood_blank','复用浸魔木坯','原木与魔法丝线各一，载魔炉 20 M 得两坯。'),('arcwood_rod','魔法木棍 ×2','魔导锯台锯一坯得四根。一次只用两根，余下的可留给下一把杖。')])
  link(w,out)
def wand(k,t,p):return ('tnc:item/wands/'+k,t,'拟向莉娅交本阶水晶一枚、魔法木棍两根。'+p+'。沿用现有工费与等待时间，不重复扣晶体内材料。')
def run(x,y,k,t,d):return node(x,y,k,t,d,'入阵材料',37)
book='magic_garden_book';guide='forge_guide';mine='minecraft:item/stone_pickaxe';mapk='minecraft:item/filled_map';comp='minecraft:item/compass_16';dun='dungeon_handbook';scroll='forbidden_scroll';bolt='storm_crystal';lens='energy_saving_crystal'
page(2,'把元素写进纸里','印制元素纹样，再把选定的一系封进晶体。','25 法强','铭纹纸 ×1 ＋ 灵纹铁 ×1 ＋ 主修元素样本 ×4',[
wand('water_wand_2','精良法杖','法强 10 → 25'),(book,'同源术式','保留同一法术、同一附加词和相同距离。'),('trial_chime','风铃复验','换回旧杖与精良杖各施放一次，比较面板与消耗。')])
a=run(695,325,'rune_vellum','铭纹纸 ×1','一批四张。本阶留一张，勇者再用一张。')
p=node(490,242,'mana_pulp_press','纸皮压机','侧面相邻清水。纸皮与旋页丝各一，16 M、四秒压四张铭纹纸。普通纸无法代用。')
link(p,a)
line(100,145,176,0,[(book,'查纸皮原株','按魔植图鉴识别纸皮来源，保留再生株。'),('paper_bark','纸皮 ×1','放入压机第一槽。')],p)
line(100,335,176,0,[('minecraft:block/fern','书页蕨','采集成熟书页蕨。'),('page_fern_fiber','旋页丝 ×1','放入第二槽。')],p)
b=run(635,526,'spirit_iron','灵纹铁 ×1','用来固定纸面纹路。')
line(100,525,163,0,[(mine,'石镐采铁','从矿脉带回粗铁。'),('minecraft:item/iron_ingot','铁锭 ×1','先在熔炉烧成锭。'),(guide,'载魔炉','铁锭注入 60 M。')],b)
c=run(840,686,'minecraft:item/prismarine_shard','主修样本 ×4','示例为水系。按主修取四份同种原料。七条路线可在图上方切换。')
line(102,760,177,0,[(comp,'确定主修','选择与制杖订单一致的元素。'),(mapk,'追踪产地','查看对应元素的采集方式。'),(dun,'取得原料','准备足够四份的原料，优先使用真实掉落。'),(guide,'核对形态','按订单区分碎片、粉末和成品。')],c)
core([a,b,c])
page(3,'三道试炼','三件战利品一同入阵，第一次把水晶用在研习上。','主修二阶','不朽铆心 ×1 ＋ 极寒臼齿 ×1 ＋ 翠庭鳞甲 ×1 ＋ 铭纹纸 ×1 ＋ 共鸣凝胶 ×1',[(book,'二阶研习','保留精良杖。用勇者晶体开启主修二阶研习，仍检查亲和力与已学前置。'),('tnc:item/wands/water_wand_2','装配二阶术','在魔法石中配入一个已学二阶术。'),(bolt,'施放二阶术','以一次服务器确认的成功施法收尾，不要求语音。')])
a=hunt(488,126,'不朽铆心',(comp,'锻铁密室','主世界寻找锻铁密室。'),('minecraft:item/iron_sword','绕背','等重击落空，从背后攻击。'))
b=hunt(488,321,'极寒臼齿',('minecraft:item/snowball','雪原','找沉睡的霜喉。'),('minecraft:item/bow','霜喉','吸气前向侧面移动，留出撤退空间。'))
c=hunt(488,514,'翠庭鳞甲',('minecraft:item/diamond','进入暮色森林','先开通暮色森林的入口。'),(mapk,'纳迦庭院','击败纳迦，留下通往巫妖塔的进度。'))
d=run(740,649,'resonance_gel','共鸣凝胶 ×1','琥珀灵漆、草木魔力丝各二。集露盏直送 240 M，得四份。')
line(109,693,164,0,[('verdant_branch','导魔枝','剥离一枝出三份琥珀灵漆。'),('amber_varnish','琥珀灵漆 ×2','留下两份供调和。')])
line(109,844,164,0,[('mist_cotton_fiber','雾棉纤维 ×2','进入魔力剥离台。'),('botanical_mana_filament','草木魔力丝 ×2','消耗 30 M，不能用首杖丝线代替。')])
u=node(489,760,'mana_workshop_book','灵质调和釜','接集露盏直供，调成共鸣凝胶。');link(d+2,u);link(d+4,u);link(u,d)
f=run(955,649,'rune_vellum','铭纹纸 ×1','取精锐阶段留存的铭纹纸，负责承载三项试炼。')
core([a,b,c,d,f])
page(4,'三重晶格','旧塔的王冠、洞窟的巨蟹、迷宫的信仰。','45 法强','暮光王冠 ×1 ＋ 紫晶螯尖 ×1 ＋ 信仰精华 ×1 ＋ 纯铁晶 ×3',[wand('fire_wand_3','王级法杖','法强 25 → 45'),(book,'主修三阶','主修开放三阶，旁系最多二阶，继续受亲和力限制。'),(bolt,'破盾练习','使用一项三阶术命中敌人，验证伤害和魔力储备。')])
a=hunt(508,145,'暮光王冠',(mapk,'纳迦战果','沿用勇者的纳迦战绩，不再击杀。'),(dun,'巫妖塔','反弹可反弹的弹体，逐层破盾。'))
b=hunt(508,334,'紫晶螯尖',('minecraft:item/amethyst_shard','紫水晶巢穴','找主世界的紫水晶巨蟹巢穴。'),('minecraft:item/iron_sword','钳击破绽','横移避开巨钳，收招时再攻击。'))
c=run(629,534,'faith_essence','信仰精华 ×1','九枚信仰碎片填满工作台。')
line(112,532,176,0,[(comp,'教团迷宫','进入迷宫寻找教团物资。'),(scroll,'搜寻补给','探索支路，留意补给箱。'),('faith_part','信仰碎片 ×9','保留九枚，合成精华。')],c)
d=run(786,681,'pure_iron_crystal','纯铁晶 ×3','地热猪笼草下垫岩浆块，侧边清水。湿铁砂三份配蜜露一份，常规 48 M。')
line(112,707,184,0,[('minecraft:item/raw_iron','粗铁 ×2','保留粗矿，不熔炼。'),('wet_iron_grit','裂颚粉碎机','原颚消耗 24 M，得三份湿铁砂。')])
line(112,852,184,0,[('hearth_pepper_fruit','暖椒果与蜜粉','调和釜加一瓶水。'),('ore_dew','蚀矿蜜露','20 M 调出四份，纯化只用一份。')])
u=node(509,776,'mana_workshop_book','地热猪笼草','检查地热和水源，放入两路原料。');link(d+2,u);link(d+4,u);link(u,d)
core([a,b,c,d])
page(5,'海火同炉','跨过深海与下界，把两种相反的力量压进兽息晶格。','主修四阶','熔炉脊板 ×1 ＋ 海渊吸盘 ×1 ＋ 兽鸣脉核 ×1 ＋ 折叶膜 ×1',[(book,'四阶研习','用圣级晶体完成四阶研习。保留王杖，旁系最多三阶。'),(lens,'法力准备','在安全区预留足够魔力，装配新术。'),(bolt,'四阶实战','成功释放已学的主修四阶术。')])
a=hunt(500,125,'熔炉脊板',('minecraft:item/flint_and_steel','下界','带抗火补给，标记折返点。'),(mapk,'魂黑熔炉','避开熔岩，挑战下界合金巨兽。'))
b=hunt(500,317,'海渊吸盘',('minecraft:item/oak_boat','深海航行','主世界深海寻找巨怪船。'),('minecraft:item/fire_charge','船上火炮','登甲板收集炮弹，使用火炮对抗克拉肯。'))
c=run(638,541,'pulse_core','兽鸣脉核 ×1','两锭曜纹金、一张折叶膜、两束露丝。锻压机累计 2400 M，其中兽息至少 600 M。六次落锤产三枚，取一枚入阵。')
line(93,523,164,0,[('pasture_book','饲养成年异兽','选自己饲养的成年星茸耳兔或镜瓣夜蛾。夜蛾还能为传奇留鳞。'),('mana_workshop_book','集息器','绑定成年异兽并切换到取魔方向。'),('pulse_press','共鸣锻压机','紧贴校准共鸣台，晶纤接东西两面，等兽息达标。')],c)
line(93,701,164,0,[('minecraft:item/gold_ingot','金锭 ×2','载魔炉每锭注入 180 M。'),('radiant_gold','曜纹金 ×2','放入锻压机第一槽。')],9)
f=run(860,686,'foldleaf_film','折叶膜 ×1','额外保留一张做晶衣。不得把锻压机用过的那张再计一次。')
n[9].update(x=510,y=604);n[6].update(x=659,y=591)
line(240,842,164,0,[('dewgrass_thread','露丝 ×2','采收垂露丝草，送入锻压机第三槽。')],9)
v0=line(440,853,158,0,[(book,'温差折叶','收获两张折叶膜，一张入锻压机，一张入阵。'),('foldleaf_film','折叶膜 ×2','先分出锻压需要的一张。')],f)
link(v0,9)
core([a,b,c,f])
page(6,'过载的昼夜','冷热两极与失控的魔力，汇入第一根传说杖。','70 法强','焚天烙心 ×1 ＋ 白霜源晶 ×1 ＋ 星渊胃石 ×1 ＋ 星髓晶 ×1 ＋ 昼夜透镜 ×1',[wand('light_wand_4','传说法杖','法强 45 → 70'),(book,'主修五阶','主修开放五阶研习，旁系最多四阶。'),(bolt,'承载校验','传说杖按现有说明承载四阶，不用尚不可释放的术卡住本章。')])
a=hunt(492,107,'焚天烙心',(mapk,'下界燃烧竞技场','搜寻守卫保护的燃烧余烬。'),('minecraft:item/blaze_powder','火之祭坛','在顶层祭坛使用余烬唤醒焰魔。'))
b=hunt(492,273,'白霜源晶',('minecraft:item/snowball','雪原剧情','沿原模组剧情到霜星场地。具体触发条件须试玩确认。'),('minecraft:item/iron_sword','霜星','准备抗寒和恢复补给。确认击杀的是霜星。'))
c=hunt(492,451,'星渊胃石',('mana_workshop_book','独立试验塔','接入深渊聚能塔，务必远离生活工坊。'),('energy_saving_crystal','过载事件','持续超过 320 M/s，读数到 100 后挑战魔力吞噬者。坍缩奇点留给复魔。'))
d=run(679,626,'star_marrow','星髓晶 ×1','一枚进本阶晶体，预留八枚供下一阶锻造。')
line(98,625,162,0,[('minecraft:item/diamond','钻石','每颗对应一枚星髓晶。'),(guide,'载魔炉','600 M、十六秒炼成一枚。'),('star_marrow','分库存放','预留传奇杖心材料，避免重复采矿。')],d)
f=run(939,662,'eclipse_lens','昼夜透镜 ×1','折叶膜、昼夜砂、琥珀灵漆、曜纹金各一。载魔炉 120 M 得两面。')
line(98,831,153,0,[(book,'昼夜砂穗','在主世界种下。'),('minecraft:item/clock_00','昼夜周期','白昼与黑夜各经历 60 秒。'),('cycle_sandgrain','昼夜砂','成熟后收取砂粒。'),('foldleaf_film','膜与灵漆','从圣级牧场取折叶膜，导魔枝剥离灵漆。'),('radiant_gold','金框','一锭曜纹金与前三样材料一起炼制。')],f)
core([a,b,c,d,f])
page(7,'七印归一','七场独立胜利，留下七道刻印。天界水母负责稳住晶体外壳。','100 法强','七首领本人参战记录全齐 ＋ 魔·棱晶 ×1 ＋ 星海浮珠 ×1 ＋ 镜鳞 ×4 ＋ 星界杖心 ×1',[wand('dark_wand_5','神杖','法强 70 → 100'),(scroll,'五阶装配','检查主修亲和与已学五阶术，神杖不自动授予法术。'),(bolt,'领域实战','用自己的主修五阶术完成一次有效施法，记录为传奇终点。')])
seven=[
('flame_titan','烬日熔炉','非和平难度，右击焚日祭坛。','fire'),
('water_leviathan','水系战场','tnc:water_arena 的中央水下区域。','water'),
('dark_mage','黑魔法师本体','分身不计。未核实正常生存入口，实装前必须补通。','dark'),
('apollo','哥特大教堂','接近结构，在已加载的内部落脚点寻找阿波罗。','light'),
('yan_dark','晦雷祭界','右击祭坛唤醒公孙衍，序章演员不计。','lightning'),
('stone_lancer','磐岳战阵','《岩枪指向山口》对应岩枪古像。具体入场道具待核。','earth'),
('canglan_warlord','风系战场','tnc:wind_arena 中央平台。《风暴后的第二把长枪》必须打完最终相。','wind')]
hub=run(620,427,'kubejs:war_magic_prism','七道刻印 ＋ 魔·棱晶 ×1','每位首领都须真实参战并取胜。拟按玩家和实体类型分别记录，重复击杀不补别的印记。现有掉落每次两枚，七战只扣一枚，其他留作团队资源。')
for idx,(key,site,detail,el) in enumerate(seven):
 name,_,target,_,_,_=trophy('tnc:'+key)
 x=320+abs(3-idx)*33
 j=node(x,103+104*idx,'tnc:item/wands/'+el+'_wand_5',name,site+'。'+detail+' 图标为对应元素杖，判定为首领战绩。','独立战绩',32)
 n[j]['target']=target
 k=node(77+abs(3-idx)*26,103+104*idx,[guide,'minecraft:item/heart_of_the_sea',scroll,'minecraft:block/sunflower_front',bolt,'minecraft:block/pointed_dripstone_up_tip','minecraft:item/feather'][idx],site,detail,'场地')
 link(k,j);link(j,hub)
a=drop(849,269,'星海浮珠')
line(532,88,182,0,[('minecraft:item/ender_eye','末地高地','备好远程武器，在末地高地寻找悬空虫洞。'),(comp,'穿过虫洞','首人进入十秒后关闭。集合后进入，攻击小水母显出真身。')],a)
b=run(690,635,'mirror_scale','镜鳞 ×4','喂养镜瓣夜蛾并收集四片镜鳞。浮珠和镜鳞都要交。')
line(406,818,149,0,[('pasture_book','镜瓣夜蛾','从圣级牧场继续饲养。'),('star_dew_fruit','喂养与收鳞','按异兽手册喂养，图标仅指饲育。')],b)
c=run(955,654,'astral_wand_core','星界杖心 ×1','主线要求完成锻造。已有精灵契约可以补发成品，不取代锻造战绩。')
line(748,851,147,0,[('minecraft:item/bone','凋灵试场','三颗凋灵骷髅头与四块灵魂沙。远离住宅召唤凋灵。'),('minecraft:item/nether_star','下界之星 ×1','只给杖心使用，订单不再另扣。'),(guide,'星界锻造','星髓晶八枚、暗影魔力结晶四枚、下界之星一颗，载魔炉消耗 1000 M。')],c)
line(1360,870,-158,0,[('star_marrow','星髓晶 ×8','取神级阶段预留的八枚。'),('shadow_mana_crystal','暗影魔力结晶 ×4','四枚结晶和八枚星髓晶一起送炉。')],len(n)-1)
link(len(n)-2,len(n)-3)
e.remove([len(n)-2,len(n)-1]);n[-2].update(x=1230,y=719);n[-1].update(x=1230,y=870)
core([hub,a,b,c])
elements=[('水','海晶碎片','守卫者','prismarine_shard'),('火','烈焰粉','下界要塞 · 烈焰棒研粉','blaze_powder'),('雷','紫水晶碎片','紫晶洞 · 成熟晶簇','amethyst_shard'),('风','羽毛','养鸡','feather'),('土','下界石英','下界石英矿','quartz'),('光','荧石粉','下界荧石','glowstone_dust'),('暗','末影珍珠','末影人','ender_pearl')]
def art(k):
 if k in ['page_fern_fiber','dewgrass_thread']:
  color='#f7da9b' if k=='page_fern_fiber' else '#5be5c7'
  return '<g transform="rotate(32)" stroke="#111226" stroke-width="2"><path fill="'+color+'" d="M-8-21Q-20-13-6 2L-12 21L-2 17L3 22L11 16L6 0Q20-22-8-21Z"/><path stroke="#fffbdc" fill="none" d="M-3 15Q6-14-4-16Q-12-14-2-1M5 16L2 2L8-13"/><path fill="#b66d2c" d="M-10-4H10V4H-10Z"/><path stroke="#ffe18c" d="M-8-1H8"/></g>'
 if k=='foldleaf_film':return '<path fill="#13665a" stroke="#bffae1" stroke-width="2" d="M-20 13Q-20-12 18-19Q24 14-12 17Z"/><path fill="#61d4b4" d="M-15 13L17-17L6 5Z"/><path stroke="#fff6a8" stroke-width="2" fill="none" d="M-21 21L15-14M-11 10L-9-4M-2 2L11 1M-11 10L5 10"/><circle cx="9" cy="-10" r="4" fill="#dbffff"/>'
 if k=='cycle_sandgrain':return ''.join(f'<path transform="translate({x} {y})" fill="#dc8623" stroke="#552214" d="M-8 1L-4-7L5-6L8 1L2 7L-6 6Z"/><path transform="translate({x} {y})" fill="#fff29d" d="M-7 0L-3-6L5-5L0 1Z"/>' for x,y in [(1,-12),(-7,-2),(8,-2),(-14,9),(1,10),(15,9)])
 if k.startswith('kubejs:'):b=(g/'kubejs/assets/kubejs/textures/item'/(k.split(':')[1]+'.png')).read_bytes()
 elif k.startswith('faith_'):b=zipfile.ZipFile(next((g/'mods').glob('cultofazazel*.jar'))).read('assets/netherman/textures/item/'+k+'.png')
 else:return icon(k)
 w,h=Image.open(io.BytesIO(b)).size
 return f'<svg x="-24" y="-24" width="48" height="48" viewBox="0 0 {w} {w}" overflow="hidden"><image width="{w}" height="{h}" href="{url(b)}"/></svg>'
keys=sorted({t['k'] for d in pages for t in d['n']}|{'minecraft:item/'+i[-1] for i in elements})
keys+=['tnc:item/wands/'+el+'_wand_2' for el in 'water fire lightning wind earth light dark'.split()]
assets={k:art(k) for k in keys}
for d in pages:
 n,e=d['n'],d['e']
 assert len(e)==len(set(map(tuple,e)))
 todo=set(range(len(n)));seen=set()
 while todo:
  ready={j for j in todo if all(i in seen for i,b in e if b==j)}
  assert ready
  todo-=ready;seen|=ready
 assert set(range(len(n)))-{i for i,j in e}=={next(i for i,t in enumerate(n) if t['x']==1550)}
 for i,t in enumerate(n):
  for u in n[:i]:assert math.hypot(t['x']-u['x'],t['y']-u['y'])>t['r']+u['r']+5
 print(d['rank'],len(n),len(e))
(o/'routes.json').write_text(json.dumps(dict(pages=pages,elements=elements),ensure_ascii=False,indent=1),'utf8')
s=r"""<!doctype html><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><title>凝晶之路 · Origin Miracle</title>
<style>*{box-sizing:border-box}body{background:#080f1e;color:#d9e4ea;max-width:1420px;margin:auto;padding:2vw;font:16px/1.7 system-ui}a,button{color:#93d7db;background:none;border:0;font:inherit;text-decoration:none;cursor:pointer;padding:7px 12px}nav{display:flex;flex-wrap:wrap;border-bottom:1px solid #34465b}nav a:last-child{margin-left:auto}.on,button:hover,a:hover{color:#ffdb92;background:#233042}h1,h2,b{color:#ffda98;font-family:serif}h1{margin:.6em 0 .1em}small{color:#89b6c9;letter-spacing:2px}#graph{width:100%;display:block;margin-top:15px}g[tabindex]{cursor:pointer;outline:none}g[tabindex]:hover circle,g:focus circle,.lit circle{stroke:white;stroke-width:3}image{image-rendering:pixelated}#panel{position:sticky;bottom:0;background:#101f33f7;padding:14px;border-top:1px solid #cca55e;z-index:1}#list{display:grid;grid-template-columns:repeat(auto-fit,minmax(290px,1fr));gap:12px}article{border-top:1px solid #34465b;padding:12px;color:#b8c9da}article svg{float:left;margin-right:12px}article button{padding:0}code{display:block;font-size:12px;overflow-wrap:anywhere;color:#91b4bd}.shot{padding:0;max-width:none;overflow:hidden}.shot>*:not(#graph){display:none}.shot #graph{margin:0}</style>
<small>ORIGIN MIRACLE　 /　凝晶之路　·　编排审阅</small><nav></nav><header></header><div id="elem"></div>
<svg id="graph" viewBox="0 0 1680 945"><defs><radialGradient id="bg"><stop stop-color="#364260"/><stop offset="1" stop-color="#0a1021"/></radialGradient></defs><image id="sky" style="image-rendering:auto" width="1680" height="945" href="__SKY__"/><g id="scene"></g></svg><div id="panel"></div>
<p>点图标看工序，左右键换章。金线通往凝晶与职称成果，青线串起准备步骤。图标可代表地点与动作，实际要求以文字为准。各章承接上章成果，所有列出的首领都要打，委托轮换不阻断战绩。以下为拟议流程，未写入游戏。</p>
<h2>逐项核对</h2><div id="list"></div>
<script>const pages=PAGES,assets=ART,types=TYPES,$=id=>document.getElementById(id),shot=+new URLSearchParams(location.search).get('shot');if(shot)document.body.className='shot';
let m;
function draw(el=0){
m=shot||Number(location.hash.slice(2))||2;if(m<2||m>7)m=2;
let p=structuredClone(pages[m-2]),{n,e}=p;
document.querySelector('nav').innerHTML='<a href="M1.html">01 初级</a>'+pages.map(q=>'<a class="'+(q.i==m?'on':'')+'" href="#m'+q.i+'">0'+q.i+' '+q.rank+'</a>').join('')+'<a href="crystals.html#pool">首领库 ↗</a>';
$('elem').innerHTML='';
if(m==2){let [a,b,c,k]=types[el],t=n.find(t=>t.title=='主修样本 ×4');t.k='minecraft:item/'+k;t.title=b+' ×4';t.desc=c+'。按主修准备四份。';p.recipe=p.recipe.replace('主修元素样本',b);n.find(t=>t.title=='追踪产地').desc=c;n.find(t=>t.title=='精良法杖').k='tnc:item/wands/'+['water','fire','lightning','wind','earth','light','dark'][el]+'_wand_2';$('elem').innerHTML='主修 '+types.map(([a],i)=>'<button class="'+(i==el?'on':'')+'" onclick="draw('+i+')">'+a+'</button>').join('')+'　'+c}
document.querySelector('header').innerHTML='<h1>'+p.rank+' · '+p.title+'　<small>'+p.fee+'</small></h1>'+p.role+'<br><b>'+p.recipe+'</b>';
$('sky').style.filter='hue-rotate('+[0,-22,20,-42,12,35][m-2]+'deg)';
let edges=e.map(([i,j],h)=>{let a=n[i],b=n[j],l=Math.hypot(b.x-a.x,b.y-a.y),deg=Math.atan2(b.y-a.y,b.x-a.x)*180/Math.PI,c=b.r>40?'#ffcf81':'#87dae0';return '<g id="l'+h+'" opacity=".8" transform="translate('+a.x+' '+a.y+') rotate('+deg+')"><path stroke="'+c+'" stroke-width="3" stroke-dasharray="9 6" d="M'+(a.r+4)+' 0 H'+(l-b.r-10)+'"/><path fill="'+c+'" transform="translate('+(l-b.r-5)+' 0)" d="M0 0L-13 -7L-10 0L-13 7Z"/></g>'}).join('');
$('scene').innerHTML=edges+n.map(({x,y,k,r,title,target},i)=>{let c=r>=36?'#fbd48c':target?'#ecad80':'#94d5de';return '<g tabindex="0" id="t'+i+'" transform="translate('+x+' '+y+')" onfocus="detail('+i+')" onclick="detail('+i+')"><title>'+title+'</title><circle r="'+r+'" fill="url(#bg)" stroke="'+c+'" stroke-width="2.5"/><circle r="'+(r-5)+'" fill="none" stroke="'+c+'" opacity=".45"/><g transform="scale('+r/38+')">'+assets[k]+'</g></g>'}).join('');
window.detail=i=>{let t=n[i];$('panel').innerHTML='<b>'+t.title+'</b>　'+t.desc+'<br>前置　'+(e.filter(a=>a[1]==i).map(([a])=>'<button onclick="detail('+a+')">'+n[a].title+'</button>').join('')||'本章起点');n.forEach((_,j)=>$('t'+j).classList.toggle('lit',j==i));e.forEach((pair,j)=>$('l'+j).style.opacity=pair.includes(i)?1:.66)};
$('list').innerHTML=n.map((t,i)=>'<article><svg width="48" height="48" viewBox="-26 -26 52 52">'+assets[t.k]+'</svg><small>'+t.kind+'</small><br><button onclick="detail('+i+');document.getElementById(&quot;graph&quot;).scrollIntoView()">'+t.title+'</button><p>'+t.desc+'</p><code>'+(t.target||'')+'</code></article>').join('');
detail(n.findIndex(t=>t.r==65))}
onhashchange=()=>draw();onkeydown=e=>{if(['ArrowLeft','ArrowRight'].includes(e.key))location.hash='m'+Math.min(7,Math.max(2,m+(e.key=='ArrowRight'?1:-1)))};draw()</script>"""
(o/'index.html').write_text(s.replace('PAGES',json.dumps(pages,ensure_ascii=False)).replace('ART',json.dumps(assets)).replace('TYPES',json.dumps(elements,ensure_ascii=False)).replace('__SKY__',url(tex('tnc:quest/dawn/forge'))),'utf8')

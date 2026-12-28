from pathlib import Path
import base64,json,csv,math
from PIL import Image,ImageDraw
base=Path('questbook/dawn');out=base/'renewal';art=out/'icons';art.mkdir(parents=True,exist_ok=True)
def get(f):return json.JSONDecoder().raw_decode((base/f).read_text(encoding='utf8').split('const [pages,items,bio]=')[1])[0]
_,I,B=get('workshop.html');_,V,_=get('craft/index.html')
old={k:v[1] for k,v in I.items()}
for k in set(V)-set(I):I[k]=V[k]
def icon(k,form,p):
 im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
 dark='#161529';g='#e99536';h='#fff0ae';b='#783835'
 c,l,s=[('#13bda1','#cdffe4','#124951'),('#4499f4','#d8ffff','#273472'),('#ad64ee','#fff1ff','#462973'),('#f5533e','#ffed93','#7b1931'),('#eab44d','#fffdd6','#8a4829')][int(p)]
 def P(coords,col):d.polygon(coords,col,dark)
 def L(a,col,w=1):d.line(a,col,w)
 def E(x,y,r,q,col,o=dark):d.ellipse((x-r,y-q,x+r,y+q),col,o)
 def G(x,y,r):
  P([(x-r,y),(x,y-r-1),(x+r,y),(x,y+r+1)],s)
  P([(x-r,y),(x,y-r-1),(x+r,y),(x,y+r-2)],c);L([(x-r+1,y),(x,y-r)],l);L([(x,y-1),(x,y+1)],l)
 def rod(x,y,z,u):
  for w,col in [(6,dark),(4,b),(2,g),(1,h)]:L([(x,y),(z,u)],col,w)
 def foot():
  for y,col in [(26,dark),(24,g),(23,s)]:P([(4,y-2),(15,y-6),(28,y-2),(28,y+1),(16,y+5),(4,y+1)],col)
 if form in ('spool','coil'):
  for y in [24,22]:E(15,y,11,4,g if y==22 else b)
  for y in range(21,8,-2):E(15,y,8,4,s,c)
  E(15,8,11,5,g);E(15,7,9,4,h);E(15,7,5,2,s)
  L([(8,14),(17,19),(26,18),(29,25)],l);G(16,16,3)
 if form in ('ingot','plate'):
  for a in [6,2]:
   P([(3,13+a),(17,5+a),(28,10+a),(28,15+a),(14,23+a),(3,18+a)],s)
   P([(3,13+a),(17,5+a),(28,10+a),(14,18+a)],c)
   L([(4,13+a),(14,17+a),(27,10+a)],l)
   L([(13,17+a),(13,22+a)],g,2)
  G(16,13,4)
 if form=='wand':
  rod(4,27,22,9);L([(6,26),(19,13)],c)
  P([(13,6),(20,13),(29,11),(21,18),(14,14)],g);G(21,8,6)
 if form in ('tank','still','mill','tower'):
  foot()
  for x in [7,24]:rod(x,22,x,9)
  d.rectangle((10,6,21,22),s,dark);E(15,19,5,3,c);L([(11,9),(11,18)],l)
  E(15,7,10,4,g);E(15,6,7,3,s,h);G(15,14,4)
  if form=='tower':G(15,6,5);L([(3,22),(3,9),(8,5)],c)
  if form=='mill':rod(5,19,24,11);G(15,15,4)
  if form=='still':L([(17,5),(24,3),(29,8),(29,15)],h,2);G(28,18,2)
 if form in ('orb','sun','gate'):
  if form=='sun':
   for i in range(8):
    a=i*math.pi/4;L([(16,16),(16+15*math.cos(a),16+15*math.sin(a))],g,2)
  if form=='gate':foot()
  E(16,15,12,12,b);E(16,14,11,11,g,h);E(16,14,9,9,s)
  E(16,14,7,7,c);E(18,12,6,6,s,s);G(16,14,4)
  for x,y in [(5,14),(27,14),(16,25)]:G(x,y,2)
 if form=='armor':
  for x in [3,19]:P([(x,6),(x+7,4),(x+10,11),(x+7,16),(x-2,13)],c)
  P([(7,6),(16,11),(25,6),(23,25),(16,29),(9,25)],s)
  for y in [13,18,22]:L([(9,y),(16,y+4),(23,y)],g,2)
  G(16,15,5)
 if form=='gun':
  rod(10,17,12,27);rod(5,20,26,6);rod(8,22,28,9)
  P([(3,14),(14,8),(21,16),(8,24)],s);G(11,16,5);L([(17,13),(27,6)],l,2)
 if form=='flower':
  L([(15,28),(15,14)],'#77b942',3)
  for x in [3,27]:P([(15,27),(x,18),(x,24)],'#78c444')
  for i in range(5):
   a=i*math.pi*2/5;E(round(15+8*math.cos(a)),round(12+7*math.sin(a)),5,5,c)
  G(15,12,5)
 if form=='shield':
  P([(4,7),(16,2),(28,7),(25,21),(16,30),(7,21)],g)
  P([(6,9),(16,5),(26,9),(23,20),(16,27),(9,20)],s);G(16,15,7)
 L([(4,4),(4,8)],l);L([(2,6),(6,6)],h)
 path=art/(k+'.png');im.save(path);return base64.b64encode(path.read_bytes()).decode()
def add(k,n,pic,r,a):
 if pic=='crystal':data=base64.b64encode(Path('src/main/resources/assets/tnc/textures/item/mana_crystal_1.png').read_bytes()).decode()
 else:data=icon(k,pic[:-1],pic[-1])
 I[k]=[n,r,a,data,[0,0]]
def edit(k,r,a):I[k][1:3]=[r,a]
add('thread','魔法丝线','spool1','载魔炉 · 铜锭 1 + 紫水晶碎片 1 → 8 束 ｜ 40 M','铜作导体，碎晶熔入细丝。两束做首杖，另六束留给下章。')
add('tile','封魔瓷板','plate0','载魔炉 · 耐火炉砖 1 + 黏土球 2 → 6 块 ｜ 30 M','搭完炉余下的一块砖刚好入炉。锯台用一块，余量做集露盏、线路和池底。')
add('blank','浸魔木坯','ingot4','载魔炉 · 原木 1 + 魔法丝线 1 → 2 坯 ｜ 20 M','首章不采样、不种田。烧出两块木坯，先锯一块，另一块留到扩建。')
add('crystal','初级魔力水晶','crystal','Self 首份制杖赠礼','提案保留水晶和两铁，普通木棍换成原木。水晶只在莉娅制杖时扣除。补领或再制来源待确认，不能绑定唯一赠礼进度。')
add('rank','初级魔法师','shield1','协会登记 · 初级资格','沿用协会职称判定。资格与材料可并行取得，莉娅交付时合流。')
add('wand','初级法杖','wand0','莉娅 · 魔法木棍 2 + 铁锭 2 + 初级魔力水晶 1 + 魔法丝线 2','首章终点。对应现有冒险者法杖，保留元素选择。同步调整 Self、莉娅、材料提示与任务判定，旧杖持有者直接认可。')
edit('mana_sawmill','灵纹铁 3 + 铁斧 1 + 封魔瓷板 1','空手手注。普通原木仍可锯板；浸魔木坯切成杖材，按输入区分，首章不用植物。')
edit('arcwood_rod','锯台 · 浸魔木坯 1 → 4 根 ｜ 12 M','两根做杖，余下两根供剥离台与压机。无需再用导魔枝锯棍。')
edit('spirit_iron','载魔炉 · 铁锭 1 → 灵纹铁 1 ｜ 60 M','备三枚给锯台。炉口每次最多注入 25 M。首章加工合计 282 M，分次恢复，无需一次攒满。')
edit('iron_ingot','首轮备铁 8 锭，含 Self 的 2 锭','三锭炼灵纹铁、三锭做铁斧、两锭留给莉娅。另备铜锭两枚、紫水晶碎片五枚，红砖与圆石各十，另备熔炉、黏土球两颗、原木和斧柄。')
edit('dew_collector','灵纹铁 3 + 绿脉枝种子 1 + 封魔瓷板 1','贴根放置，同一所有者。3×3×3 收集，每秒最多 4 M。第一次采到两粒，一粒制盏，一粒种下。')
edit('mana_thread','灵纹铁 2 + 魔法丝线 2 + 封魔瓷板 1 → 4 段','每秒 8 M。盏 → 晶纤 → 浅魔池 → 晶纤 → 工坊。先验证池子会涨，再接负载。')
edit('mana_basin','灵纹铁 3 + 黏土球 1 + 封魔瓷板 1','容量 1000 M。先积攒至少 15 M 再剪枝。剪下的两根导魔枝，一根剥离、一根留作备用。')
edit('mana_extractor','灵纹铁 3 + 紫水晶碎片 1 + 魔法木棍 1','用首章余下的木棍造。导魔枝制漆，雾棉、旋页丝或帆纤维可剥出草木魔力丝。')
edit('mana_pulp_press','灵纹铁 3 + 旋页丝 1 + 魔法木棍 1','紧贴清水。旋页蕨取两份丝，一份装机，一份压纸。')
edit('amber_varnish','剥离台 · 导魔枝 1 → 3 份 ｜ 15 M','一份封卷，两份合成共鸣介质。')
edit('rune_vellum','纸皮压机 · 墨信树纸皮 1 + 旋页丝 1 → 4 张 ｜ 16 M','两张合卷，余下可另制卷轴给研究分支。')
edit('pattern_scroll','铭纹纸 2 + 琥珀灵漆 1 + 露丝 1 → 2 卷','一卷制作调和釜，另一卷留给高阶装备。垂露丝草产露丝。')
add('vat','灵质调和釜','still0','灵纹铁 3 + 术式卷轴 1 + 封魔瓷板 1','接浅魔池。将植物魔力凝结为稳定介质，同时服务药剂、培养和兽场。')
add('gel','共鸣凝胶','orb0','调和釜 · 琥珀灵漆 2 + 草木魔力丝 2 → 4 份 ｜ 240 M，累计植物来源 240 M','只统计本批真实植物输入，允许断续积累。两份留给三阶设备，余下两份各试一门学科。若误用可重做。')
add('pot','药性分馏器','still2','共鸣凝胶 1 + 元素引火桩 1 + 玻璃瓶 2','药学选修。分离现有药锅产物的药性，先试续魔，不强制完成才能养兽。')
add('tonic','回流露','orb2','分馏器 · 续魔药 1 + 露丝 1 ｜ 80 M','提案效果为十秒分段恢复 60 M，同类不叠加。无魔区仍可携带使用，不能回灌工坊刷魔。')
add('culture','魔植培养皿','tank0','共鸣凝胶 1 + 玻璃 4 + 灵纹铁 2','战植研究入口。母株保留，取两个样本试育。同种走进化，异种按兼容表杂交，额外刺激剂才进入变异。')
add('vine','狂化魔藤','flower3','培养皿 · 藤蔓样本 + 荆棘样本 ｜ 400 M','候选杂交实例。命中后缠住第一名目标，连续甩击消耗养分。样本注册与品系规则留给魔植线，不作为本线门槛。')
edit('breath_collector','灵纹铁 3 + 空暖息罐 1 + 共鸣凝胶 1','牧务杖先选自家异兽再绑定，距离十二格内，确认采集方向。先喂食，再看入流。')
edit('chime_bobbin','魔法木棍 1 + 响铃羊的响绒 1 + 露丝 1 → 2','用于共鸣锻压机与战斗护腕。初次养羊不用线轴。')
edit('beast_resonance_pedestal','载魔炉 · 曜纹金 2 + 灵纹铁 4 + 梦腐质 1 + 共鸣凝胶 1 ｜ 160 M','贴集息器或色靶，亲喂后等实际产魔。凝结成功记录一次校准，可反复使用，不消耗唯一产物。')
add('press','共鸣锻压机','mill3','曜纹金 4 + 响绒线轴 1 + 霞金导魔晶纤 2','相邻已校准的灵兽共鸣台。输入上限 32 M/s，先蓄后压，允许小牧场慢慢完成。')
add('core','兽鸣脉核','orb3','锻压机 · 曜纹金 2 + 折叶膜 1 + 露丝 2 → 3 枚 ｜ 2400 M，其中兽源至少 600 M','按实际来源扣账。先锁存 600 M 兽源，余量可混供。三枚分别给充能台、餐盘、下一章拘束笼。按 32 M/s 至少 75 秒，青辉线至少 300 秒。')
edit('accessory_charger','曜纹金 3 + 矿眠屑 1 + 兽鸣脉核 1','普通饰品上限 16 M/s，机铠上限 128 M/s。试装护腕，后期再换虹星线路。')
edit('carved_mana_platter','载魔炉 · 曜纹金 2 + 下界石英 4 + 兽鸣脉核 1 ｜ 160 M','先短途进下界采石英，携带回流露或现有续魔药。餐盘放二至九味，看 F8 五行提示，空手装盘。选修。')
add('meal','远征魔膳','flower4','餐盘 · 两味相生的合格魔膳','提案为出发前获得 120 M 一次性应急储备。仅供施法，十分钟内有效，再吃只刷新。')
add('brace','回响护腕','shield2','响绒线轴 1 + 灵纹铁 2 + 术式卷轴 1','充能台充入 320 M。成功振刀或精准施法后花费 40 M 抵挡下一次伤害的三成，内置冷却八秒。')
add('pack','远征蓄能匣','tank4','锻压机 · 兽鸣脉核 1 + 曜纹金 2 ｜ 800 M','额外批次选修。储 2000 M 给异界设备冷启动，插入设备单向放能，不复制来源。')
edit('ecology_restraint_cage','载魔炉 · 灵纹铁 6 + 曜纹金 2 + 兽鸣脉核 1 ｜ 160 M','在主世界先用牧场维持拘束。每秒 3 M，断供十秒越狱。先预留电量，禁止直接在无魔区启动。')
I['mana_pressure_tread'][2]='史莱姆实际落地在踏板上时收 20 M，不能按持续站立计算。'
I['mana_spray_provoker'][2]='旁接水源，每五秒消耗 5 M。烈焰人还需要有效攻击目标，单有水不足以持续产魔。'
I['living_mana_hood'][2]='距拘束笼六格内，烈焰人有目标且处于挑衅期才产火魔力。单只一次有效采集 24 M，注意扣掉维持与挑衅支出。'
edit('eclipse_lens','载魔炉 · 折叶膜 1 + 昼夜砂 1 + 琥珀灵漆 1 + 曜纹金 1 → 2 ｜ 120 M','一枚用于观星，另一枚用于星能收集。')
edit('stellar_pinion','载魔炉 · 星髓晶 1 + 术式卷轴 1 + 虹折片 1 + 响绒线轴 1 → 2 ｜ 240 M','改用牧场线轴替代旧稿传动带，装入深渊聚能塔。')
edit('abyss_mana_tower','载魔炉 · 星髓储池 1 + 星髓晶 8 + 下界之星 1 + 星髓擒纵轮 1 ｜ 1000 M','现有容量 100 万 M。先在主世界组塔，单链路每秒扣 100 M，理论传送上限 4096 M/s。先蓄 60000 M 可支付单链路十分钟基础维护，不含外送。')
add('charge','魔物熔核','orb3','共鸣锻压机 · 星髓晶 1 + 兽鸣脉核 1 → 2 ｜ 6000 M，至少 1500 M 来自魔物','史莱姆与烈焰人路线任选。记录实际采入量，不能靠储池间互倒。两枚分别装入两界锚。')
add('reserve','深渊蓄魔阵','tank2','星髓储池 4 + 魔力泄压阀 1 + 星髓晶 4','提案容量 256000 M，四路虹星并联各 128 M/s。给聚能塔做缓冲，典型突发需求由库存顶住，不能凭空增产。')
add('nether','下界第一盏灯','gate3','下界棱镜通电，在 48 格内点亮魔导灯','带两枚契约棱镜。主世界塔旁四格内放一枚，检流尺潜行选中，再点下界一枚。先保两端区块加载，实测灯和回蓝。')
add('end','末地第一株芽','gate2','末地第二组跨维链路，48 格内培育魔植','独立准备塔和一对棱镜。魔法土加流动魔力，验证真实生长。双链路并开至少预留每秒 200 M 维护。')
add('mech','天穹式魔导铠','armor1','下界绿洲 · 星髓晶 8 + 下界合金锭 2 + 烈焰棒 4 + 雾布 8 ｜ 1600 M','现有生存版容量 12000 M，128 M/s 理论最短约 94 秒充满。雾纱织机两份雾棉织一雾布。创造版不能代交。')
add('gun','六联晶铳','gun3','下界绿洲 · 星髓晶 4 + 下界合金锭 1 + 烈焰棒 4 + 灵纹铁 8 ｜ 1200 M','保留现有下界锻造限制。与机铠并列，解锁战斗选修。')
add('zero','零式','gun2','星锻 · 星髓晶 8 + 下界合金锭 2 + 龙息 1 + 紫颂果 8 ｜ 1800 M + 星能 200 M','末地绿洲或主世界露天极光。炉旁同主人的节点要另有 200 M 星能。不能把持有零式当作末地复魔证明。')
add('anchor','世界根锚','tower0','蓄魔阵放能 · 魔物熔核 1 + 昼夜透镜 1 + 星髓晶 2 ｜ 24000 M / 座','在本维度联网绿洲施工。分批充满后，主锚和两座相距 64–96 格的副锚组成三角。每界一座主锚；副锚只用星髓晶 2、瓷板 2、晶纤 2。')
add('field','复苏地脉','sun0','每界两副锚各注入 12000 M ｜ 完成一次脱网试验','连线后临时覆盖三锚外扩 128 格。停止跨界输入，在本地连续 180 秒净产出至少 16 M/s，且至少一株魔植真实供能。断线暂停，失败恢复绿洲，已投入材料保留。')
add('world','两界复魔','sun4','下界、末地分别通过脱网试验，永久写入各自世界状态','按维度解除自然回蓝、魔植生长与采能限制，不遍历改写区块。异界锻造仍需工坊供能，星锻仍消耗星能。全服共享，旧存档默认未复苏。')
add('aegis','星幕护盾','shield1','机铠模块 · 昼夜透镜 1 + 兽鸣脉核 1 + 雾布 2','精准格挡花费机铠 300 M，展开三秒扇形屏障，为身后队友挡投射物。冷却十二秒。')
add('rail','引雷晶轨','gun1','晶铳模块 · 雷冠尖 2 + 星髓晶 1 + 虹星晶纤 2','消耗额外 80 M，将一轮齐射改为穿透两人的聚束射击。蓄力时降低移速，与普通弹幕二选一。')
add('relay','折跃信标','tower2','两界复魔后 · 星髓擒纵轮 1 + 远折镜 1 + 魔物熔核 1','从已复苏地脉返回登记过的远征营地。每次扣目的地 4000 M，战斗中不可用，落点阻塞不扣费。')
add('garden','界外苗圃','flower2','复苏后 · 培养皿 + 本界环境样本','下界试育耐火荆棘，末地试育短距折跃藤。仅解锁当地试育环境，不直接赠送成品。')
add('junction','地脉分流枢纽','mill1','深渊蓄魔阵 1 + 星髓擒纵轮 1 + 霞金导魔晶纤 4','异界主锚施工的临时配电设备。由棱镜充能，优先保留绿洲维护，跨界停供试验期间隔离上游与旧库存。施工完可拆下带去另一界。')
add('satellite','地脉副锚','tower1','每座 · 星髓晶 2 + 封魔瓷板 2 + 虹星导魔晶纤 2','从主锚沿地形向两个方向各引一段星轨。用检流尺配对，无须铺满 96 格线缆。每座单独存入 12000 M。')
add('proof','孤网试炼','gate0','断开跨界输入 180 秒 · 本地产出至少 2880 M','本地有负载，每秒有效新产出至少 16 M。根锚自身提供测试负载，不计外来魔力、蓄池放电或人工注魔。允许先养成植株。失败恢复临时绿洲，免费重试。')
add('bloom','世界初醒','flower0','本维度完成独立供魔试炼','先解放当前维度，再把施工枢纽携往另一界。已解放维度不因跨界塔停机而退回荒漠。')
pages=[]
def page(name,desc,main,*branches):
 nodes=[]
 for j,l in enumerate([main,*branches]):
  a=l.split();i=int(a.pop(0)) if j else 0
  for h,t in enumerate(a):
   x,y=(abs(i),(-1 if i>=0 else 1)*(h+1)) if j else (h,0)
   assert -3<=y<=2 and t in I
   nodes.append([t,x,y,x if j else x-1,y-(1 if y>0 else -1) if j else 0])
 assert len(set(tuple(n[1:3]) for n in nodes))==len(nodes)
 pages.append([name,desc,nodes])
page('Ⅰ　初杖','手动注魔 · 不要求任何种植。莉娅验收职称和杖材。','iron_ingot forge_firebrick magic_forge spirit_iron thread blank mana_sawmill arcwood_rod wand','1 brick cobblestone','2 forge_core amethyst_shard copper_ingot','5 oak_log','6 iron_axe','8 rank','-1 furnace','-2 forge_exhaust','-4 tile clay_ball','-8 crystal')
page('Ⅱ　绿脉','从湿林到共鸣凝胶。右侧上下两路是自选研究，凝胶直接通往牧场。','verdant_vein_seed dew_collector mana_thread mana_basin mana_extractor amber_varnish pattern_scroll vat gel','0 fern shears','1 magic_soil_source mana_bottle mana_infuser','2 mana_meter','4 verdant_branch','6 rune_vellum mana_pulp_press','7 dewgrass_thread','8 pot tonic','-1 flowing_mana_bucket bucket','-8 culture vine')
page('Ⅲ　兽鸣','凝胶投入集息器和共鸣台。脉核先留一枚给第四章，魔膳和饰品任选。','pasture_staff pasture_cage breath_collector radiant_gold radiant_thread radiant_basin beast_resonance_pedestal press core','2 empty_breath_jar','3 gold_ingot','5 foldleaf_film','7 chime_bobbin','8 accessory_charger brace','-2 color_target','-6 pack','-8 carved_mana_platter meal')
page('Ⅳ上　渡界','先在主世界蓄能。上方烈焰人、下方史莱姆，任选其一。最后分两路通往下界与末地。','ecology_restraint_cage star_marrow star_thread star_basin reserve stellar_pinion abyss_mana_tower dimensional_mana_prism nether','0 mana_spray_provoker living_mana_hood','1 diamond','2 storm_crown_tip','3 cycle_sandgrain','4 mana_relief_valve mana_valve','6 abyss_tower_brick','-1 mana_pressure_tread','-2 charge','-7 end')
page('Ⅳ下　复魔','先后顺序自定，两界分别建锚、独立供能。装备可跳过，最后必须让两界都复苏。','eclipse_lens junction anchor satellite field proof bloom world relay','0 arcane_observatory','1 corona_focusing_mirror','2 mech aegis','3 gun rail','4 zero aurora_wings','6 elemental_phase_shifter spirit_nurture_altar','-1 moon_tide_basin','-2 mist_loom','-6 star_mirror')
# Each branch joins its actual source.
for _,_,ns in pages:
 for n in ns:
  if n[0]=='pack':n[1:]=[7,1,7,0]
  if n[0]=='mana_pressure_tread':n[1]=0;n[3]=0
  if n[0]=='charge' and n[2]:n[3:]=[2,0]
  if n[0]=='garden':n[1:]=[7,1,7,0]
  if n[0]=='end':n[1:]=[7,1,7,0]
  if n[0]=='nether':n[1:]=[8,0,7,0]
pages[-1][2].append(['garden',7,1,7,0])
I['field'][1:3]=['两座副锚充满后 · 形成 128 格临时复苏区','开始种植魔植、架设拘束笼和本地储池。准备妥当再启动孤网试炼。']
I['anchor'][2]='本维度联网绿洲内安放一座。两个副锚相对主锚各距 64–96 格，方向夹角至少 60°。可先蓄能再施工。'
I['eclipse_lens'][2]='一批两枚，先给两个世界根锚各留一枚。观星台和日月设备另炼。'
I['aurora_wings'][2]='同零式的天象、维度及相邻星能要求。星界杖心另需星锻。'
I['corona_focusing_mirror'][2]='主世界露天、海平面上方至少十六格。极光期蓄星能，用于零式和极光羽翼。'
for k in ['arcane_observatory','moon_tide_basin','corona_focusing_mirror']:
 I[k][1]=V[k][1]
I['mist_loom'][1]=V['mist_loom'][1]
I['mana_valve'][1]=V['mana_valve'][1]
I['verdant_branch'][2]='成熟绿脉枝剪一次得到两枝和一粒种子。先存魔再剪，一枝提漆，余枝备用。'
I['charge'][2]+=' 位置按材料汇合展示，第四章上下两页共用同一批熔核。'
I['field'][2]+=' 主锚居中，两个副锚从主锚用晶纤接出，施工阶段无须在绿洲外采能。'
I['gel'][2]+=' 新增来源计量是实装前提，旧池内来源不明的存量只算普通 M。'
I['mana_bottle'][2]='注能台放玻璃瓶并注入 100 M。此处目标是满瓶，工作台空瓶不能代替。'
I['mana_infuser'][2]='潜行右键开面板放瓶、桶，空手按住右键每秒注入 5 M。一瓶一桶合计 500 M。'
I['mana_relief_valve'][2]='先接分流阀再装泄压阀。获得储存能力后再启动两界工程。'
I={t:I[t] for _,_,nodes in pages for t,*_ in nodes}
diff={k:old.get(k,'') for k in I if k not in old or old[k]!=I[k][1]}
for name,_,ns in pages:
 pos={(x,y) for t,x,y,u,v in ns}
 assert len(pos)==len(ns) and all((u,v) in pos or u==-1 for t,x,y,u,v in ns)
assert not set(x[0] for x in pages[0][2]) & set(x[0] for x in pages[1][2])
assert 3*60+40+30+20+12==282 and 2*(24000+2*12000)==96000
with (out/'routes.csv').open('w',encoding='utf-8-sig',newline='') as f:
 w=csv.writer(f);w.writerow(['章','ID','列','行','起列','起行','名称','旧材料','审阅方案','玩法'])
 for name,_,ns in pages:
  for t,*coords in ns:w.writerow([name,t,*coords,I[t][0],old.get(t,''),*I[t][1:3]])
html=Path('tools/workshop.template.html').read_text(encoding='utf8')
html=html[:html.index('<details')]+'''<details open><summary>工坊验收 · 四个节点真正改变玩法</summary>
<table><tr><td>Ⅰ　拿到初杖</td><td>手注 282 M 完成首批材料。两根木棍交莉娅，两根留作工具。新手礼包与制杖界面须同步改，旧有首杖认可。</td></tr>
<tr><td>Ⅱ　凝出四份胶</td><td>采样种植，先蓄再剪。第一批封装 240 M 植物魔力。单株理论 8 分钟，四株 2 分钟，另计加工。两份给兽场，药学和战植各一份。首轮制杖不依赖采样。</td></tr>
<tr><td>Ⅲ　压出三枚脉核</td><td>600 M 兽源是 2400 M 的一部分。优先留一枚造拘束笼。可反复锻压，选修不锁主线。远征匣与两枚熔核需另备脉核。</td></tr>
<tr><td>Ⅳ　两界自持</td><td>每界 1 座主锚、2 座副锚，共需 96000 M 建设能量。分时建设，断供可续。每界独立验证 180 秒，复魔后永久恢复该维度的自然回蓝和生态供能。装备不替代复魔。</td></tr></table></details>
<p>青框为新增或改方提案。金线表示章节阅读顺序，虚线表示关联，均非强制前置。设备实际输入请点图标。武器与里程碑采用概念图标。存量设备来自实例数据，尚未运行测试。新材料、来源记账与全维度复魔尚未实装。</p></main>'''+html[html.index('<script>'):]
html=html.replace('/*DATA*/',json.dumps([pages,I,B],ensure_ascii=False)).replace('function choose(t)', 'const diff='+json.dumps(diff,ensure_ascii=False)+';function choose(t)').replace("+r+'</b>'","+r+'</b>'").replace("+a+'</article>'","+a+(diff[t]?'<p>旧配方 · '+diff[t]+'</p>':'')+'</article>'").replace('class="node \'+(y?', 'class="node \'+(t in diff?"fresh ":"")+(y?').replace('</style>','.fresh{border-color:#6feadb}.fresh span{color:#a6f8ee}.active{outline:2px solid #ffcc76}nav{gap:4px}#info{background:#151822;padding:14px}</style>').replace('工坊札记','复魔计划　·　审阅版').replace("['magic_forge','breath_collector','star_basin']","['wand','gel','core','nether','world']").replace('query.oninput=show;show();draw(0)','draw(Number(location.hash.slice(1))||0)').replace("if(!y&&x)","if(!y&&x)")
(out/'index.html').write_text(html,encoding='utf8')
print(len(I),len(diff),[len(a) for _,_,a in pages])

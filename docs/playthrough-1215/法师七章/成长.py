from pathlib import Path
import os
os.chdir(Path(__file__).resolve().parent)
exec(Path('构建初版.py').read_text('utf8').split('for i,suffix in enumerate(suffixes):')[0])
out=Path('成长星图')
out.mkdir(exist_ok=True)
ranks='初级 精锐 勇者 王级 圣级 神级 传奇'.split()
req=['向云溪酒馆的艾琳登记','冒险 Lv.10 · 声望 100','冒险 Lv.16 · 声望 180','冒险 Lv.23 · 声望 300','冒险 Lv.30 · 声望 450','冒险 Lv.36 · 声望 650','冒险 Lv.41 · 声望 900']
gifts=['一阶冒险者杖 · 法强 10。首单免工费。','可订二阶精良杖 · 法强 25。先提升一阶术的伤害，勇者再学二阶。','主修开放二阶。翻开魔法石，沿已学分支向上研习。','主修三阶，旁系二阶。可订王杖 · 法强 45。','主修四阶，旁系三阶。先研习四阶术，备齐星界杖心和星髓。','主修五阶，旁系四阶。传说杖承载四阶 · 法强 70。','神杖承载五阶 · 法强 100。转向领域专精，或把工坊交给自动装置。']
extra=['','另带灵纹铁 ×1。','', '另带信仰精华 ×1。参见「城门外的线索」与「补齐破烂的祷页」，九片合成用料请与交差的三片分开。','','另带星髓晶 ×1。','另带星界杖心 ×1 与镜鳞 ×4。喂养镜瓣夜蛾可得镜鳞。']
sealdata=data(Z[0].read('assets/tnc/textures/gui/counter/guild_seals.png'))
def crest(i,x,y,w):
 return f'<svg x="{x-w/2}" y="{y-w/2}" width="{w}" height="{w}" viewBox="{128*i} 0 128 128" overflow="hidden"><image width="1024" height="128" href="{sealdata}"/></svg>'
for i in range(7):
 (out/f'seal{i}.svg').write_text(f'<svg xmlns="http://www.w3.org/2000/svg" width="128" height="128">'+crest(i,64,64,128)+'</svg>','utf8')
nodes=[]
def node(key,title,icon,desc,x,y,task,dep='',size=1):
 ident=uid('road',key,'quest')
 nodes.append((ident,title,icon,x,y,size,dep))
 data={'title':title,'icon':icon,'description':[desc],'id':ident,'shape':'circle' if size<1.4 else 'hexagon','size':float(size),'x':sx(x),'y':sy(y),'tasks':[dict(task,id=uid('road',key,'task'))]}
 if dep:data.update(dependencies=[dep],hide_dependency_lines=True)
 return '\t\t'+json.dumps(data,ensure_ascii=False),ident
def adv(id):return dict(type='advancement',advancement='tnc:'+id,criterion='')
def dump(q):return json.dumps(q,ensure_ascii=False)
links=[]
for i,suffix in enumerate(suffixes):
 file=f'om_review_mage{suffix}.snbt'
 t=(chapters/file).read_text('utf8')
 if (chapters/'om_mage_atlas.snbt').exists() or len(quests_pattern.findall(t))!=10:t=(root/file).read_text('utf8')
 parts=quests_pattern.findall(t)
 assert len(parts)==10
 def id(j):return re.search(r'^\t{3}id: "(.*?)"',parts[j],re.M)[1]
 def desc(j,msg):parts[j]=re.sub(r'\t{3}description: \[.*?\]\n','\t\t\tdescription: '+dump([msg])+'\n',parts[j],count=1,flags=re.S)
 def deps(j,ids):parts[j]=re.sub(r'dependencies: \[.*?\]','dependencies: '+dump(ids),parts[j],count=1,flags=re.S)
 desc(4,req[i]+'。'+('回艾琳处申请晋升。讨伐可快速积累经验，长单给更多声望。' if i else '')+gifts[i])
 if i in (0,1,3,5,6):
  deps(4,[id(0)])
  mat=re.search(r'dependencies: \["(.*?)"',parts[3])[1]
  deps(3,[mat,id(4)])
  text=json.loads(re.search(r'description: (\[.*?\])\n',parts[3])[1])[0]
  desc(3,re.sub(r'当前制杖需要冒险 Lv\.\d+。','先取得'+ranks[i]+'职称。',text)+extra[i]+gifts[i])
 if i==1:
  desc(1,'参见委托「封在砂里的旧世」。去沙漠和恶地找裸露化石，沿岩层寻找琥珀。到访即可交差，采得的材料留给自己。')
 if i==2:desc(1,'参考「城门外的线索」进入教团迷宫。搜箱集齐九片信仰碎片，合为一份王杖所需的精华。「补齐破烂的祷页」还要另交三片。')
 if i==0:
  a,b=node('arrive','书墙另一侧','minecraft:bookshelf','持杖回天空岛图书馆，右键庄鹊让身后的书墙，跨入星界大书库。先向馆内教学官了解元素，再选择一本感兴趣的术卷。',1250,225,adv('ftb_origin/enter_library'),id(3))
  c,d=node('read','翻开元素卷','minecraft:enchanted_book','右键七系之一的书架，翻开元素术卷。固有魔法靠魔法石研习，化形魔法只要知道说法就能吟唱。',1455,145,adv('ftb_origin/read_element'),b)
  parts.extend([a,c])
  for j,(title,icon,detail,x,y) in enumerate([
   ('固有术 · 研习与装配','tnc:water_wand_1','V 打开魔法石。主修取最高亲和，同值依水、火、雷、风、土、光、暗择先。初级从一阶起，勇者后旁系低一阶，仍需亲和、前阶与点数。学完装入槽位，持杖用右键和 2–9 施放，1 翻页。',1680,190),
   ('化形术 · 吟唱与笔记','minecraft:writable_book','从元素书记录喜欢的咒词。语音施法无需先抄录，笔记只供回查与调配。忘了念法时，在魔法石里翻查收藏。',1770,410),
   ('附加词 · 调配','tnc:mana_bottle','先试原句，再从该术允许的附加词里选一种比较效果，别把所有修饰词都套在同一个咒上。不便开麦时把咒句存入魔法笔记的九个槽，主手持杖按 Alt + 1–9 施放。',1725,655),
   ('杖与共鸣','tnc:fire_wand_1','每点法强提升 1% 的法术引擎伤害，同系共鸣另乘 1.25。由本人直接引出的间接魔法伤害也受法强加成。手持法杖只提升承载和威力，学习仍需到魔法石。',1550,855)]):
   parts.append(node('lesson'+str(j),title,icon,detail,x,y,dict(type='checkmark'),d)[0])
  links=nodes[:]
 t=t[:t.index('\tquests: [')]+'\tquests: [\n'+'\n'.join(parts)+'\n'+t[t.rindex('\t]\n\ttitle:'):]
 def lead(match):
  block=match[0]
  for item,prefix in [('minecraft:nether_star','酒馆若挂出「废矿里的第三颗头」，先接再打。四块灵魂沙摆成 T 形，顶排放三颗凋灵骷髅头颅。讨伐登记击杀，留下星作材料。'),('cataclysm:ignitium_ingot','参见「熔岩并未熄灭」（冒险 Lv.39）。'),('tnc:mirror_scale','镜瓣夜蛾吃糖，牧场图鉴可查栖息地。神杖要另备四枚镜鳞。')]:
   if 'item: "'+item+'"' in block:block=block.replace('description: ["','description: ["'+prefix,1)
  return block
 t=quests_pattern.sub(lead,t)
 (out/file).write_text(t,'utf8')

nodes=[]
qs=[]
prev=''
main=[]
for i,icon in enumerate(['water_wand_1','lightning_wand_2','purity_amulet','wind_wand_3','astral_wand_core','dark_wand_4','light_wand_5']):
 row,prev=node('rank'+str(i),ranks[i]+'魔法师',asset_root+f'seal{i}.png',req[i]+'。'+gifts[i],180+i*260,[565,515,565,510,565,515,565][i],adv('ftb_origin/guild_rank_'+str(i)),prev,1.85 if i==3 else 1.55)
 qs.append(row);main.append(prev)
branches=[
(0,[(155,335,'copper_coin','第一笔报酬','在酒馆接讨伐。先赚铜币和声望，余钱交给米洛，制杖工费留在钱袋。'),(325,175,'homeward_lamp','回家的灯','从钱行看房，选好住所再添置迎归灯。家庭线可独立推进。')]),
(0,[(290,764,'magic_garden_book','把花圃带回家','翻图鉴挑选产魔植物。先观察昼夜差异，再决定在哪儿接集露盏。'),(485,888,'dew_collector','接住第一滴魔力','沿魔力科技第一章连接花圃和集露盏，打开魔力视野检查流向。')]),
(1,[(528,310,'beast_ranch_book','牧场里的新伙伴','从牧场图鉴查栖息地和食性。夜蛾吃糖，产出的镜鳞可以留给最后一把杖。'),(686,157,'mirror_scale','鳞片里的月光','照料镜瓣夜蛾，或在商店购入。神杖要用四枚。')]),
(2,[(729,777,'mana_basin','从花圃到工坊','把零散产能汇入魔力池，接出第一条供能支路。'),(900,914,'star_marrow','蓄能与星髓','见魔力科技第二章。为传说法杖另留一枚星髓晶。')]),
(3,[(900,275,'homecoming_tea','同住的日子','有了住所再探索村民交往、婚姻和家庭。这里只记一杯迎归茶，独行者也能完成。'),(1095,160,'packed_meal','带一份家常菜','在食物篇准备便携餐，把家里多余的食材变成远行补给。')]),
(4,[(1210,760,'spellflame_cauldron','出发前先点药火','沿魔药篇准备照明和净化，深入遗迹前给队友留一份。'),(1390,902,'elixir_cleanse','洗去诅咒','带上净化药，和护符搭配，给长途探索留出容错。')]),
(5,[(1420,295,'magic_forge','星火炉场','沿工坊篇接通注能器与魔力锻炉，为星界杖心准备生产线。'),(1635,162,'astral_wand_core','铸星为心','在魔力锻炉查看星界杖心配方，成品交给莉娅制作神杖。')]),
(6,[(1705,780,'aurora_wings','云海之外','把工坊的产能转向飞行装备，再沿飞行篇布设航线。')])]
for k,(i,items) in enumerate(branches):
 parent=main[i]
 for j,(x,y,item,title,desc) in enumerate(items):
  q,parent=node(f'b{k}_{j}',title,'tnc:'+item,desc,x,y,dict(type='item',item='tnc:'+item,consume_items=False),parent,1.13)
  qs.append(q)
overview=dict(filename='om_mage_atlas',title='&6&l星途 · 魔法师与异世界生活',group='0C9AEE79324D0698',id=uid('atlas',1,'chapter'),order_index=-1,icon='tnc:astral_wand_core',default_hide_dependency_lines=True,quests=[json.loads(q) for q in qs],images=[dict(image=asset_root+'mage_atlas.png',width=28.0,height=15.75,x=0.0,y=0.0,rotation=0.0)])
(out/'om_mage_atlas.snbt').write_text(json.dumps(overview,ensure_ascii=False,indent=2),'utf8')
(out/'节点坐标.json').write_text(dump(nodes+links),'utf8')
random.seed(777)
light,mid,deep='#8ce6ef','#234768','#171638'
scene=frame()+scenery()
for x,y,s,t in [(36,36,1,1),(1884,36,-1,1),(36,1044,1,-1),(1884,1044,-1,-1)]:
 scene+=f'<g transform="translate({x} {y}) scale({s} {t})">'+metal('M0 170V36L36 0H230 M9 128V45L45 9H128 M0 0Q8 53 82 29Q20 31 29 82Q53 8 0 0Z')+star(24,24,16,ivory)+'</g>'
for r in [355,369,467]:
 scene+=circle(960,510,r,gold,1,.22)
for a in range(0,360,5):
 scene+=f'<g transform="translate(960 510) rotate({a})">'+line('M0 -358V-366',ivory,1.3,.48)+(star(0,-369,11,gold) if a%30==0 else '')+'</g>'
pts={n[0]:n[3:5] for n in nodes}
for id_,name,icon,x,y,size,dep in nodes:
 if dep:scene+=curve(pts[dep],(x,y),gold if size>1.4 else light,3 if size>1.4 else 1.7,size<1.4)
def rings(x,y,size):
 r=round(size*40)+8
 c=gold if size>1.4 else light
 a=circle(x,y,r+20,'none',0,.88,'url(#aurora)')+circle(x,y,r,c,2,.9,'#101b32')+circle(x,y,r+6,c,1,.52)
 for j in range(4):
  a+=f'<g transform="translate({x} {y}) rotate({j*90})">'+star(0,r+5,17 if size>1.4 else 9,ivory)+'</g>'
 return a
for _,_,_,x,y,size,_ in nodes:scene+=rings(x,y,size)
(out/'mage_atlas.svg').write_text(scene+'</svg>','utf8')
scene=(root/'M1游戏.svg').read_text('utf8').split('</svg>')[0]
last=(1135,310)
for _,_,_,x,y,size,_ in links:
 scene+=curve(last,(x,y),light,1.6,True)+rings(x,y,size)
 last=x,y
(out/'route_m1.svg').write_text(scene+'</svg>','utf8')
for i,slots in {2:[(920,763,'tnc:spirit_iron',1)],4:[(860,770,'netherman:faith_essence',1)],6:[(885,770,'tnc:star_marrow',1)],7:[(879,776,'tnc:astral_wand_core',1),(648,514,'tnc:mirror_scale',4)]}.items():
 scene=(root/f'M{i}游戏.svg').read_text('utf8').split('</svg>')[0]
 for x,y,icon,n in slots:
  scene+=circle(x,y,43,light,1.2,.88,'#0d1c26')+sprite(icon,x,y,62)+engrave_amount(x,y+52,n)
 (out/f'route_m{i}.svg').write_text(scene+'</svg>','utf8')
scene=(out/'mage_atlas.svg').read_text('utf8').split('</svg>')[0]
for index,(_,_,icon,x,y,size,_) in enumerate(nodes):
 scene+=crest(index,x,y,size*59) if index<7 else sprite({'tnc:beast_ranch_book':'tnc:pasture_book','tnc:packed_meal':'tnc:starfelt_travel_roll'}.get(icon,icon),x,y,size*56)
(out/'A0审阅.svg').write_text(scene+'</svg>','utf8')
os.chdir(out)
exec(Path('../初版路线/渲染.py').read_text('utf8').replace("'--window-size=1920,1080'","'--window-size=128,128' if s.stem.startswith('seal') else '--window-size=1920,1080'").replace("if '审阅' in s.name","if '审阅' in s.name"))


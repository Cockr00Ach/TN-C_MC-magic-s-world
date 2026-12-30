from pathlib import Path as P
import json,csv,hashlib,random,math
from PIL import Image,ImageDraw
base=P('modpack/元素觉醒1.4.3-魔改版-20260915')
out=base/'config/ftbquests/quests/chapters';out.mkdir(parents=True,exist_ok=True)
image=base/'kubejs/assets/tnc/textures/quest/hearth.png';image.parent.mkdir(parents=True,exist_ok=True)
def sky():
 import numpy as np
 random.seed(731)
 w,h=1600,1000
 y,x=np.mgrid[0:h,0:w];a=np.zeros((h,w,3))
 for i,v in enumerate([12,16,32]):a[:,:,i]=v
 for dx,dy,wx,wy,color in [(880,520,680,330,[65,23,25]),(1380,565,390,310,[74,40,12]),(250,180,480,420,[5,38,49])]:
  a+=np.exp(-((x-dx)/wx)**2-((y-dy)/wy)**2)[:,:,None]*color
 for k in (14,37,80,176):
  raw=Image.frombytes('L',(k,k),random.randbytes(k*k)).resize((w,h),Image.Resampling.BICUBIC)
  a+=(np.array(raw,dtype=float)[:,:,None]-128)*[.043,.028,.019]
 im=Image.fromarray(np.clip(a,0,255).astype('uint8'));d=ImageDraw.Draw(im,'RGBA')
 for i in range(1250):
  u,v=random.randrange(w),random.randrange(h);size=random.choice([1,1,2,3]);d.ellipse((u,v,u+size,v+size),fill=(255,222,163,random.randrange(45,190)))
 for j in range(3):
  points=[(x,h-135+55*j-40*math.sin(x/160+j)-random.randrange(65)) for x in range(0,w+40,40)]
  d.polygon(points+[(w,h),(0,h)],fill=(17-j*4,22-j*5,39-j*6,170))
 for r in (132,143,169):d.ellipse((1440-r,575-r,1440+r,575+r),outline=(253,191,106,82),width=2)
 for i in range(72):
  angle=math.pi*i/36
  d.line([(1440+v*math.cos(angle),575+v*math.sin(angle)) for v in (145,164 if i%6==0 else 151)],(255,202,143,140),2)
 for j in (12,18):d.rectangle((j,j,w-j,h-j),outline=(234,178,95,95),width=2)
 im.save(image)
sky()
alias=dict(thread='loom_filament',blank='arcwood_blank',wand='water_wand_1',dew='minecraft:glass_bottle',morning='dew_flask',brush='dew_broom',mill='hand_mill',dirty='cloudy_flask',blood='blood_font',limit='minecraft:glistering_melon_slice',lamp='night_ward',test='dummmmmmy:target_dummy',chime='trial_chime',rank='water_wand_1',hand='minecraft:amethyst_cluster',kiln='heat_rack',tile='sealed_tile',presswax='wax_press',sealwax='dew_seal',jar='mana_crock',idol='spring_idol',heal='minecraft:golden_apple',focus='dew_flask',crystal='mana_crystal_1')
for k in 'iron_ingot furnace cobblestone brick amethyst_shard copper_ingot oak_log iron_axe clay_ball'.split():alias[k]='minecraft:'+k
paths=['iron_ingot forge_firebrick magic_forge spirit_iron thread blank mana_sawmill arcwood_rod wand','iron_ingot dew morning brush','forge_firebrick mill dirty','amethyst_shard forge_core magic_forge','spirit_iron blood limit','copper_ingot thread','oak_log blank lamp','iron_axe mana_sawmill','arcwood_rod test chime','rank wand','furnace hand','cobblestone brick','forge_firebrick cobblestone','iron_ingot furnace','magic_forge forge_exhaust kiln','spirit_iron tile presswax sealwax','tile clay_ball','presswax jar idol heal','idol focus','crystal wand']
edges={}
for path in paths:
 a=path.split()
 for i,j in zip(a,a[1:]):edges.setdefault(j,[]).append(i)
def uid(k):return '0'+hashlib.sha256(('om_hearth_1/'+k).encode()).hexdigest()[:15].upper()
def q(s):return json.dumps(s,ensure_ascii=False)
notes=dict(iron_ingot='备八枚铁锭，三枚锻灵纹铁，三枚做铁斧，两枚留给莉娅。Self 的赠礼已含两枚。',magic_forge='搭三层，每层 3×3。底层铺满耐火炉砖，中层中央放炉核，正前放朝外的炉口，其他位置填炉砖。顶层正中安排烟顶，其余填砖。炉体共需 24 块炉砖，另备制作炉口和排烟顶的 15 块。',hand='空手潜行右键炉口或魔导锯台，一次最多注入 25 M。普通右键查看机器。',wand='向艾琳登记后，到潮生制杖屋找莉娅。带两根魔法木棍、两束魔法丝线、两枚铁锭和一枚初级魔力水晶，选择任一元素。首单免工费，取回法杖后完成。',dew='先备一只玻璃瓶。晨露只在日出后三分钟或雨停后两分钟出现。',morning='对露天花草或蕨右键，每处 6 M。菌光体或发光地衣每处 12 M。每瓶最多 60 M，可对炉口或锯台倾倒。',brush='副手持瓶，主手持帚右键花草，一次扫过同层 3×3。',dirty='种子 2 M、腐肉或枯灌木 4 M、紫水晶碎片 8 M。玻璃瓶右键接取，供炉口与锯台使用。',jar='副手持露瓶，主手拿陶罐点工坊设备收露。对石磨或血契池单独接取浑浊魔力。两腔各 60 M。',blood='潜行右击切换关闭、本人、普通牲畜与僵尸骷髅。站入池中，每两秒扣一次血，玻璃瓶接出。',test='把试法风铃放到假人两格内，对照不同咒词的十秒伤害与净耗魔。',chime='普通右击静音，潜行右击记录基准。回魔会影响净耗读数。',rank='去云溪酒馆向艾琳登记。初级资格与制杖材料在第一把法杖汇合。',sealwax='先放蜂蜜脾，再交魔法丝线，得到两枚空印。把晨露倒进压印台，手持空印右击。野外站定长按两秒回复 24 M。')
notes.update(crystal='在云溪酒馆找 Self 领取首份制杖材料。若遗失水晶，可用四枚紫水晶碎片、两束魔法丝线和一块封魔瓷板重新凝结。',idol='在家里布置休息区，潜行右击切换疗愈与冥想。对雕像倒入晨露，或由集露盏直供。每四秒轮流照顾一名附近玩家。',mana_sawmill='空手潜行右击注魔，普通右击放入浸魔木坯。普通原木只能锯成木板。',arcwood_rod='锯出四根魔法木棍，留两根给莉娅。将剩下的杖材留在工坊。',tile='炉体和炉口共用三十九块炉砖。第四十块配两颗黏土球，制成锯台需要的瓷板。',limit='每两秒尝试扣一点生命，按实际损血产魔。保留半血，每个生物每日最多六点，每池每日最多 120 M。离开池面即可停止。',heal='每次消耗 12 M，恢复一点生命。满血时不消耗。血契取血后休息一分钟再靠近雕像。',focus='每次消耗 10 M，恢复 8 M。供魔请使用晨露或直接连接集露盏。')
rows=[]
for r in csv.DictReader(open('questbook/dawn/four/routes.csv',encoding='utf-8-sig')):
 if r['阶段']!='炉火与初杖':continue
 k=r['代号'];item=alias.get(k,k)
 if ':' not in item:item='tnc:'+item
 hint=notes.get(k,r['用途'])
 if not hint:hint='在配方查看器中查看 '+r['名称']+' 的来源。'
 task='type: "item", item: '+q(item)+', consume_items: false'
 if k in ['hand','heal','focus','limit']:task='type: "checkmark"'
 if k in ['rank','wand']:task='type: "advancement", criterion: "", advancement: "tnc:ftb_origin/'+('wand_1' if k=='wand' else 'guild_rank_0')+'"'
 # Guide lines do not block early pickup of prerequisites.
 deps=edges.get(k,[])
 desc=[x for x in [r['材料与条件提案'] if k not in ['hand','dew','blood','test','rank','wand'] else '',hint] if x]
 rows.append(dict(k=k,id=uid(k),icon=item,task=task,desc=desc,title=r['名称'],deps=deps,x=(int(r['列'])-4)*2.4,y=(int(r['行'])+.5)*2.25,main=r['显示']=='主线'))
assert len(rows)==40 and len(set(x['k'] for x in rows))==40
# Never require an unused material branch or the optional dummy to finish the chapter.
from graphlib import TopologicalSorter
inputs={
 'furnace':['cobblestone'],'brick':['clay_ball'],'forge_firebrick':['brick','cobblestone'],
 'forge_core':['amethyst_shard','copper_ingot'],'magic_forge':['forge_firebrick','furnace'],
 'forge_exhaust':['forge_firebrick'],'kiln':['forge_exhaust','magic_forge','forge_core'],
 'spirit_iron':['magic_forge','iron_ingot'],'thread':['magic_forge','copper_ingot','amethyst_shard'],
 'blank':['thread'],'tile':['magic_forge','clay_ball'],'iron_axe':['iron_ingot'],
 'mana_sawmill':['spirit_iron','iron_axe','tile'],'arcwood_rod':['mana_sawmill','blank'],
 'wand':['rank','arcwood_rod','crystal']}
for x in rows:
 x['deps']=inputs.get(x['k'],x['deps'])
 if x['k'] not in inputs and x['k'] in ('oak_log','copper_ingot','clay_ball','cobblestone'):
  x['deps']=[]
assert len(list(TopologicalSorter({x['k']:x['deps'] for x in rows}).static_order()))==40
def entry(x):
 k=x['k'];size=1.65 if k=='wand' else 1.24 if x['main'] else .98
 return '{id:'+q(uid(k))+',title:'+q(x['title'])+',icon:'+q(x['icon'])+',description:'+q(x['desc'])+',x:'+str(x['x'])+'d,y:'+str(x['y'])+'d,size:'+str(size)+'d,shape:'+q('diamond' if k=='wand' else 'hexagon' if x['main'] else 'circle')+',dependencies:'+q([uid(i) for i in x['deps']])+',tasks:[{id:'+q(uid(k+'/item'))+','+x['task']+'}]}'
s='{filename:"om_hearth",id:"'+uid('chapter')+'",group:"0A48B151D1EC2098",title:"&6&l炉火与初杖",icon:"tnc:magic_forge",order_index:-2,images:[{image:"tnc:textures/quest/hearth.png",x:0.0d,y:0.0d,width:24.0d,height:15.0d,rotation:0.0d}],quests:[\n'+',\n'.join(map(entry,rows))+'\n]}'
import nbtlib
assert len(nbtlib.parse_nbt(s)['quests'])==40
(out/'om_hearth.snbt').write_text(s+'\n')
P('questbook/dawn/four/hearth.json').write_text(json.dumps(rows,indent=2,ensure_ascii=False))


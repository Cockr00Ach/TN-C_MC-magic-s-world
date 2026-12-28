from pathlib import Path
import re,json,os,zipfile,io,sys,subprocess,hashlib
from itertools import combinations
from PIL import Image, ImageFilter, ImageEnhance
from xml.etree import ElementTree
source = Path(__file__).resolve().parent
os.chdir(source)
# Reuse the approved eight-point ornament, texture sampling and palette primitives.
exec((source/'../三页审阅/make.py').read_text('utf8').split('\ncoords=[]')[0])
for name in ['ec_ad','goety']:
 Z.append(zipfile.ZipFile(next((G/'mods').glob(name+'*.jar'))))
render_sprite=sprite
# FTB-only icon assets. Held item models and registry IDs stay independent.
quest_wands={
 'wind_wand_3':'tnc:textures/quest/origin_miracle_review/wind_wand_3_icon.png',
 'dark_wand_4':'tnc:textures/quest/origin_miracle_review/dark_wand_4_icon.png',
}
def make_quest_wand(item):
 raw=Image.open(io.BytesIO(tex('tnc:item/wands/'+item))).convert('RGBA')
 alpha=raw.getchannel('A').point(lambda v: 255 if v>=85 else 0)
 crop=alpha.getbbox()
 assert crop
 art=ImageEnhance.Brightness(raw.crop(crop).convert('RGB')).enhance(1.28).convert('RGBA')
 art.putalpha(alpha.crop(crop))
 art.thumbnail((52,52),Image.Resampling.NEAREST)
 if max(art.size)<48:
  factor=52/max(art.size)
  art=art.resize(tuple(round(v*factor) for v in art.size),Image.Resampling.NEAREST)
 out=Image.new('RGBA',(64,64))
 out.alpha_composite(art,((64-art.width)//2,(64-art.height)//2))
 mask=out.getchannel('A')
 contour=Image.new('RGBA',out.size,'#d7efff' if item.startswith('wind') else '#f1c1ff')
 contour.putalpha(mask.filter(ImageFilter.MaxFilter(5)).point(lambda v:int(v*.80)))
 contour.alpha_composite(out)
 return contour
for item,path in quest_wands.items():
 make_quest_wand(item).save(Path(path).name)
def sprite(t,x,y,w):
 aliases={'goety:resonance_crystal':'goety:block/resonance_crystal_on','shield':'minecraft:entity/shield_base','tnc:water_boss_runestone_1':'tnc:block/water_boss_runestone_1','ancient_debris':'minecraft:block/ancient_debris_side','wither_skeleton_skull':'minecraft:entity/skeleton/wither_skeleton','quartz_block':'minecraft:block/quartz_block_side'}
 for name in ('jade_block','cursed_cage','dark_altar','arca'):
  aliases['goety:'+name]='goety:block/'+name
 aliases.update({'ec_ad:amber_ore':'ec_ad:block/amber_ore','barrel':'minecraft:block/barrel_side'})
 if t in quest_wands.values():
  raw=Path(t).name
  return f'<image x="{x-w/2}" y="{y-w/2}" width="{w}" height="{w}" href="{data(Path(raw).read_bytes())}"/>'
 if t=='tnc:effects/sanctum/seal':
  return f'<image x="{x-w/2}" y="{y-w/2}" width="{w}" height="{w}" href="{data(tex(t))}"/>'
 if t not in aliases:return render_sprite(t,x,y,w)
 buf=tex(aliases[t])
 if buf is None:return render_sprite(t,x,y,w)
 crop={'shield':(2,2,12,22),'wither_skeleton_skull':(8,8,16,16)}.get(t)
 if crop:
  im=Image.open(io.BytesIO(buf)).crop(crop);out=io.BytesIO();im.save(out,'PNG');buf=out.getvalue()
 return f'<image x="{x-w/2}" y="{y-w/2}" width="{w}" height="{w}" href="{data(buf)}" style="image-rendering:pixelated"/>'
chapters=G/'config/ftbquests/quests/chapters'
book={p['id']:p for p in json.loads((source/'../FTB全书/全书数据.json').read_text('utf8'))}
suffixes=['','_expert','_hero','_king','_saint','_god','_legend']
colors=[('#83ebd2','#13555c','#0a2635'),('#a9d6ff','#25577b','#101e3d'),('#8debc2','#285e45','#142935'),('#dda9ff','#49316a','#271a3d'),('#ffe9ac','#6c5442','#322b47'),('#ff9b8b','#74403d','#321a2b'),('#f5c5fc','#593778','#211a41')]
# Five tuples per page, in original SNBT order. Index 4 is always existing association rank.
layout=[
 [(180,779,1.05),(600,693,1.15),(392,830,1.05),(795,520,2),(1570,745,1.50)],
 [(185,728,1.05),(364,823,1),(563,868,1),(795,520,2),(1570,745,1.50)],
 [(795,520,2),(584,364,1.10),(584,675,1.10),(1040,660,1.05),(1570,745,1.50)],
 [(165,790,1.08),(600,694,1.1),(366,860,1.05),(795,520,2),(1570,745,1.50)],
 [(795,520,2),(603,335,1.1),(1042,322,1.07),(1010,712,1.20),(1570,745,1.50)],
 [(300,762,1.15),(592,680,1.10),(485,859,1.01),(795,520,2),(1570,745,1.50)],
 [(187,733,1.08),(602,694,1.12),(490,862,1.01),(795,520,2),(1570,745,1.50)]]
# Map the chapter plan to the matching original material or advancement.
matches=[
 {'主1':0,'主3':1,'旁6':2,'主4':3},
 {'主1':0,'旁1':1,'旁2':2,'主4':3},
 {'主1':0,'旁2':1,'旁4':2,'旁5':3},
 {'主1':1,'旁2':2,'主4':3},
 {'主1':0,'旁1':1,'旁2':2,'旁6':3},
 {'主2':1,'旁3':2,'主4':3},
 {'主1':0,'主4':1,'旁1':2,'主6':3}]
# Static hints have no frames or interaction. Each hint is tagged with its planned slot.
hints=[
 [('原木',150,309,'oak_log'),('木斧',320,343,'wooden_axe'),('主2',601,337,'stick'),('石镐',146,590,'stone_pickaxe'),('熔炉',323,634,'furnace'),('选择元素',1353,251,'amethyst_shard'),('主5',1515,425,'blaze_powder')],
 [('材1',595,327,'stick'),('材2',1010,683,'copper_ingot'),('主2',993,328,'fire_charge'),('铁镐',151,355,'iron_pickaxe'),('钻石镐',319,288,'diamond_pickaxe'),('进入下界',459,266,'obsidian'),('烈焰棒×2',727,251,'blaze_rod'),('烈焰粉×4',859,264,'blaze_powder'),('主3',1350,286,'experience_bottle'),('主5',1539,480,'tnc:fire_wand_2')],
 [('信仰碎片×9',347,341,'netherman:faith_part'),('风核×2',354,673,'goety:wind_core'),('黄沙遗庭通关',1325,289,'sandstone'),('锁钟地牢通关',1471,230,'clock'),('主4',1544,448,'iron_sword'),('主5',1500,579,'ender_pearl')],
 [('材1',996,329,'stick'),('材2',1005,692,'copper_ingot'),('主2',590,335,'feather'),('铁镐',160,550,'iron_pickaxe'),('深层矿道',322,589,'deepslate'),('主3',1352,251,'experience_bottle'),('星眠幻庭界门',1540,283,'ender_eye'),('地宫三十层',1690,382,'tnc:dungeon_handbook'),('法术镜像',1627,496,'enchanted_book'),('静默剑盾',1460,516,'iron_sword'),('主5',1370,635,'end_crystal')],
 [('旁3',568,682,'tnc:star_marrow'),('旁4',732,787,'tnc:shadow_mana_crystal'),('旁5',857,806,'nether_star'),('蓝金水渊兽',1322,255,'prismarine_shard'),('翠岚武尊',1485,215,'feather'),('巨兽人领主',1630,298,'golden_axe'),('主4',1503,435,'blaze_powder'),('主5',1450,576,'tnc:water_boss_runestone_1')],
 [('材1',1001,341,'stick'),('材2',1010,687,'copper_ingot'),('主1',580,337,'diamond'),('主3',792,252,'ender_pearl'),('远古残骸×4',150,407,'ancient_debris'),('合金碎片×4',314,486,'netherite_scrap'),('冒险50级',1339,255,'experience_bottle'),('阿波罗参战',1464,427,'golden_sword'),('火山巨龟参战',1644,413,'magma_cream')],
 [('材1',1001,342,'stick'),('材2',1010,687,'copper_ingot'),('主2',582,330,'diamond'),('主3',790,250,'netherite_ingot'),('主5',970,243,'amethyst_shard'),('凋灵骷髅头×3',170,516,'wither_skeleton_skull'),('召唤凋灵',340,594,'soul_sand'),('冒险85级',1340,238,'experience_bottle'),('终试资格',1485,332,'enchanted_book'),('圣堂前殿',1633,377,'tnc:effects/sanctum/seal'),('天使初相',1640,494,'feather'),('主7',1460,582,'totem_of_undying')]]
material=[
 [['原木','木斧','主2',3],['石镐','熔炉',1,3]],
 [['材1',3],['材2',3],['铁镐','钻石镐','进入下界','烈焰棒×2','烈焰粉×4','主2',3]],
 [['信仰碎片×9',1,0],['风核×2',2,0]],
 [['铁镐','深层矿道',1,3],['主2',3],['材1',3],['材2',3]],
 [['旁3',3],['旁4',3],['旁5',3]],
 [['远古残骸×4','合金碎片×4',1,3],['主1',3],['主3',3],['材1',3],['材2',3]],
 [['凋灵骷髅头×3','召唤凋灵',1,3],['主2',3],['主3',3],['主5',3],['材1',3],['材2',3]]]
trials=[
 [['选择元素','主5',4]],
 [['主3','主5',4]],
 [['黄沙遗庭通关','主4','主5',4],['锁钟地牢通关','主4']],
 [['主3','星眠幻庭界门','地宫三十层','法术镜像','静默剑盾','主5',4]],
 [['蓝金水渊兽','主4','主5',4],['翠岚武尊','主4'],['巨兽人领主','主4']],
 [['冒险50级','阿波罗参战',4],['冒险50级','火山巨龟参战',4]],
 [['冒险85级','终试资格','圣堂前殿','天使初相','主7',4]]]

hints[2] += [('主2',175,499,'tnc:dungeon_handbook'),('主3',1390,393,'filled_map'),('精锐印',1390,131,'tnc:fire_wand_2')]
trials[2] = [['精锐印','黄沙遗庭通关','主3','主4','主5',4],['精锐印','锁钟地牢通关','主3']]
hints[3] += [('勇者印',1235,140,'tnc:wind_wand_2')]
trials[3][0].insert(0,'勇者印')
hints[4] += [('主2',1215,245,'enchanted_book'),('主3',1500,357,'iron_sword'),('王印',1240,119,'tnc:wind_wand_3')]
trials[4] = [['王印','主2',slot,'主3','主4','主5',4] for slot in ('蓝金水渊兽','翠岚武尊','巨兽人领主')]
hints[5] += [('圣印',1254,146,'tnc:astral_wand_core'),('主5',1510,562,'fire_charge')]
trials[5] = [['圣印','冒险50级',fight,'主5',4] for fight in ('阿波罗参战','火山巨龟参战')]
hints[6] += [('神印',1231,130,'tnc:dark_wand_4')]
trials[6][0].insert(0,'神印')
hints[1] += [('初级印',1290,132,'tnc:dew_ward_charm')]
trials[1][0].insert(0,'初级印')
element_options=[
  (510,160,'prismarine_shard'),(633,125,'feather'),(754,110,'amethyst_shard'),
  (876,113,'quartz'),(997,128,'glowstone_dust'),(1115,161,'ender_pearl')]
for j, (x,y,icon) in enumerate(element_options):
 hints[1].append((f'元素示意{j+1}',x,y,icon))
for i in range(7):
 slot='主8' if i==6 else '主6'
 hints[i].append((slot,1770,745,'tnc:'+['dew_ward_charm','lightning_wand_2','wind_wand_2','light_wand_3','astral_wand_core','dark_wand_4','lightning_wand_5'][i]))
 trials[i].append([4,slot])
static_quantities=[
 {'主2':4}, {'材1':4,'材2':2,'主2':4}, {}, {'材1':4,'材2':2,'主2':6},
 {'旁3':8,'旁4':4,'旁5':1}, {'材1':4,'材2':2,'主1':3,'主3':8},
 {'材1':4,'材2':2,'主2':4,'主3':2,'主5':10}]
native_quantities=[{1:2},{},{},{1:2},{},{1:1},{1:1}]
recipe_sets=[
 [('木棍',4),('铜锭',2)],[('木棍',4),('铜锭',2),('同系材料',4)],[],
 [('木棍',4),('铜锭',2),('钻石',2),('同系材料',6)],[],
 [('木棍',4),('铜锭',2),('钻石',3),('下界合金锭',1),('同系材料',8)],
 [('木棍',4),('铜锭',2),('钻石',4),('下界合金锭',2),('下界之星',1),('同系材料',10)]
]
def engrave_amount(x,y,count):
 if count<=1:return ''
 return ''.join(star(x+(j-(count-1)/2)*9,y,3.4,ivory) for j in range(count))
overrides = json.loads(Path('布局补全.json').read_text('utf8'))
aliases_by_page = {'M6':{'材3':'冒险50级'},'M7':{'材3':'冒险85级'}}
for i, rows in enumerate(hints):
 key=f'M{i+1}'
 merged={slot:(slot,x,y,icon) for slot,x,y,icon in rows}
 for slot,x,y,icon in overrides[key]:
  merged[slot]=(slot,int(x),int(y),icon)
 hints[i]=[point for slot,point in merged.items() if not slot.startswith('元素示意')]
 if i==1: hints[i]=[(slot,1020,425,icon) if slot=='主2' else (slot,x,y,icon) for slot,x,y,icon in hints[i]]
snapshot={}
all_points=[]
differences=[]
manifest={}
for i,suffix in enumerate(suffixes):
 key=f'M{i+1}'
 filename=f'om_review_mage{suffix}.snbt'
 raw=(chapters/filename).read_bytes()
 snapshot[filename]=hashlib.sha256(raw).hexdigest()
 original=load('mage'+suffix)
 assert len(original)==5
 light,mid,deep=colors[i]
 random.seed(712+i)
 points={j:(x,y) for j,(x,y,_) in enumerate(layout[i])}
 points.update({slot:(x,y) for slot,x,y,_ in hints[i]})
 assert set(matches[i]).isdisjoint(slot for slot,*_ in hints[i])
 plan={row[0]:row for row in book[key]['nodes']}
 assert {k for k in points if isinstance(k,str) and not k.startswith('元素示意')}<=set(plan),(key,set(points)-set(plan)-set(range(5)))
 by_index={idx:slot for slot,idx in matches[i].items()}
 manifest[filename]={'before':snapshot[filename],'quests':{}}
 icon_override={(0,1):'minecraft:copper_ingot',(3,1):'minecraft:diamond',(5,1):'minecraft:netherite_ingot',(6,1):'minecraft:nether_star',(3,3):quest_wands['wind_wand_3'],(4,0):quest_wands['wind_wand_3'],(5,3):quest_wands['dark_wand_4']}
 svg=[frame(),disc(795,520,393)]
 backdrop=svg.append
 for angle in [-24,24]:
  backdrop(f'<ellipse cx="795" cy="520" rx="475" ry="154" transform="rotate({angle} 795 520)" fill="none" stroke="{light}" stroke-width="1.4" opacity=".36"/>')
 for x,y in [(1570,745),(795,520)]:
  backdrop(f'<g transform="translate({x} {y})">'+line(polygon(8,104 if x==1570 else 117,22.5),gold,1.5)+line(polygon(4,109 if x==1570 else 121,0),gold)+ '</g>')
 for _ in range(85):
  x=random.randrange(48,1870);y=random.randrange(55,1000)
  backdrop(star(x,y,random.choice([1.4,2.1,4]),light))
 def curve(a,b):
  x,y=points[a];u,v=points[b]
  return f'M{x} {y}C{(x+u)/2} {y} {(x+u)/2} {v} {u} {v}'
 # Render original plan edges independently of FTB task dependencies.
 graph_slots={**{slot:idx for slot,idx in matches[i].items()},**{slot:slot for slot,*_ in hints[i]}}
 for alias,original_slot in aliases_by_page.get(key,{}).items():
  graph_slots[alias]=graph_slots[original_slot]
 qualification={slot for chain in trials[i] for slot in chain if isinstance(slot,str)}
 for a,b in book[key]['edges']:
  left,right=graph_slots[a],graph_slots[b]
  if left==right:continue
  is_trial=b in qualification
  backdrop(route(curve(left,right),is_trial))
  x,y=points[left];u,v=points[right]
  direction=math.degrees(math.atan2(1.5*(v-y),.75*(u-x)))
  backdrop(f'<path d="M-5 -4L3 0L-5 4" transform="translate({(x+u)/2} {(y+v)/2}) rotate({direction})" fill="none" stroke="{light if is_trial else ivory}" stroke-width="1.5"/>')
 backdrop(route(curve(4,'主8' if i==6 else '主6'),True))
 # Native dependency lines connect original quests. The art provides secondary route context.
 boxes=[]
 preview=[]
 s=raw.decode('utf8').split('\tquests: [',1)[1]
 icons=re.findall(r'^\t{3}icon: "([^"]+)"',s,re.M)
 assert len(icons)==5
 def record(slot,label,state,x=None,y=None,n=None,icon=''):
  entry={'page':key,'slot':slot,'label':label,'state':state,'icon':icon}
  if x is not None:entry.update(px=x,py=y,x=(x-960)/80,y=(y-540)/80)
  if n:entry.update(n)
  all_points.append(entry)
 for j,(x,y,size) in enumerate(layout[i]):
  n=original[j]
  icon=icon_override.get((i,j),icons[j])
  h=size*40+4
  boxes.append((x-h,y-h,x+h,y+h))
  span=(h+11)*math.sqrt(2)
  backdrop(f'<g transform="translate({x} {y})">'+line(polygon(4,span,45),gold,2)+line(polygon(4,span+7,45),light,1,.65)+''.join(star(a,b,6,ivory) for a,b in [(0,-h-15),(0,h+15),(-h-15,0),(h+15,0)])+'</g>')
  if j in native_quantities[i]:
   backdrop(engrave_amount(x,y+h+24,native_quantities[i][j]))
  preview.append(circle(x,y,size*34,gold,2,1,'#102232')+sprite(icon,x,y,size*60))
  manifest[filename]['quests'][n['id']]={'x':(x-960)/80,'y':(y-540)/80,'size':size,'icon':icon}
  record(by_index.get(j,'原协会' if j==4 else '仅正式包'),n['title'],'真实 FTB',x,y,{**n,'size':size},icon)
 for slot,x,y,icon in hints[i]:
  radius=27
  assert all(not (a-radius<x<c+radius and b-radius<y<d+radius) for a,b,c,d in boxes),(key,slot)
  quantity=static_quantities[i].get(slot,0)
  if quantity:
   backdrop(f'<g transform="translate({x} {y})">'+circle(0,0,52,light,1.2,.75,'#0c1a25')+line(polygon(8,59,22.5),gold,1,.7)+'</g>')
   backdrop(sprite(icon,x,y,74))
   backdrop(engrave_amount(x,y+65,quantity))
  else:
   backdrop(f'<g transform="translate({x} {y})">'+line('M-26 -14V-24H-14 M14 -24H26V-14 M26 14V24H14 M-14 24H-26V14',light,1,.55)+'</g>')
   backdrop(sprite(icon,x,y,49))
   backdrop(line(f'M{x-12} {y+28}H{x+12}',light,1.4,.65)+star(x,y+28,3,light))
  record(slot,plan.get(slot,[None,'同系任选 · 获取来源提示'])[1],'静态提示，无任务',x,y,icon=icon)
 known=set(graph_slots)
 for alias,target in aliases_by_page.get(key,{}).items():
  x,y=points[target]
  record(alias,plan[alias][1],f'复用 {target} 画位，无任务',x,y,icon='experience_bottle')
 assert set(plan)==known,key
 for slot,label,kind,code,tip in plan.values():
  if slot not in matches[i]:
   differences.append({'page':key,'slot':slot,'label':label,'basis':code,'state':'复用画位' if slot in aliases_by_page.get(key,{}) else '静态提示','note':tip})
   if slot not in known:record(slot,label,'制表留档，本页无独立任务',icon=code)
 holes=''.join(f'<rect x="{a}" y="{b}" width="{c-a}" height="{d-b}" fill="black"/>' for a,b,c,d in boxes)
 overlay=f'<defs><mask id="quest_holes"><rect width="1920" height="1080" fill="white"/>{holes}</mask></defs><g mask="url(#quest_holes)">'+''.join(svg[1:])+'</g>'
 for name,content in [('透明装饰',overlay),('审阅',scenery()+overlay+''.join(preview))]:
  result=svg[0]+content+'</svg>'
  assert not re.search(r'<text\b',result)
  ElementTree.fromstring(result)
  Path(key+name+'.svg').write_text(result,'utf8')
def write_table(file,rows,keys):
 with Path(file).open('w',encoding='utf-8-sig',newline='') as f:
  t=csv.DictWriter(f,keys,extrasaction='ignore',delimiter='\t')
  t.writeheader();t.writerows(rows)
write_table('坐标对照.tsv',all_points,['page','slot','label','state','icon','px','py','x','y','size','id','requires','check','count'])
write_table('差异.tsv',differences,['page','slot','label','basis','state','note'])
Path('法杖配方.json').write_text(json.dumps(dict(zip([f'M{i}' for i in range(1,8)],recipe_sets)),ensure_ascii=False,indent=2),'utf8')
Path('实装清单.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2),'utf8')

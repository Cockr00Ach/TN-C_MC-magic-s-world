from pathlib import Path as P
import sys,json,re,zipfile,io,base64,hashlib,shutil,nbtlib,os
g=P(sys.argv[1]);q=g/'config/ftbquests/quests/chapters';o=P('questbook/dawn/mage')
jar=g/'mods/tnc-1.0.0.jar'
z=zipfile.ZipFile(jar)
m=P('modpack')/g.name/'kubejs'
stage=P('build/mage7/instance')
assets=stage/'kubejs/assets/tnc/textures/item/dawn'
assets.mkdir(parents=True,exist_ok=True)
def emit(path,data):
 p=stage/path;p.parent.mkdir(parents=True,exist_ok=True)
 p.write_text(data,'utf8')
def dump(x):return json.dumps(x,ensure_ascii=False,indent=2)
raw=json.loads((o/'routes.json').read_text('utf8'))
first=json.loads((o/'M1.json').read_text('utf8'))
pages=[dict(i=1,rank='初级',title='第一缕魔力',n=[dict(k=t['item'],title=t['name'],desc=t['description'],xy=t['xy'],id=t['id']) for t in first['nodes']],e=[(i,j) for seq in first['visualOnly'] for i,j in zip(seq,seq[1:])])]+raw['pages']
for k in 'arcwood_blank arcwood_rod loom_filament paper_bark page_fern_fiber rune_vellum pure_iron_crystal dewgrass_thread foldleaf_film cycle_sandgrain resonance_gel amber_varnish'.split():
 shutil.copyfile(o/'art'/(k+'.png'),assets/(k+'.png'))
 name='models/item/'+k+'.json'
 old=z.read('assets/tnc/'+name).decode('utf8')
 model=json.loads(old)
 gui=dict(parent='minecraft:item/generated',textures=dict(layer0='tnc:item/dawn/'+k))
 if 'elements' in model:
  emit('kubejs/assets/tnc/models/item/condense_held/'+k+'.json',old)
  gui=dict(loader='forge:separate_transforms',textures=dict(particle=model['textures'].get('particle','tnc:item/dawn/'+k)),base=dict(parent='tnc:item/condense_held/'+k),perspectives=dict(gui=gui))
 emit('kubejs/assets/tnc/'+name,dump(gui))
startup='startup_scripts/warrior_boss_materials.js'
assert (g/'kubejs'/startup).read_text('utf8')==(m/startup).read_text('utf8')
emit('kubejs/'+startup,(m/startup).read_text('utf8').replace('七元素终局首领任选其一','七元素首领共用掉落，神杖另验七战'))
wins={t['target']:t['target'].split(':')[1] for p in pages for t in p['n'] if 'target'in t}
assert len(wins)==18
for k in list(wins.values())+['study_3','study_5','sample']:
 criteria={'done':{'trigger':'minecraft:impossible'}}
 if k=='sample':criteria={e[-1]:{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':['minecraft:'+e[-1]],'count':{'min':4}}]}} for e in raw['elements']}
 emit('kubejs/data/tnc/advancements/mage_path/'+k+'.json',dump({'criteria':criteria,'requirements':[list(criteria)]}))
salvage='server_scripts/warrior_boss_materials.js'
s=(m/salvage).read_text('utf8')
anchor="  mob.persistentData.putBoolean('tncWarSalvaged',true)"
if 'tnc:mage_path/' not in s:
 assert s.count(anchor)==1
 s=s.replace(anchor,anchor+'\n  var seal = '+json.dumps(wins)+'[key]\n  if (seal) p.server.runCommandSilent("advancement grant "+p.username+" only tnc:mage_path/"+seal)')
assert (g/'kubejs'/salvage).read_text('utf8') in (s,(m/salvage).read_text('utf8'))
emit('kubejs/'+salvage,s)
def item(k):
 if k in ('faith_part','faith_essence'):return 'netherman:'+k
 if k.startswith('tnc:item/'):return 'tnc:'+k.split('/')[-1]
 if ':'in k:return k.replace('minecraft:item/','minecraft:')
 if 'assets/tnc/models/item/'+k+'.json' in z.namelist():return 'tnc:'+k
 return 'minecraft:'+k
for p in pages[1:]:
 i=p['i'];n=p['n']
 for variant in (raw['elements'] if i==2 else [['','','','core']]):
  ids=[]
  for j in {2:[0,6],3:[0,3,6,9,15],4:[0,3,6,10],5:[0,3,6,12],6:[0,3,6,9,13],7:[0,15,18,21]}[i]:
   ids += [item(n[j]['k'])]*({(4,10):3,(7,18):4}.get((i,j),1))
  if i==2:ids+=['minecraft:'+variant[-1]]*4
  assert len(ids)<=9
  emit('kubejs/data/tnc/recipes/mage_path/crystal_'+str(i)+'_'+variant[-1]+'.json',dump(dict(type='minecraft:crafting_shapeless',ingredients=[dict(item=t)for t in ids],result=dict(item='tnc:mana_crystal_'+str(i)))))
from nbtlib import Compound,List,String,Double,Byte,Long,Int
def val(x):
 if isinstance(x,dict):return Compound({k:val(v) for k,v in x.items()})
 if isinstance(x,list):return List([val(v) for v in x])
 if isinstance(x,bool):return Byte(x)
 if isinstance(x,int):return Int(x)
 if isinstance(x,float):return Double(round(x,5))
 return String(x)
items={1:[0,1,2,5,6,7,8,9,17,18,19,20,21,22,23,24,25,26,27,28,29,30,31],2:[0,1,3,5,6,7,8,9,22,23],3:[9,10,11,12,13,14,15],4:[6,9,10,11,12,14,15,23,24],5:[6,8,9,10,11,12,13,15],6:[9,10,11,12,13,16,18,26,27],7:[0,18,21,23,25,26,34,35]}
overrides={(2,9):'magic_forge',(3,14):'root_vat',(4,15):'thermal_pitcher',(5,8):'breath_collector',(6,11):'magic_forge',(7,24):'magic_forge'}
allids=set(); prev=None
for p in pages:
 i=p['i'];n=p['n'];stem='om_review_mage'+['','','_expert','_hero','_king','_saint','_god','_legend'][i]
 file=stem+'.snbt';source=(q/file).read_text('utf8')
 old={}
 for block in re.split(r'\n\s*\{\s*\n',source):
  a=re.search('advancement: "(tnc:ftb_origin/.*?)"',block)
  ids=re.findall(r'\bid: "([0-9A-F]{16})"',block)
  if a and len(ids)>=2:old.setdefault(a[1].split('/')[-1],ids[:2])
 chapter=re.search(r'\n\tid: "(.*?)"',source)[1]
 ranks='guild_rank_'+str(i-1)
 assert ranks in old,old
 quest=[]
 for j,t in enumerate(n):
  k=overrides.get((i,j),t['k'])
  adv=None
  if i==1:
   tag={3:'wand_1',4:ranks,10:'enter_library',11:'read_element',16:'dawn_planks'}.get(j)
  elif t['kind']=='职称':tag=ranks
  elif t['kind']=='阶段成果' and i in (2,4,6,7):tag='wand_'+str({2:2,4:3,6:4,7:5}[i])
  else:tag=None
  uid='0D7'+str(i)+('%010X'%j)
  qid,tid=old.get(tag,[t.get('id') or uid+'01',uid+'02'])
  if i==1 and t.get('id') and not tag:
   orig=source.partition('id: "'+qid+'"')[2]
   if orig:tid=re.search(r'id: "(.*?)"',orig)[1]
  if tag:adv='tnc:ftb_origin/'+tag
  if i==2 and j==10:adv='tnc:mage_path/sample'
  if t.get('kind')=='阶段成果' and i in (3,5):adv='tnc:mage_path/study_'+str(i)
  if 'target' in t:adv='tnc:mage_path/'+wins[t['target']]
  pic=item(k)
  if k=='coin_gold':pic='tnc:gold_coin'
  if k.startswith('minecraft:block/'):pic={'minecraft:block/fern':'minecraft:fern','minecraft:block/sunflower_front':'minecraft:sunflower','minecraft:block/pointed_dripstone_up_tip':'minecraft:pointed_dripstone'}[k]
  if k.startswith('minecraft:item/compass'):pic='minecraft:compass'
  if k.startswith('minecraft:item/clock'):pic='minecraft:clock'
  if k=='minecraft:item/filled_map':pic='minecraft:map'
  if k=='tnc:item/gear/astral_hat_2':pic='tnc:astral_hat_2'
  if tag==ranks:pic='tnc:mana_crystal_'+str(i)
  if (assets/(k+'.png')).exists():pic='tnc:'+k
  if (i,j)==(4,12):pic='tnc:jaw_crusher'
  if (i,j)==(7,22):pic='minecraft:wither_skeleton_skull'
  if (i,j)==(1,0):pic='tnc:season_handbook'
  if (i,j)==(1,13):pic='tnc:forbidden_scroll'
  if (i,j)==(1,14):pic='tnc:storm_crystal'
  def task(kind,**kw):return dict(type=kind,id=tid,**kw)
  tasks=[]
  if adv:tasks.append(task('advancement',advancement=adv,criterion=''))
  if j in items[i] or t.get('kind') in ('战利品','拟制水晶'):
   count=int((re.findall(r'×(\d+)',t['title'])or['1'])[0])
   if i==1 and j==6:count=4
   if i==6 and j==12:count=1
   if tasks:tid=uid+'03'
   tasks.append(task('item',item=item(k),consume_items=False,count=count))
  if not tasks:tasks=[task('checkmark')]
  desc=t['desc'].replace('拟向','向').replace('拟按','按').replace('七条路线可在图上方切换。','').replace('下方元素表会显示当前采集方式。','').replace('此前','此前')
  if i==2 and 10<=j<=14:desc='水用海晶碎片，火用烈焰粉，雷用紫水晶碎片，风用羽毛，土用下界石英，光用荧石粉，暗用末影珍珠。选同种四份。' if j in (10,12) else desc
  if i>1 and t['kind']=='拟制水晶':desc='工作台无序合成。'+p['recipe'].replace('七首领本人参战记录全齐 ＋ ','')+'。'+('七项战绩另由莉娅核验。' if i==7 else '')
  if i in (3,5) and t['kind']=='阶段成果':desc='晋升并取得本章全部战绩后，手持本阶水晶对空潜行右击，消耗一枚。'+desc
  if 'target'in t:desc+=' 生存模式亲自取得击杀归属，开启生物战利品。'
  if tasks[0]['type']=='checkmark':desc+='  &7阅毕或练习后手动勾选。'
  if i==1:x,y=t['xy']
  else:x,y=(t['x']-840)/60,(t['y']-472.5)/60
  size=(1.92 if j==3 else 1.13) if i==1 else t['r']/30
  quest.append(dict(id=qid,icon=pic,title=t['title'],description=[desc],x=float(x),y=float(y),size=float(size),shape='hexagon' if size>1.5 else 'circle',tasks=tasks))
 for a,b in p['e']:
  if i==1 and b==21:continue
  quest[b].setdefault('dependencies',[]).append(quest[a]['id'])
 if prev:
  j=next(j for j,t in enumerate(n) if t.get('kind')=='阶段成果')
  quest[j]['dependencies'].append(prev)
 prev=quest[3 if i==1 else j]['id']
 ch=dict(default_hide_dependency_lines=False,default_quest_shape='',filename=stem,group='0C9AEE79324D0698',icon='tnc:mana_crystal_'+str(i),id=chapter,images=[dict(height=15.75,image='tnc:textures/quest/dawn/forge.png',rotation=0.,width=28.,x=0.,y=0.)],order_index=i,quest_links=[],quests=quest,title='&d&l'+p['rank']+' · '+p['title'])
 data=val(ch)
 for t in data['quests']:
  for u in t['tasks']:
   if 'count'in u:u['count']=Long(u['count'])
 text='\n'.join(l.rstrip() for l in data.snbt(indent=2).splitlines())
 assert nbtlib.parse_nbt(text)==data
 for key in re.findall(r'\bid: "([0-9A-F]+)"',text):
  assert key not in allids and len(key)==16,key
  allids.add(key)
 emit('config/ftbquests/quests/chapters/'+file,text+'\n')
 print(stem,len(quest),len(allids))
import subprocess
for script in stage.rglob('*.js'):subprocess.run(['node','--check',str(script)],check=True)
files=list(stage.rglob('*.snbt'))
assert len(files)==7 and len(allids)==400
quests={t['id']:t for f in files for t in nbtlib.parse_nbt(f.read_text('utf8'))['quests']}
assert len(quests)==191
known=set()
while len(known)<len(quests):
 more={key for key,t in quests.items() if key not in known and set(t.get('dependencies',[]))<=known}
 assert more
 known.update(more)
for t in quests.values():
 for task in t['tasks']:
  if 'advancement' in task:
   a='data/tnc/advancements/'+task['advancement'][4:]+'.json'
   assert a in z.namelist() or (stage/'kubejs'/a).exists(),a
 pic=t['icon']
 if pic.endswith('.png'):assert (stage/'kubejs/assets/tnc'/pic[4:]).exists() or (g/'kubejs/assets/tnc'/pic[4:]).exists()
 if pic.startswith('tnc:') and not pic.endswith('.png'):assert 'assets/tnc/models/item/'+pic[4:]+'.json' in z.namelist(),pic
for f in stage.rglob('*.json'):json.loads(f.read_text('utf8'))
assert len(list((stage/'kubejs/data/tnc/recipes').rglob('*.json')))==12
print('checks OK',len(quests),sum(u['type']=='checkmark' for t in quests.values() for u in t['tasks']))
if '--install' in sys.argv:
 assert hashlib.sha256(jar.read_bytes()).hexdigest()=='038ba37e4d452cf2019678749b59db601fc1b938b9d67d8ee734421731945cbd'
 candidate=jar.with_suffix('.pending')
 with zipfile.ZipFile('build/mage7/production.jar') as prod:
  prefix='com/tnc/tnc/adventure/'
  keys=[prefix+k+'.class' for k in ('ElementWands','AdventureService','MagePath')]
  patch={k:prod.read(k) for k in keys}
  assert b'm_77762_' in patch[keys[1]] and b'setDirty' not in patch[keys[1]]
  with zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=2) as new:
   for k in z.namelist():
    if k not in patch:new.writestr(k,z.read(k))
   for k,b in patch.items():new.writestr(k,b)
 with zipfile.ZipFile(candidate) as new:
  assert set(new.namelist())==set(z.namelist())|set(keys)
  assert all(new.read(k)==z.read(k) for k in z.namelist() if k not in patch)
  assert all(new.read(k)==patch[k] for k in keys)
 z.close()
 for p in stage.rglob('*'):
  if p.is_file():
   r=p.relative_to(stage)
   dst=g/r
   repo=(m.parent/r if r.parts[0]=='kubejs' else P('questbook/dawn')/p.name)
   for target in [repo,dst]:
    target.parent.mkdir(parents=True,exist_ok=True)
    shutil.copyfile(p,target)
    assert target.read_bytes()==p.read_bytes()
 os.replace(candidate,jar)
 print('installed',hashlib.sha256(jar.read_bytes()).hexdigest())

"""Build server-side expedition offers from reviewed records, fail closed on missing data."""
import csv,json,re,sys,zipfile,collections
from pathlib import Path
base=Path(__file__).resolve().parent
mods=Path(sys.argv[1])/'mods'
rows=list(csv.reader((base.parent/'docs/commission-curation/新增远征委托.csv').open(encoding='utf-8-sig')))[1:]
data=base/'resources/data/tnc'
files=set()
for jar in mods.glob('*.jar'):
 with zipfile.ZipFile(jar) as z:
  files.update(n for n in z.namelist() if n.startswith('data/') and n.endswith('.json'))
offers={}
generated={}
def emit(key,value):
 assert key not in generated,key
 generated[key]=json.dumps(value,ensure_ascii=False,indent=2)+'\n'
def path(t,k):
 ns,p=t.split(':')
 return f'data/{ns}/{k}/{p}.json'
def clean(text):
 return re.sub('(?:队伍归属待测|掉率未测|具体技能待测|新区域生成和地图定位待实测|生成方式待测|攻略待测|后篇暂缓)[。，]?','',text).replace('，。','。').replace('，。','。').strip('，')
for r in rows:
 name,kind,t=r[1],r[12],r[13]
 if '暂缓' in r[16] or kind=='辅助' or t in {'world:unicorn','mokels_bossfight_saphyra:flask_of_healinglvltwo'}:continue
 key='exp_'+t.replace(':','_').replace('/','_')
 story=r[8]
 if kind=='事件':
  task=t.removeprefix('tnc:plan_')
  if task.startswith('smith_'):
   recipe=task[6:].replace('_boots','_shoes').replace('_shovel','_spade')+'_from_ancient'
  elif task in {'hungry_soul_sand','charged_soul_sand','charged_corpse_sand','corpse_sand_from_soul_sand','soul_candles','cosmic_torch'}:recipe=task
  elif task=='ancient_slag':recipe='ancient_slag_blasting'
  else:recipe=None
  if task.startswith(('fog_','eclipse_','read_','summon_','convert_','chart_')) or task in {'doom_skull_focus','nether_draugr_focus'} or task in {'kinora_heal','kinora_echo'}:
   emit('advancements/expedition/'+task,dict(criteria=dict(witness=dict(trigger='minecraft:impossible'))))
   kind='advancement';t='tnc:expedition/'+task
   goal='解除雾锁' if task.startswith('fog_') else '放置星体模型' if task.startswith('eclipse_') else '救起守卫' if task=='kinora_heal' else '吹笛唤出回响'
   if task.startswith('chart_'):goal='在下界使用对应地图'
   elif task.startswith(('summon_','convert_')) or task.endswith('_focus'):
    goal='本人完成黑暗祭坛仪式'
    assert any(p in files for p in ['data/netherstorm/recipes/goety/'+task+'.json','data/netherstorm/recipes/goety/ritual/'+task+'.json'])
   elif task.startswith('read_'):
    goal='答对手册试题'
    story=story.splitlines()[-1]+' 在聊天栏输入 /omstudy '+task[5:]+' ，一分钟内点击答案。无需变身。'
   elif r[7] not in story: story=r[7]+story
  elif task=='duck_raid':
   kind='kill';t='duckensinvasion:commaner_duckfighting';goal='击败战斗形态的指挥官'
  elif task=='wingseye':
   kind='observe';t='world:wingseye';goal='十二格内正面观察飞眼';story=r[7]+story
  elif task=='fortress_overlord':
   kind='observe';t='netherstorm:overlord';goal='十二格内正面观察领主';story='在下界用结构指南针搜下界要塞（minecraft:fortress）。搜查主厅第三组房间，先清侧翼，留好退路。隔十二格以内正对活着的领主，视线不要被遮挡。无须取得火钥匙。'
  elif not recipe:continue
  if recipe:
   rid='netherstorm:'+recipe
   assert path(rid,'recipes') in files
   emit('advancements/expedition/'+recipe,dict(criteria=dict(craft=dict(trigger='minecraft:recipe_crafted',conditions=dict(recipe_id=rid)))))
   kind='advancement';t='tnc:expedition/'+recipe
   goal='亲自按指定配方取出成品'
 elif kind=='advancement':
  assert path(t,'advancements') in files,t
  goal='取得本人进度 · '+t.split(':')[1]
 else:
  if kind=='structure':assert path(t,'worldgen/structure') in files,t
  goal={'structure':'进入'+r[5]+'范围','boss':'参与击败','observe':'十二格内正面观察','kill':'亲手击杀','item':'背包持有，不扣除'}[kind]
  if kind!='structure':goal+=' · '+t.split(':')[1]
 if r[6] and r[6] not in story and ':' in r[6] and ' ' not in r[6]:
  story='在'+r[3]+'用指南针搜'+r[5]+'（'+r[6]+'）。'+story
 if not r[13].startswith('tnc:plan_read_') and r[10] not in ('无首领。','无。','无','—') and '待测' not in r[10] and '未证' not in r[10] and r[10] not in story:story+=r[10]
 if kind=='advancement' and r[12]!='事件':
  if r[0]=='Bossominium':story+=('唤醒后取得对应进度即可，不必击杀。' if '唤醒' in name else '击败后请确认自己获得了对应进度。')
  elif '待' not in r[9] and '拟' not in r[9]:story+=r[9]
 if not r[13].startswith('tnc:plan_read_') and len(story)<148 and not re.search('待|未证|勿承诺|暂缓|不发单|未测|无首领|未核|未查',r[11]) and r[11] not in story:story+=r[11]
 coins,xp=map(int,r[14].split('/'))
 level=max(3,min(41,round(coins/24)))
 if r[0] in {'Netherstorm','End City Remastered'}:level=max(16,level)
 if r[0]=='Ronova':level=41
 if r[13].startswith('tnc:plan_read_'):level=36
 assert key not in offers and re.fullmatch('[a-z0-9_]+',key)
 offers[key]=name
 emit('commissions/'+key,dict(title=name,story=clean(story),kind=kind,target=t,count=1,level=level,coins=coins,xp=xp,cooldown_seconds=86400,goal=goal))
for k,s in generated.items():
 p=data/(k+'.json');p.parent.mkdir(parents=True,exist_ok=True);p.write_text(s,encoding='utf8')
assert {p.relative_to(data).as_posix()[:-5] for p in data.rglob('*.json')}==set(generated)
print(len(offers),len(generated)-len(offers))

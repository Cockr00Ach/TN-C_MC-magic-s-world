"""Compare the published chapter, planned beats, recipes and machine assets."""
import csv,json,hashlib,sys,zipfile
from pathlib import Path
root=Path('questbook/dawn/four')
pack=Path('modpack/元素觉醒1.4.3-魔改版-20260915')
chap='config/ftbquests/quests/chapters/om_realm.snbt'
src=Path('src/main/resources')
q=json.loads((pack/chap).read_bytes())['quests']
def uid(k):return '0'+hashlib.sha256(('om_realm/'+k).encode()).hexdigest()[:15].upper()
byid={x['id']:x for x in q}
alias=dict(charge='fiend_core',reserve='deep_bank',anchor='world_root',marker='symbiosis_marker',nether='first_lamp',mech='mana_mech',aegis='star_aegis',satellite='root_satellite',end='first_bud',garden='nursery',gun='mech_spellgun',rail='lightning_rail',junction='root_junction',relay='return_home',stop='wind_brake',zero='zero_spellgun')
rows=[r for r in csv.reader((root/'routes.csv').read_text('utf-8-sig').splitlines()) if r[0]=='无魔之地']
assert len(rows)==49,len(rows)
mapped={uid(alias.get(r[2],r[2])):r[5] for r in rows}
assert len(mapped)==49 and mapped.keys()<=byid.keys()
def intersect(a,b,c):
 return (b['x']-a['x'])*(c['y']-a['y'])-(c['x']-a['x'])*(b['y']-a['y'])
edges=[(byid[e],v) for v in q for e in v['dependencies']]
for j,(a,b) in enumerate(edges):
 for c,d in edges[:j]:
  if intersect(a,b,c)*intersect(a,b,d)<0 and intersect(c,d,a)*intersect(c,d,b)<0:
   print('crossing',a['title'],b['title'],c['title'],d['title'])
with (root/'realm-check.csv').open('w',encoding='utf-8-sig',newline='') as f:
 w=csv.writer(f)
 w.writerow(['原规划','实装任务','任务ID','判定','目标','前置','X','Y','测试说明'])
 for a in q:
  t=a['tasks'][0]
  w.writerow([mapped.get(a['id'],'扩展'),a['title'],a['id'],t['type'],t.get('item',t.get('advancement')),' / '.join(byid[i]['title'] for i in a['dependencies']),a['x'],a['y'],' '.join(a['description'])])
print(len(mapped),'planned',len(q),'tasks',len(edges),'edges')
if len(sys.argv)>1:
 game=Path(sys.argv[1])
 for name in (chap,'kubejs/assets/tnc/textures/quest/realm.png'):
  assert (game/name).read_bytes()==(pack/name).read_bytes()
 with zipfile.ZipFile(game/'mods/tnc-1.0.0.jar') as z:
  for a in q:
   if a['icon'].startswith('tnc:'):assert 'assets/tnc/models/item/'+a['icon'][4:]+'.json' in z.NameToInfo,a['icon']
   if 'advancement' in a['tasks'][0]:
    path='data/tnc/advancements/'+a['tasks'][0]['advancement'][4:]+'.json'
    assert 'performed' in json.loads(z.read(path))['criteria']
  for k in 'deep_bank world_root root_junction root_satellite artificial_sun sun_halo sun_orb'.split():
   file='assets/tnc/models/block/'+k+'.json'
   assert z.read(file)==(src/file).read_bytes()
  print('Installed chapter, art, icons, advancement criteria and block models checked.')

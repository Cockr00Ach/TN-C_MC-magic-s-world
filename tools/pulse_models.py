from pathlib import Path
exec(Path('tools/hearth_models.py').read_text().split('feet();disk')[0])
# The edited Blockbench assembly is authoritative. Keep moving surfaces separate.
raw=json.loads((O/'pulse_assembly.bbmodel').read_bytes())
moving={e['uuid'] for e in json.loads((O/'pulse_ram.bbmodel').read_bytes())['elements']}
assert len(moving)==10 and moving.issubset({e['uuid'] for e in raw['elements']})
def convert(e):
 faces={k:dict(uv=[n/4 for n in v['uv']],texture='#skin',**({'rotation':v['rotation']} if v.get('rotation') else {})) for k,v in e['faces'].items() if v.get('texture')==0}
 part={'name':e['name'],'from':e['from'],'to':e['to'],'faces':faces}
 for axis,angle in zip('xyz',e.get('rotation',[])):
  if angle:
   assert 'rotation' not in part and angle in [-45,-22.5,22.5,45]
   part['rotation']=dict(origin=e['origin'],axis=axis,angle=angle)
 return part
def mesh(motion):
 parts=[convert(e) for e in raw['elements'] if (e['uuid'] in moving)==motion]
 for e in parts:
  if 'rotation' in e:continue
  for j,d in enumerate('west east down up north south'.split()):
   ax=j//2
   if any(f!=e and 'rotation' not in f and e[['from','to'][j%2]][ax]==f[['to','from'][j%2]][ax] and all(f['from'][k]<=e['from'][k] and f['to'][k]>=e['to'][k] for k in range(3) if k!=ax) for f in parts):
    e['faces'].pop(d,None)
 return dict(parent='minecraft:block/block',textures=dict(skin='tnc:block/rootworks',particle='tnc:block/rootworks'),elements=parts)
body=mesh(False);ram=mesh(True)
write('assets/tnc/models/block/pulse_press.json',body)
write('assets/tnc/models/block/pulse_ram.json',ram)
write('assets/tnc/models/item/pulse_press.json',dict(body,elements=body['elements']+ram['elements']))
write('assets/tnc/blockstates/pulse_press.json',dict(variants={'':dict(model='tnc:block/pulse_press')}))
write('data/tnc/loot_tables/blocks/pulse_press.json',json.loads((R/'data/tnc/loot_tables/blocks/life_tree.json').read_text().replace('life_tree','pulse_press')))
recipe('pulse_press','tnc:radiant_gold*4 tnc:chime_bobbin tnc:radiant_thread*2')
names['block.tnc.pulse_press']='共鸣锻压机'
for y in (3,13):
 disk(5,y,1,10,2)
 disk(7,y+(.75 if y==3 else -.75),.5,9,2)
for i in range(8):disk([14,13,12,13][i%4],4.5+i,1,7+i%2,1)
b(9,8,8,8,1.6,1.6,8.2,'seal',45)
export('chime_bobbin','响绒线轴','tnc:arcwood_rod tnc:resonant_fleece tnc:dewgrass_thread',False)
f=R/'data/tnc/recipes/hearth/chime_bobbin.json'
o=json.loads(f.read_bytes());o['result']['count']=2;write(f.relative_to(R),o)
b(12,8,8,8,8,8,5,'gem',45)
b(13,8,8,8,6,6,5.5,'gem',45)
b(14,8,8,8,4,4,6,'gem',45)
b(15,8,8,8,1.5,3.5,6.2,'spark')
for d in (-1,1):
 for e in (-1,1):
  b(6,8+d*4,8+e*3,8,1,5.5,4,'claw',45*d*e)
  b(7,8+d*5.7,8+e*1.5,8,1,2.5,4.5,'claw')
 b(9,8,8+d*6,8,1.7,1.7,2,'star',45)
export('pulse_core','兽鸣脉核','',False)
exec("for loc in "+Path("tools/hearth_models.py").read_text().split("for loc in ")[-1])

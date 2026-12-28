"""Read-only model audit. Do not infer socket depths from the retired bodies."""
from pathlib import Path
import json
A=Path('src/main/resources/assets/tnc')
def read(s):return json.loads((A/(s+'.json')).read_text())
def verify(name):
 m=read('models/'+name)
 for t in m['textures'].values():assert (A/'textures'/(t.split(':')[1]+'.png')).is_file()
 for e in m['elements']:
  assert all(0<=x<y<=16 for x,y in zip(e['from'],e['to']))
  assert e.get('rotation',{}).get('angle',0) in (0,22.5,45,-22.5,-45)
  for f in e['faces'].values():
   assert f['texture'][1:] in m['textures'] and all(0<=x<=16 for x in f['uv'])
 return m['elements']
for tier in ('mana','radiant','star'):
 name=tier+'_thread'
 verify('item/'+name)
 core=verify('block/fiber_'+name+'_core')[0]
 state=read('blockstates/'+name)
 for k,d in enumerate('west east down up north south'.split()):
  key='block/fiber_'+name+'_'+d
  assert any(part.get('when')=={d:'true'} and part['apply']=={'model':'tnc:'+key} for part in state['multipart'])
  es=verify(key)
  i=k//2
  spans=sorted((e['from'][i],e['to'][i]) for e in es)
  assert spans[0][0]==(core['to'][i] if k%2 else 0)
  assert spans[-1][1]==(16 if k%2 else core['from'][i])
  assert all(x[1]==y[0] for x,y in zip(spans,spans[1:]))
 print(name,'6 continuous arms')
for n in ['mana_sawmill','mana_sawmill_stock','mana_sawmill_blade','mana_extractor','meal_dryer','mana_pulp_press','mist_loom']:
 print(n,len(verify('block/'+n)))
print('No machine socket fit claim until the integration pass.')

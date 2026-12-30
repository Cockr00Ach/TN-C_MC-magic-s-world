"""Forge workbench models and grouped Blockbench source. No ports or blockstate changes."""
import json,base64,uuid
from pathlib import Path
A=Path('src/main/resources/assets/tnc/models/block')
O=Path('art/dawn-machines')
png='data:image/png;base64,'+base64.b64encode((O/'foundry.png').read_bytes()).decode()
E=[]
def b(i,x,y,z,w,h,d,g='frame',r=0):
 uv=[i%4*4,i//4*4,i%4*4+4,i//4*4+4]
 lo=[round(c-v/2,4) for c,v in zip([x,y,z],[w,h,d])]
 hi=[round(c+v/2,4) for c,v in zip([x,y,z],[w,h,d])]
 assert min(lo)>=0 and max(hi)<=16
 e={'name':g+'_'+str(len(E)),'from':lo,'to':hi,'faces':{f:dict(uv=uv,texture='#skin') for f in 'west east up down north south'.split()}}
 if r:e['rotation']=dict(axis='z',angle=r,origin=[x,y,z])
 E.append(e)
def save(n):
 assert len(E)<=75
 groups={};cubes=[]
 for e in E:
  g=e['name'].split('_')[0]
  def uid(s):return str(uuid.uuid5(uuid.NAMESPACE_URL,n+s))
  groups.setdefault(g,dict(name=g,uuid=uid(g),origin=[8,8,8],children=[]))['children'].append(uid(e['name']))
  faces={k:dict(texture=0,uv=[v*4 for v in f['uv']]) for k,f in e['faces'].items()}
  rot=e.get('rotation',{})
  cubes.append(dict(e,type='cube',uuid=uid(e['name']),faces=faces,origin=rot.get('origin',[8,8,8]),rotation=[0,0,rot.get('angle',0)]))
  if rot:continue
  for j,d in enumerate('west east down up north south'.split()):
   ax=j//2
   if any(f!=e and 'rotation' not in f and e[['from','to'][j%2]][ax]==f[['to','from'][j%2]][ax] and all(f['from'][k]<=e['from'][k] and f['to'][k]>=e['to'][k] for k in range(3) if k!=ax) for f in E):del e['faces'][d]
 print(n,len(E),sum(len(e['faces']) for e in E))
 (A/(n+'.json')).write_text(json.dumps(dict(parent='minecraft:block/block',textures=dict(skin='tnc:block/dawn_foundry',particle='tnc:block/dawn_foundry'),elements=E),indent=2)+'\n')
 (O/(n+'.bbmodel')).write_text(json.dumps(dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name=n,resolution=dict(width=64,height=64),elements=cubes,outliner=list(groups.values()),textures=[dict(name='foundry.png',source=png,uuid=uid('atlas'),id='0',internal=True,width=64,height=64,uv_width=64,uv_height=64)])))
 E.clear()
# screw press with deckle, damp pulp, bronze flywheel and descending ram
for x in [2,14]:
 b(4,x,.7,8,3.5,1.4,13)
 b(1,x,7.2,8,2,11.6,2.6)
 for y in [3.6,12.35]:b(6,x,y,8,2.5,.85,3)
 b(7,x,12.3,9.58,.62,.62,.25,r=45)
b(13,8,2.25,8,15,1.7,10)
b(4,8,3.4,8,9.8,.6,9.7)
b(14,8,3.92,8,9,.44,8.6,'pulp')
b(15,8,4.23,8.5,8,.18,8,'pulp')
for x in [3.35,12.65]:b(5,x,3.99,8,.45,.58,9)
b(4,8,7.4,8,9.5,.9,9,'ram')
b(2,8,8.18,8,8.7,.66,8.3,'ram')
b(10,8,10.42,8,1.6,3.82,1.6,'ram')
for y in [8.98,9.78,10.58,11.38]:b(3,8,y,8,2,.32,2,'ram')
b(1,8,12.35,8,9.5,1.7,2.55)
b(5,8,12.9,8,3,2.45,3)
b(6,8,14.65,8,10,.62,.72,'handle')
for x in [3,13]:b(4,x,14.65,8,1.25,1.65,1.25,'handle')
b(9,8,12.46,9.59,1,1,.2,r=45)
save('mana_pulp_press')
# insulated smoker with copper flue, striped heating grate and removable trays
for x in [3,13]:
 for z in [3,13]:b(4,x,.7,z,2,1.4,2)
b(3,8,2.95,8,13,3.1,12)
b(5,8,2.95,14.2,8,2.6,.4)
b(4,8,2.95,14.5,7,1.9,.2)
for x in range(5,12):b(7 if x%2 else 2,x,2.95,14.65,.45,1.35,.12,'embers')
for x in [2.3,13.7]:
 b(1,x,8,8,1.6,7,12)
 b(6,x,8,14.1,.45,7,.2)
b(4,8,8,2.4,9.8,7,.8)
for j,y in enumerate([5.1,7.4,9.7]):
 z=8.45 if j==1 else 7.7
 b(13,8,y,z,9.8,.42,9.8,'tray'+str(j))
 b(5,8,y+.18,z+5,9.8,.82,.38,'tray'+str(j))
 b(7,8,y+.2,z+5.4,2.6,.32,.5,'tray'+str(j))
 for x in [5,8,11]:b(2 if j==0 else 14,x,y+.57,z+2,2.15,.72,3.5,'tray'+str(j))
b(6,8,11.85,8,14,.7,13)
b(5,8,12.65,8,11,.9,10)
b(4,6,14.2,6,3.5,2.2,3.5)
b(6,6,15.45,6,4.4,.54,4.4)
b(4,6,15.8,6,2.6,.2,2.6)
b(9,10.5,13.38,10,2,.56,2)
save('meal_dryer')
# suspended crystal, split pole pieces and opposing coil windings
b(4,8,.8,8,13,1.6,11)
b(6,8,1.83,8,12,.46,10)
b(3,8,2.5,8,11,.88,9)
for x in [2.85,13.15]:
 b(4,x,7.65,8,2.25,9.41,3)
 for j in range(6):b(6 if j%2 else 5,x,4+j*.86,8,3.25,.67,4.25,'coil')
 b(5,x,12.4,8,3.1,1.2,4)
 b(7,x,12.4,10.2,.85,.85,.4,r=45)
 b(3,(x+8)/2,13.43,8,5.2,.86,2.8)
for y in [3.45,12.48]:
 b(5,8,y,8,4.6,1,4.6)
 b(9,8,y+(.7 if y<8 else -.7),8,3,.4,3,'lens')
b(4,8,14.3,8,3.4,.88,3.4)
b(6,8,14.97,8,2.3,.46,2.3)
b(8,8,8,8,4.2,4.2,2.15,'crystal',45)
b(9,8,8,9.13,3,3,.11,'crystal',45)
b(15,8,8.62,9.22,.66,1.2,.08,'crystal',45)
for x in [6,10]:b(7,x,2.6,12.62,.6,.48,.24)
save('mana_extractor')
# high warp loom, bright warp, dyed weft, removable shuttle
for x in [2,14]:
 b(1,x,.7,8,2.4,1.4,14)
 b(13,x,8,4,1.55,13.2,1.65)
 b(13,x,3.72,12,1.55,4.64,1.65)
 b(1,x,5,8,1.55,1,10)
 for y,z in [(13.4,4),(5.4,12)]:
  b(6,x,y,z,2,1.55,2)
  b(4,x,y,z+1.15,1,1,.3,r=45)
b(3,8,13.4,4,10,1.35,1.45)
b(15,8,13.4,4,8,1.96,2,'warp')
for j in range(11):b(9 if not j%3 else 15,4+j*.8,9.2,4.88,.19,8,.15,'warp')
b(1,8,8.22,4.52,10.6,.7,1.8,'reed')
b(6,8,8.22,5.49,9.4,.23,.14,'reed')
b(8,8,5.28,8.55,8,.35,7.4,'cloth')
for x in [4.35,11.65]:b(7,x,5.49,8.55,.26,.07,7.4,'cloth')
b(2,8,5.4,12,10,1.5,1.5)
b(8,8,5.4,12,8,2,2,'cloth')
b(9,8,5.4,13.05,7.9,.38,.1,'cloth')
b(5,8,5.89,7,4.8,.84,1.2,'shuttle')
b(15,8,6.47,7,2.25,.32,.84,'shuttle')
save('mist_loom')

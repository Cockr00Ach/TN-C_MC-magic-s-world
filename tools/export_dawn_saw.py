"""Export the editable foundry saw to Forge 1.20.1 block, item and moving parts."""
import json,math,shutil
from pathlib import Path
a=Path('src/main/resources/assets/tnc')
src=Path('art/dawn-machines')
shutil.copyfile(src/'foundry.png',a/'textures/block/dawn_foundry.png')
body=[];blade=[];stock=[]
def cube(out,name,lo,hi,uv,angle=0):
 e=dict(name=name,**{'from':lo,'to':hi},faces={d:dict(texture='#skin',uv=uv) for d in 'east west up down north south'.split()})
 if angle:e['rotation']=dict(axis='z',angle=angle,origin=[(x+y)/2 for x,y in zip(lo,hi)])
 out.append(e)
def box(out,name,x,y,z,w,h,d,i,r=0):
 u=i%4*4;v=i//4*4
 cube(out,name,[round(x-w/2,4),round(y-h/2,4),round(z-d/2,4)],[round(x+w/2,4),round(y+h/2,4),round(z+d/2,4)],[u,v,u+4,v+4],r)
def pos(p):return [round(x+y,4) for x,y in zip(p,[8,0,8])]
for e in json.loads((src/'sawmill.bbmodel').read_text())['elements']:
 n=e['name']
 if n.startswith('blade'):continue
 lo,hi=pos(e['from']),pos(e['to'])
 if n.startswith('stock'):
  lo[1]+=.1;hi[1]+=.1
 cube(stock if n.startswith('stock') else body,n,lo,hi,[v/4 for v in e['faces']['up']['uv']],e['rotation'][2])
# Octagonal steel disc, offset teeth at Forge-supported 22.5 degree intervals.
for j in range(4):
 box(blade,'steel',8,8.25,8,9.2 if j%2==0 else 3.81,3.81 if j%2==0 else 9.2,.34+j*.012,10,45 if j>=2 else 0)
for j in range(16):
 t=math.radians(j*22.5)
 r=(j+1)*22.5%90
 if r>45:r-=90
 box(blade,'tooth',8+4.85*math.cos(t),8.25+4.85*math.sin(t),8,1,.86,.29,11,r)
box(blade,'hub',8,8.25,8,2,2,.52,5,45)
# rear fork and overhead power bridge, above the entire swept radius
box(body,'upright',8,12.13,14.22,1.65,5.91,.9,4)
box(body,'bridge',8,14.69,11.175,1.65,.79,3.85,5)
box(body,'top',8,15.1475,8,2.5,1.705,2.5,9)
box(body,'foot',8,1.25,8,2.5,2.5,2.5,5)
for z in [0.58,15.42]:
 box(body,'socket',8,8,z+(.08 if z<8 else -.08),2.5,2.5,1,8)
 box(body,'lens',8,8,z+(-.58 if z<8 else .58)+(.08 if z<8 else -.08),1.7,1.7,.16,9)
def write(name,es):
 for e in es:
  assert all(0<=v<=16 for v in e['from']+e['to'])
  if 'rotation' in e:assert e['rotation']['angle'] in (-45,-22.5,22.5,45)
 for e in es:
  if 'rotation' in e:continue
  for i,d in enumerate('west east down up north south'.split()):
   ax=i//2
   if any(b!=e and 'rotation' not in b and e[['from','to'][i%2]][ax]==b[['to','from'][i%2]][ax] and all(b['from'][j]<=e['from'][j] and b['to'][j]>=e['to'][j] for j in range(3) if j!=ax) for b in es):e['faces'].pop(d,None)
 print(name,len(es),sum(len(e['faces']) for e in es))
 (a/'models'/name).with_suffix('.json').write_text(json.dumps(dict(parent='minecraft:block/block',textures=dict(skin='tnc:block/dawn_foundry',particle='tnc:block/dawn_foundry'),elements=es),indent=2)+'\n')
write('block/mana_sawmill',body)
write('block/mana_sawmill_blade',blade)
write('block/mana_sawmill_stock',stock)
write('item/mana_sawmill',body+blade)
